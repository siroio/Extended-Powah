package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import java.util.Set;

final class QuantumKey extends Item {
    static final ResourceKey<Level> DESTINATION = ResourceKey.create(Registries.DIMENSION,
            Identifier.fromNamespaceAndPath(ExtendedPowah.ID, "quantum_vacuum"));

    QuantumKey(Properties properties) {
        super(properties.stacksTo(1).fireResistant());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.getItemInHand(hand).is(MachineEntity.item("extendedpowah:horizon_key")))
                QuantumTravel.travel(serverPlayer, QuantumTravel.HORIZON);
            else QuantumTravel.useKey(serverPlayer, player.getItemInHand(hand).is(MachineEntity.item("extendedpowah:cosmic_anchor")));
        }
        return InteractionResult.SUCCESS;
    }

    static long readLong(CompoundTag data, String name) {
        return data.getLongOr(name, 0L);
    }

    static BlockPos spawn(ServerLevel level) {
        return level.getRespawnData().pos();
    }

    static boolean teleport(ServerPlayer player, ServerLevel level, BlockPos pos) {
        return player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                Set.of(), player.getYRot(), player.getXRot(), true);
    }
}
