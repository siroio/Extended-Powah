package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Set;

final class QuantumKey extends Item {
    static final ResourceKey<Level> DESTINATION = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(ExtendedPowah.ID, "quantum_vacuum"));

    QuantumKey(Properties properties) {
        super(properties.stacksTo(1).fireResistant());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            QuantumTravel.useKey(serverPlayer);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    static boolean shielded(ServerPlayer player) {
        return net.neoforged.fml.ModList.get().isLoaded("curios") && Charm.equipped(player);
    }

    private static final class Charm {
        static boolean equipped(ServerPlayer player) {
            return top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player)
                    .map(inventory -> inventory.isEquipped(stack -> stack.getItem() instanceof QuantumKey))
                    .orElse(false);
        }
    }

    static long readLong(CompoundTag data, String name) {
        return data.getLong(name);
    }

    static BlockPos spawn(ServerLevel level) {
        return level.getSharedSpawnPos();
    }

    static boolean teleport(ServerPlayer player, ServerLevel level, BlockPos pos) {
        return player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                Set.of(), player.getYRot(), player.getXRot());
    }
}
