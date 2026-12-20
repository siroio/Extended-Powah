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
    private static Level world;
    private static Playback arrival;
    private static int budget;

    record Frame(float time, boolean giant, double xCamera, double yCamera, double zCamera) {
        void shadow(PoseStack.Pose pose, VertexConsumer buffer) {
            render(pose, buffer, true);
        }

        void glow(PoseStack.Pose pose, VertexConsumer buffer) {
            render(pose, buffer, false);
        }

        private void render(PoseStack.Pose pose, VertexConsumer buffer, boolean shadow) {
            CollisionMesh.draw(time, giant, xCamera, yCamera, zCamera, shadow, (x, y, z, color, alpha) ->
                    buffer.addVertex(pose, (float) x + 0.5F, (float) y + 0.5F, (float) z + 0.5F)
                            .setColor(color | ((int) (255 * alpha) << 24)));
        }
    }

    static AABB bounds(BlockPos pos) {
        var playback = machines.get(pos);
        var block = new AABB(pos);
        return playback != null && playback.show == COLLISION ? block.inflate(160, 240, 160) : block;
    }

    static Frame frame(BlockPos pos, float partial, Vec3 camera) {
        var playback = machines.get(pos);
        if (playback == null || playback.show != COLLISION) return null;
        var view = camera.subtract(playback.origin);
        return new Frame(Math.max(0, playback.tick - 1 + partial), playback.giant, view.x, view.y, view.z);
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
            boolean returning = world != null && world.dimension().equals(QuantumKey.DESTINATION);
            world = level;
            arrival = level != null && (returning || level.dimension().equals(QuantumKey.DESTINATION))
                    ? new Playback(TRANSIT, null, false) : null;
        }
        var player = mc.player;
        if (mc.isPaused() || level == null || player == null) return;
        budget = 144;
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
            if (budget > 0 && show != COLLISION) show.draw(tick, this);
            return ++tick >= show.duration;
        }
    }
}
