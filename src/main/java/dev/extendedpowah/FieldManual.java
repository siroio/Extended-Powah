package dev.extendedpowah;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import vazkii.patchouli.api.PatchouliAPI;

final class FieldManual {
    private static final String RECEIVED = "extendedpowah:field_manual_received";

    static ItemStack stack() {
        if (!ModList.get().isLoaded("patchouli")) return ItemStack.EMPTY;
        return PatchouliAPI.get().getBookStack(ModIds.key("field_manual"));
    }

    static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) deliver(player);
    }

    static void deliver(ServerPlayer player) {
        var data = player.getPersistentData();
        var persisted = MachineEntity.compound(data, Player.PERSISTED_NBT_TAG);
        if (persisted.contains(RECEIVED)) return;
        var book = stack();
        if (book.isEmpty()) return;
        var inventory = player.getInventory();
        if (!inventory.contains(book)) {
            if (inventory.getFreeSlot() < 0 || !inventory.add(book)) return;
        }
        persisted.putBoolean(RECEIVED, true);
        data.put(Player.PERSISTED_NBT_TAG, persisted);
    }
}
