package dev.extendedpowah;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Matrix4fc;
import org.joml.Vector4f;

import java.util.LinkedHashMap;
import java.util.Map;

import static dev.extendedpowah.QuantumShow.*;

@EventBusSubscriber(modid = ExtendedPowah.ID, value = Dist.CLIENT)
public final class QuantumVisuals {
    private static final ParticleOptions CYAN = BeamColor.dust(0x29fff6, 1.25F);
    private static final ParticleOptions MAGENTA = BeamColor.dust(0xff50c9, 1.25F);
    private static final ParticleOptions GOLD = BeamColor.dust(0xffda5c, 1.5F);
    private static final ParticleOptions VIOLET = BeamColor.dust(0x976aff, 1.1F);
    private static final Map<BlockPos, Playback> machines = new LinkedHashMap<>();
    private static final Map<BlockPos, Beam> beams = new LinkedHashMap<>();
    private record Beam(long started) {}
    private static final Map<MachineEntity, Mount> mounts = new java.util.WeakHashMap<>();
    private record Dimensions(int span, int west, int up, int east, int westLens, int upLens, int eastLens) {}
    private static final class Mount {
        long checked = Long.MIN_VALUE;
        Dimensions size;
        BeamHull hull;

        void refresh(Level level, BlockPos origin) {
            if (level.getGameTime() < checked + 10) return;
            checked = level.getGameTime();
            var path = BeamOptics.trace(level, origin).layout();
            if (path == null) {
                hull = null;
                size = null;
                return;
            }
            var shape = new Dimensions(path.span(), path.west().reach(), path.up().reach(), path.east().reach(),
                    path.west().lens(), path.up().lens(), path.east().lens());
            if (shape.equals(size)) return;
            size = shape;
            hull = new BeamHull(size.span, size.west, size.up, size.east, size.westLens, size.upLens, size.eastLens);
        }
    }
    private static final Map<Frontier, BeamHull> completed = new java.util.EnumMap<>(Frontier.class);
    private static final Map<Frontier, BeamHull> blueprints = new java.util.EnumMap<>(Frontier.class);
    private static Level world;
    private static Playback arrival;
    private static int budget;

    record Frame(int stage, float time, boolean giant, double xCamera, double yCamera, double zCamera,
                 Dimensions path, BeamHull hull) {
        void casing(PoseStack.Pose pose, VertexConsumer buffer) {
            if (hull != null) {
                for (var v : hull.vertices())
                    buffer.addVertex(pose, v.x(), v.y(), v.z()).setColor(0xff000000 | v.color());
            } else if (stage == AcceleratorShell.ASSEMBLY_STAGE) shell(AcceleratorShell.MATRIX, pose, buffer);
            else if (stage >= 1) shell(AcceleratorShell.INNER, pose, buffer);
            if (stage == 2) shell(AcceleratorShell.OUTER, pose, buffer);
        }

        private void shell(AcceleratorShell shell, PoseStack.Pose pose, VertexConsumer buffer) {
            for (var v : shell.vertices()) {
                buffer.addVertex(pose, v.x(), v.y(), v.z()).setColor(0xff000000 | v.color());
            }
        }

        void glow(PoseStack.Pose pose, VertexConsumer buffer) {
            CollisionMesh.Vertex draw = (x, y, z, color, alpha) ->
                    buffer.addVertex(pose, (float) x + 0.5F, (float) y + 0.5F, (float) z + 0.5F)
                            .setColor(color | ((int) (255 * alpha) << 24));
            if (hull != null && hull.facility != null)
                CollisionMesh.experiment(time, hull.facility, xCamera, yCamera, zCamera, draw);
            else if (path != null) CollisionMesh.beamline(time, path.span, path.west, path.up,
                    path.east, xCamera, yCamera, zCamera, draw);
            else if (stage == AcceleratorShell.ASSEMBLY_STAGE) CollisionMesh.assemble(time, xCamera, yCamera, zCamera, draw);
            else CollisionMesh.draw(time, giant, xCamera, yCamera, zCamera, draw);
        }
    }

    static void illuminate(Level level, BlockPos pos) {
        if (level != world || beams.size() >= 32 && !beams.containsKey(pos)) return;
        beams.put(pos.immutable(), new Beam(level.getGameTime()));
    }

    static AABB bounds(MachineEntity machine) {
        int stage = machine.casingStage;
        var block = new AABB(machine.getBlockPos());
        var facility = Frontier.of(machine.station());
        if (facility != null) return block.inflate(facility.x + 5, facility.y + 5, facility.z + 5);
        if (machine.station() == Beamline.Station.PEDESTAL) return block.inflate(2.5);
        if (machine.station() == Beamline.Station.SPLITTER)
            return block.inflate(BeamOptics.MAX_OFFSET + 6, BeamOptics.MAX_OFFSET + 6, 6)
                    .expandTowards(0, 0, BeamOptics.MAX_SPAN);
        if (stage == 2) return block.inflate(70);
        if (stage == AcceleratorShell.ASSEMBLY_STAGE) return block.inflate(5);
        return stage == 1 || machines.containsKey(machine.getBlockPos()) ? block.inflate(16) : block;
    }

    static Frame frame(MachineEntity machine, float partial, Vec3 camera) {
        var line = Frontier.of(machine.station());
        if (line != null) {
            if (world == null || world != machine.getLevel()) return null;
            var mount = mounts.computeIfAbsent(machine, key -> new Mount());
            if (world.getGameTime() >= mount.checked + 20) {
                mount.checked = world.getGameTime();
                var check = FrontierRig.inspect(world, machine.getBlockPos(), line);
                mount.hull = check.error() == null ? completed.computeIfAbsent(line, k -> new BeamHull(k, false)) : null;
            }
            var model = mount.hull;
            if (model == null) {
                var player = Minecraft.getInstance().player;
                if (player == null || !(player.getMainHandItem().getItem() instanceof QuantumKey)
                        && !(player.getOffhandItem().getItem() instanceof QuantumKey)
                        && FieldGear.rank(player.getMainHandItem(), "frame_projector") == 0) return null;
                model = blueprints.computeIfAbsent(line, k -> new BeamHull(k, true));
            }
            var pulse = beams.get(machine.getBlockPos());
            float time = model.preview ? -1 : pulse == null ? 60 + world.getGameTime() % 240 + partial
                    : world.getGameTime() - pulse.started + partial;
            var eye = camera.subtract(Vec3.atCenterOf(machine.getBlockPos()));
            return new Frame(BeamHull.STAGE, time, false, eye.x, eye.y, eye.z, null, model);
        }
        if (machine.station() == Beamline.Station.SPLITTER) {
            if (world == null || world != machine.getLevel()) return null;
            var mount = mounts.computeIfAbsent(machine, key -> new Mount());
            mount.refresh(world, machine.getBlockPos());
            if (mount.hull == null) return null;
            var beam = beams.get(machine.getBlockPos());
            float time = beam == null ? -1 : world.getGameTime() - beam.started + partial;
            var eye = camera.subtract(Vec3.atCenterOf(machine.getBlockPos()));
            return new Frame(BeamHull.STAGE, time, false, eye.x, eye.y, eye.z, mount.size, mount.hull);
        }
        var playback = machines.get(machine.getBlockPos());
        int stage = machine.casingStage;
        if (playback == null || playback.show != COLLISION && !(stage == AcceleratorShell.ASSEMBLY_STAGE && playback.show == CONDENSE))
            return stage > 0 ? new Frame(stage, -1, false, 0, 0, 0, null, null) : null;
        var view = camera.subtract(playback.origin);
        return new Frame(stage, Math.max(0, playback.tick - 1 + partial), playback.giant, view.x, view.y, view.z, null, null);
    }

    static void start(Level level, BlockPos pos, QuantumShow show, boolean giant) {
        var player = Minecraft.getInstance().player;
        int distance = show == COLLISION ? 176 : 48;
        if (level != world || player == null || !player.blockPosition().closerThan(pos, distance)) return;
        var current = machines.get(pos);
        if (current != null && current.show.ordinal() <= show.ordinal()) return;
        if (show == HARVEST && machines.size() >= 12) return;
        machines.put(pos.immutable(), new Playback(show, Vec3.atCenterOf(pos), giant));
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level != world) {
            machines.clear();
            beams.clear();
            mounts.clear();
            boolean returning = world != null && world.dimension().equals(QuantumKey.DESTINATION);
            world = level;
            arrival = level != null && (returning || level.dimension().equals(QuantumKey.DESTINATION))
                    ? new Playback(TRANSIT, null, false) : null;
        }
        var player = mc.player;
        if (mc.isPaused() || level == null || player == null) return;
        budget = 144;
        if (!beams.isEmpty()) beams.values().removeIf(beam -> level.getGameTime() - beam.started >= 60);
        if (arrival != null && mc.screen == null) {
            if (arrival.origin == null) arrival.origin = player.position();
            if (arrival.advance()) arrival = null;
        }
        if (level.dimension().equals(QuantumKey.DESTINATION)) sky(player.position(), level.getGameTime());
        if (!machines.isEmpty()) machines.entrySet().removeIf(entry ->
                !player.blockPosition().closerThan(entry.getKey(), entry.getValue().show == COLLISION ? 192 : 52)
                        || !(level.getBlockState(entry.getKey()).getBlock() instanceof MachineBlock)
                        || entry.getValue().advance());
    }

    record Field(float u, float v, float radius, float strength, float nearDepth, float phase) {}

    static Field field(Vec3 camera, Matrix4fc view, Matrix4fc projection, float partial) {
        Field nearest = null;
        float best = Float.MAX_VALUE;
        for (var playback : machines.values()) {
            if (playback.show != COLLISION) continue;
            float time = playback.tick - 1 + partial;
            float strength = (float) CollisionMesh.strength(time);
            if (strength < 0.01F) continue;
            Vec3 source = playback.origin.add(0, CollisionMesh.focus(playback.giant), 0).subtract(camera);
            var eye = view.transform(new Vector4f((float) source.x, (float) source.y, (float) source.z, 1));
            var clip = projection.transform(new Vector4f(eye));
            if (clip.w <= 0.3F || clip.w >= best) continue;
            float size = playback.giant ? 55 : 9;
            float radius = Math.min(0.54F, size * projection.m11() * 0.5F / clip.w);
            float u = 0.5F + 0.5F * clip.x / clip.w;
            float v = 0.5F + 0.5F * clip.y / clip.w;
            if (u < -radius || u > 1 + radius || v < -radius || v > 1 + radius) continue;
            eye.z = Math.min(-0.1F, eye.z + 0.42F * size);
            var front = projection.transform(eye);
            best = clip.w;
            nearest = new Field(u, v, radius, strength, front.z / front.w, time / 20);
        }
        return nearest;
    }

    private static void sky(Vec3 center, long time) {
        int phase = (int) (time % PhotonCycle.PERIOD);
        int warning = PhotonCycle.warning(time);
        var pos = BlockPos.containing(center);
        if (warning > 0) {
            world.playLocalSound(pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.WEATHER, 0.75F,
                    1.8F - 0.2F * warning, false);
        }
        if (phase == 0) world.playLocalSound(pos, ExtendedPowah.PULSE.get(), SoundSource.WEATHER, 0.85F, 1, false);
        int age = (phase + PULSE.duration - 1) % PhotonCycle.PERIOD;
        if (age < PULSE.duration) {
            PULSE.draw(age, (light, x, y, z) -> particle(center, light, x, y, z));
        } else if (phase >= PhotonCycle.PERIOD - 100) {
            for (int i = 0; i < 6; i++) {
                double angle = Math.TAU * i / 6 + phase * 0.027;
                double altitude = 7.5 + 2.5 * Math.sin(angle * 3 + phase * 0.08);
                particle(center, Light.GOLD, 14 * Math.cos(angle), altitude, 14 * Math.sin(angle));
                particle(center, Light.CYAN, 14 * Math.cos(angle), altitude + 0.45, 14 * Math.sin(angle));
            }
        } else if (phase % 120 < 24) {
            int step = phase % 120;
            double angle = (time / 120) * 2.4;
            double x = Math.cos(angle) * 14 - Math.sin(angle) * (step - 12);
            double z = Math.sin(angle) * 14 + Math.cos(angle) * (step - 12);
            particle(center, Light.STAR, x, 14 - 0.35 * step, z);
            particle(center, Light.VIOLET, x, 14.3 - 0.35 * step, z);
        }
    }

    private static void particle(Vec3 center, Light light, double x, double y, double z) {
        if (budget <= 0) return;
        budget--;
        ParticleOptions type = switch (light) {
            case CYAN -> CYAN;
            case MAGENTA -> MAGENTA;
            case GOLD -> GOLD;
            case VIOLET -> VIOLET;
            case STAR -> ParticleTypes.END_ROD;
            case SPARK -> ParticleTypes.ELECTRIC_SPARK;
        };
        world.addParticle(type, center.x + x, center.y + y, center.z + z, 0, 0, 0);
    }

    private static final class Playback implements Emitter {
        final QuantumShow show;
        Vec3 origin;
        int tick;

        final boolean giant;

        Playback(QuantumShow show, Vec3 origin, boolean giant) {
            this.giant = giant;
            this.show = show;
            this.origin = origin;
        }

        @Override
        public void emit(Light light, double x, double y, double z) {
            particle(origin, light, x, y, z);
        }

        boolean advance() {
            if (tick == 0 && show == TRANSIT) {
                world.playLocalSound(BlockPos.containing(origin), ExtendedPowah.TRANSIT.get(), SoundSource.PLAYERS, 0.8F, 1, false);
            }
            if (show == COLLISION) {
                if (tick == 0 || tick == IMPACT) {
                    var sound = tick == 0 ? ExtendedPowah.ACCELERATION : ExtendedPowah.IMPACT;
                    world.playLocalSound(BlockPos.containing(origin), sound.get(), SoundSource.BLOCKS, giant ? 9 : 3, 1, false);
                }
                if (tick == 18 || tick == 40 || tick == 56 || tick == 68 || tick == 78 || tick == 86 || tick == 92) {
                    world.playLocalSound(BlockPos.containing(origin), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS,
                            0.7F, 0.55F + tick / 74F, false);
                }
            }
            if (show == CONDENSE && world.getBlockState(BlockPos.containing(origin)).is(ExtendedPowah.MATRIX.get())) {
                if (tick == 0 || tick == 25) world.playLocalSound(BlockPos.containing(origin),
                        tick == 0 ? ExtendedPowah.PULSE.get() : ExtendedPowah.IMPACT.get(), SoundSource.BLOCKS, 0.7F, 1.55F, false);
            } else if (budget > 0 && show != COLLISION) show.draw(tick, this);
            return ++tick >= show.duration;
        }
    }
}
