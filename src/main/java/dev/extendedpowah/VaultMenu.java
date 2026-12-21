package dev.extendedpowah;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

import java.math.BigInteger;
import java.util.Comparator;
import java.util.List;

final class VaultMenu extends AbstractContainerMenu {
    static final int ROWS = 6;
    static final int SELECT = 3;
    private static final List<String> ITEMS = BulkStock.ALLOWED.stream().sorted().toList();
    static final int PAGES = (ITEMS.size() + ROWS - 1) / ROWS;
    private static final int GROUPS = (BulkStock.LIMIT.bitLength() + 13) / 14;
    private final SimpleContainerData data = new SimpleContainerData(2 + ROWS * (1 + GROUPS));
    private final MachineEntity device;
    private final List<String> order;
    private long nextRefresh;

    static void open(MachineEntity device, ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new VaultMenu(id, inventory, device),
                device.block().getName()), buffer -> {});
    }

    VaultMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, (MachineEntity) null);
    }

    VaultMenu(int id, Inventory inventory, MachineEntity device) {
        super(ExtendedPowah.VAULT_MENU.get(), id);
        this.device = device;
        order = device == null ? List.of() : ITEMS.stream().sorted(Comparator.comparing(
                (String key) -> device.vault.count(key).signum() == 0)).toList();
        addDataSlots(data);
        if (device != null) refresh();
    }

    int page() { return data.get(0); }
    String selected() { return item(data.get(1)); }
    private static int offset(int row) { return 2 + row * (1 + GROUPS); }
    private static String item(int code) { return code > 0 && code <= ITEMS.size() ? ITEMS.get(code - 1) : ""; }
    String key(int row) { return item(data.get(offset(row))); }
    int button(int row) { return key(row).isEmpty() ? -1 : SELECT + data.get(offset(row)) - 1; }

    BigInteger quantity(int row) {
        var number = BigInteger.ZERO;
        for (int group = GROUPS; group > 0; group--)
            number = number.shiftLeft(14).add(BigInteger.valueOf(data.get(offset(row) + group)));
        return number;
    }

    private void refresh() {
        nextRefresh = device.getLevel().getGameTime() + 5;
        data.set(1, 1 + ITEMS.indexOf(device.sample));
        for (int row = 0; row < ROWS; row++) {
            int index = page() * ROWS + row;
            var key = index < order.size() ? order.get(index) : "";
            int start = offset(row);
            data.set(start, 1 + ITEMS.indexOf(key));
            BigInteger number = device.vault.count(key);
            for (int i = 1; i <= GROUPS; i++) {
                data.set(start + i, number.intValue() & 16383);
                number = number.shiftRight(14);
            }
        }
    }

    @Override
    public void broadcastChanges() {
        if (device != null && !device.isRemoved() && device.getLevel().getGameTime() >= nextRefresh) refresh();
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return device == null || !player.isSpectator() && !device.isRemoved() && player.level() == device.getLevel()
                && player.distanceToSqr(device.getBlockPos().getCenter()) <= 64
                && player.level().getBlockEntity(device.getBlockPos()) == device;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (device == null || !stillValid(player) || id < 0 || id >= SELECT + ITEMS.size()) return false;
        if (id < 2) data.set(0, Math.floorMod(page() + (id == 0 ? -1 : 1), PAGES));
        else {
            String selection = id == 2 ? "" : ITEMS.get(id - SELECT);
            if (!selection.isEmpty() && order.indexOf(selection) / ROWS != page()) return false;
            device.sample = selection;
            device.setChanged();
        }
        refresh();
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
