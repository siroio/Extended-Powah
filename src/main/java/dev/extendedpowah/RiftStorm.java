package dev.extendedpowah;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class RiftStorm {
    static void playerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()
                || !player.level().dimension().equals(RiftKey.DESTINATION)) return;
        var level = (ServerLevel) player.level();
        long time = level.getGameTime();
        int seconds = StormCycle.warning(time);
        if (seconds == 0 && !StormCycle.strikes(time)) return;

        var pos = player.blockPosition();
        boolean open = level.canSeeSky(pos.above());
        long graceEnd = RiftKey.readLong(player.getPersistentData(), RiftTravel.GRACE_END);
        if (seconds > 0) {
            String state = open && time + 20L * seconds >= graceEnd ? "incoming" : "sheltered";
            player.sendSystemMessage(Component.translatable("message.extendedpowah." + state, seconds), true);
        } else if (StormCycle.exposed(time, graceEnd, open) && !player.isCreative()) {
            player.hurt(player.damageSources().lightningBolt(), 12.0F);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1, player.getZ(),
                    48, 0.4, 1.3, 0.4, 0.2);
            level.playSound(null, pos, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.WEATHER, 0.8F, 1.4F);
        }
    }
}
