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
    private static final Map<Integer, BeamHull> cosmos = new java.util.HashMap<>();
    private static final Map<Integer, BeamHull> reactors = new java.util.HashMap<>();
    private static final Map<Chamber, BeamHull> chambers = new java.util.EnumMap<>(Chamber.class);
    private static final Map<Chamber, BeamHull> distantChambers = new java.util.EnumMap<>(Chamber.class);
    private static final Map<Frontier, BeamHull> distant = new java.util.EnumMap<>(Frontier.class);
    private static final Map<MachineEntity, Mount> mounts = new java.util.WeakHashMap<>();
    private record Dimensions(int span, int west, int up, int east, int westLens, int upLens, int eastLens) {}
    private static final class Mount {
        long checked = Long.MIN_VALUE;
        boolean valid;
        int grade;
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
                 Dimensions path, BeamHull hull, float clock) {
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
            if (hull != null && hull.program != null)
                CollisionMesh.spacetime(time, clock, hull.program, xCamera, yCamera, zCamera, draw);
            else if (hull != null && hull.reactorLight != 0)
                CollisionMesh.compression(time, clock, hull.reactorLight, xCamera, yCamera, zCamera, draw);
            else if (hull != null && hull.chamber != null)
                CollisionMesh.chamber(time, clock, hull.chamber, xCamera, yCamera, zCamera, draw);
            else if (hull != null && hull.facility != null)
                CollisionMesh.experiment(time, clock, hull.facility, xCamera, yCamera, zCamera, draw);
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
        if (machine.station() == Beamline.Station.CONTROL) return block.inflate(69, 44, 69);
        if (machine.station() == Beamline.Station.PULSAR) return block.inflate(26, 17, 15);
        var chamber = Chamber.of(machine.station());
        if (chamber != null) return block.inflate(chamber.radius + 2);
        if (machine.station() == Beamline.Station.PEDESTAL) return block.inflate(2.5);
        if (machine.station() == Beamline.Station.SPLITTER)
            return block.inflate(BeamOptics.MAX_OFFSET + 6, BeamOptics.MAX_OFFSET + 6, 6)
                    .expandTowards(0, 0, BeamOptics.MAX_SPAN);
        if (stage == 2) return block.inflate(70);
        if (stage == AcceleratorShell.ASSEMBLY_STAGE) return block.inflate(5);
        return stage == 1 || machines.containsKey(machine.getBlockPos()) ? block.inflate(16) : block;
    }

    static Frame frame(MachineEntity machine, float partial, Vec3 camera) {
        var station = machine.station();
        if (station == Beamline.Station.CONTROL) {
            if (world == null || world != machine.getLevel()) return null;
            var pos = machine.getBlockPos();
            var mount = mounts.computeIfAbsent(machine, key -> new Mount());
            if (world.getGameTime() >= mount.checked + 20) {
                mount.checked = world.getGameTime();
                mount.grade = 0;
                if (CosmicRig.cell(world, pos) != null) for (var program : CosmicProgram.ALL) {
                    if (CosmicRig.frame(world, pos, program) != null) break;
                    mount.grade++;
                }
            }
            if (mount.grade == 0) return null;
            var eye = camera.subtract(Vec3.atCenterOf(pos));
            boolean far = eye.lengthSqr() > 96*96;
            var hull = cosmos.computeIfAbsent(far ? -mount.grade : mount.grade,
                    k -> new BeamHull(CosmicProgram.ALL.get(Math.abs(k)-1), k < 0));
            var beam = beams.get(pos);
            float age = beam == null ? far ? -1 : 32 : world.getGameTime() - beam.started + partial;
            return new Frame(BeamHull.STAGE, age, false, eye.x, eye.y, eye.z, null, hull,
                    world.getGameTime() % 240 + partial);
        }
        if (station == Beamline.Station.PULSAR) {
            if (world == null || world != machine.getLevel()) return null;
            var pos = machine.getBlockPos();
            var mount = mounts.computeIfAbsent(machine, key -> new Mount());
            if (world.getGameTime() >= mount.checked + 20) {
                mount.checked = world.getGameTime();
                mount.grade = CompressionRig.inspect(world, pos, Technology.GRAVITON + 1).grade();
            }
            if (mount.grade == 0) return null;
            var eye = camera.subtract(Vec3.atCenterOf(pos));
            boolean far = eye.lengthSqr() > 80*80;
            var hull = reactors.computeIfAbsent(far ? -mount.grade : mount.grade, k -> new BeamHull(Math.abs(k), k < 0));
            var beam = beams.get(pos);
            float age = beam == null ? far ? -1 : Degeneracy.PERIOD : world.getGameTime() - beam.started + partial;
            return new Frame(BeamHull.STAGE, age, false, eye.x, eye.y, eye.z, null, hull,
                    world.getGameTime() % 100 + partial);
        }
        var chamber = Chamber.of(station);
        if (chamber != null) {
            if (world == null || world != machine.getLevel()) return null;
            var pos = machine.getBlockPos();
            var mount = mounts.computeIfAbsent(machine, key -> new Mount());
            if (world.getGameTime() >= mount.checked + 10) {
                mount.checked = world.getGameTime();
                mount.valid = LineOperations.towerFault(world, pos, chamber.radius, -1) == null;
            }
            if (!mount.valid) return null;
            var eye = camera.subtract(Vec3.atCenterOf(pos));
            var beam = beams.get(pos);
            float time = beam == null ? Chamber.PERIOD
                    : world.getGameTime() - beam.started + partial;
            if (eye.lengthSqr() > 4096 && time >= Chamber.PERIOD) time = -1;
            boolean far = eye.lengthSqr() > 1600;
            var hull = (far ? distantChambers : chambers).computeIfAbsent(chamber, k -> new BeamHull(k, far));
            return new Frame(BeamHull.STAGE, time, false, eye.x, eye.y, eye.z, null, hull,
                    world.getGameTime() % 160 + partial);
        }
        var line = Frontier.of(station);
        if (line != null) {
            if (world == null || world != machine.getLevel()) return null;
            var mount = mounts.computeIfAbsent(machine, key -> new Mount());
            if (world.getGameTime() >= mount.checked + 20) {
                mount.checked = world.getGameTime();
                var pos = machine.getBlockPos();
                mount.valid = FrontierRig.showHull(world, pos, line, mount.valid || beams.containsKey(pos));
            }
            var eye = camera.subtract(Vec3.atCenterOf(machine.getBlockPos()));
            BeamHull model;
            if (mount.valid) {
                double threshold = 78 + .89 * Math.max(line.x, line.z);
                boolean far = eye.lengthSqr() > threshold * threshold;
                model = (far ? distant : completed).computeIfAbsent(line, k -> new BeamHull(k, false, far));
            } else {
                var player = Minecraft.getInstance().player;
                if (player == null || !(player.getMainHandItem().getItem() instanceof QuantumKey)
                        && !(player.getOffhandItem().getItem() instanceof QuantumKey)
                        && FieldGear.rank(player.getMainHandItem(), "frame_projector") == 0) return null;
                model = blueprints.computeIfAbsent(line, k -> new BeamHull(k, true));
            }
            var pulse = beams.get(machine.getBlockPos());
            float time = model.preview ? -1 : pulse == null ? 60
                    : world.getGameTime() - pulse.started + partial;
            return new Frame(BeamHull.STAGE, time, false, eye.x, eye.y, eye.z, null, model, world.getGameTime() % 240 + partial);
        }
        if (machine.station() == Beamline.Station.SPLITTER) {
            if (world == null || world != machine.getLevel()) return null;
            var mount = mounts.computeIfAbsent(machine, key -> new Mount());
            mount.refresh(world, machine.getBlockPos());
            if (mount.hull == null) return null;
            var beam = beams.get(machine.getBlockPos());
            float time = beam == null ? -1 : world.getGameTime() - beam.started + partial;
            var eye = camera.subtract(Vec3.atCenterOf(machine.getBlockPos()));
            return new Frame(BeamHull.STAGE, time, false, eye.x, eye.y, eye.z, mount.size, mount.hull, 0);
        }
        var playback = machines.get(machine.getBlockPos());
        int stage = machine.casingStage;
        if (playback == null || playback.show != COLLISION && !(stage == AcceleratorShell.ASSEMBLY_STAGE && playback.show == CONDENSE))
            return stage > 0 ? new Frame(stage, -1, false, 0, 0, 0, null, null, 0) : null;
        var view = camera.subtract(playback.origin);
        return new Frame(stage, Math.max(0, playback.tick - 1 + partial), playback.giant, view.x, view.y, view.z, null, null, 0);
    }

    static void start(Level level, BlockPos pos, QuantumShow show, boolean giant) {
        var player = Minecraft.getInstance().player;
        int distance = show == COLLISION ? 176 : 48;
        if (level != world || player == null || !player.blockPosition().closerThan(pos, distance)) return;
        if (level.getBlockEntity(pos) instanceof MachineEntity machine && Chamber.of(machine.station()) != null) {
            var previous = beams.get(pos);
            if (previous == null || level.getGameTime() - previous.started >= Chamber.PERIOD) illuminate(level, pos);
            return;
        }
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
            boolean returning = world != null && QuantumTravel.remote(world);
            world = level;
            arrival = level != null && (returning || QuantumTravel.remote(level))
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

    record Field(float u, float v, float radius, float strength, float nearDepth, float phase,
                 float shear, float spectrum) {
        private float priority() {
            return strength * radius;
        }
    }

    private static final class Optics {
        private static final boolean ENABLED = FieldOptics.enabled(System.getProperty("extendedpowah.refraction", "auto"),
                java.util.stream.Stream.of("iris", "oculus", "vulkanmod", "distanthorizons")
                        .anyMatch(net.neoforged.fml.ModList.get()::isLoaded));
    }

    static Field field(Vec3 camera, Matrix4fc view, Matrix4fc projection, float partial, boolean zeroToOne) {
        if (world == null || world != Minecraft.getInstance().level || !Optics.ENABLED || machines.isEmpty() && beams.isEmpty()) return null;
        Field best = null;
        for (var playback : machines.values()) {
            float time = playback.tick - 1 + partial;
            if (playback.show == COLLISION) {
                best = project(best, camera, view, projection, zeroToOne,
                        playback.origin.add(0, CollisionMesh.focus(playback.giant), 0), playback.giant ? 51 : 8.4,
                        CollisionMesh.strength(time), time * .13, .37, .1);
            } else if (playback.show == CONDENSE && world.getBlockState(BlockPos.containing(playback.origin)).is(ExtendedPowah.MATRIX.get())) {
                best = project(best, camera, view, projection, zeroToOne, playback.origin.add(0, 1.12, 0),
                        2, .63 * FieldOptics.envelope(time, 40), time*.17, .47, .26);
            }
        }
        for (var entry : beams.entrySet()) {
            var pos = entry.getKey();
            if (!world.isLoaded(pos) || !(world.getBlockEntity(pos) instanceof MachineEntity target)) continue;
            var mount = mounts.get(target);
            if (mount == null) continue;
            double t = world.getGameTime() - entry.getValue().started + partial;
            var origin = Vec3.atCenterOf(pos);
            var station = target.station();
            var line = Frontier.of(station);
            var chamber = Chamber.of(station);
            if (station == Beamline.Station.CONTROL && mount.grade > 0) {
                double r = CosmicProgram.ALL.get(mount.grade - 1).radius;
                best = project(best, camera, view, projection, zeroToOne,
                        origin.add(0, r*.34+2, 0), 4 + .31*r, FieldOptics.envelope(t,32), t*.12, .78, .52);
            } else if (station == Beamline.Station.PULSAR && mount.grade > 0) {
                best = project(best, camera, view, projection, zeroToOne,
                        origin.add(0,CollisionMesh.CONVERGENCE,0), 8.1, FieldOptics.envelope(t, Degeneracy.PERIOD),
                        t*.15, .77, .36);
            } else if (line != null && mount.valid) {
                double size = switch (line) {
                    case HALOSCOPE -> 19;
                    case TPC -> 34;
                    case COLLIDER -> 41;
                    case INFLATOR -> 51;
                    case OBSERVATORY -> 47;
                };
                best = project(best, camera, view, projection, zeroToOne, origin.add(0,4,0), size,
                        FieldOptics.envelope(t,60), t*.104, line == Frontier.INFLATOR ? .64 : .34,
                        (line.tier - 6) * .25);
            } else if (chamber != null && mount.valid) {
                best = project(best, camera, view, projection, zeroToOne, origin.add(0,chamber.focus(),0),
                        chamber.radius*.82, .78*FieldOptics.envelope(t, Chamber.PERIOD), t*.18,
                        chamber == Chamber.DIRAC ? .81 : .36, chamber.ordinal()*.22);
            } else if (mount.size != null) {
                var path = mount.size;
                boolean bench = path.span >= 32 && Math.min(path.up, Math.min(path.west,path.east)) >= 12;
                var focus = bench ? origin.add(0,path.up*.29,path.span*.5) : origin.add(0,0,path.span);
                best = project(best, camera, view, projection, zeroToOne, focus, bench ? 9.6 : 2,
                        .66*FieldOptics.envelope(t,16), t*.18, .58, .13);
            }
        }
        return best;
    }

    private static Field project(Field best, Vec3 camera, Matrix4fc view, Matrix4fc projection,
                                 boolean zeroToOne, Vec3 center, double size, double strength,
                                 double phase, double shear, double spectrum) {
        if (strength < .025) return best;
        var delta = center.subtract(camera);
        var eye = view.transform(new Vector4f((float)delta.x, (float)delta.y, (float)delta.z, 1));
        var clip = projection.transform(new Vector4f(eye));
        if (clip.w <= .35) return best;
        float radius = (float)Math.min(.49, size * Math.abs(projection.m11()) * .5 / clip.w);
        if (radius < .014 || best != null && best.priority() >= radius*strength) return best;
        float u = .5F + .5F*clip.x/clip.w;
        float v = .5F + .5F*clip.y/clip.w;
        float halfWidth = radius * Math.abs(projection.m00() / projection.m11());
        if (u < -halfWidth || u > 1+halfWidth || v < -radius || v > 1+radius) return best;
        eye.z = Math.min(-.1F, eye.z + (float)size*.58F);
        var front = projection.transform(eye);
        float z = front.z / front.w;
        return new Field(u, v, radius, (float)strength, zeroToOne ? z : z*.5F+.5F,
                (float)phase, (float)shear, (float)spectrum);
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
