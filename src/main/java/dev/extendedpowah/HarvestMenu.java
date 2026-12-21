package dev.extendedpowah;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

import java.util.List;

final class HarvestMenu extends AbstractContainerMenu {
    static final int RUN = 0, MODE = 1, CLEAR = 2, DOWN = 3, UP = 4, UPGRADE = 10;
    static final int LANES = 16;
    private static final int INSTALLED = 0, LEVEL = 1, BAND = 2, POWDER = 3, FOCUS = 4, STATUS = 5,
            READY = 6, CRYSTAL = 7, MATERIAL = 8, COSMOS = 9, SIGNAL = 10, INPUT = 11, OUTPUT = 12;
    private static final List<String> STATES = List.of("ready", "power", "missing_vault", "no_ore", "full");
    private final SimpleContainerData data = new SimpleContainerData(OUTPUT + LANES);
    private final MachineEntity device;
    private final ServerPlayer owner;
    final boolean amplifier;
    private long nextRefresh;

    static void open(MachineEntity device, ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new HarvestMenu(id, player, device),
                device.block().getName()), buffer -> buffer.writeBoolean(device.harvest.amplifier));
    }

    HarvestMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, null, null, buffer.readBoolean());
    }

    HarvestMenu(int id, ServerPlayer player, MachineEntity device) {
        this(id, player, device, device.harvest.amplifier);
    }

    private HarvestMenu(int id, ServerPlayer owner, MachineEntity device, boolean amplifier) {
        super(ExtendedPowah.HARVEST_MENU.get(), id);
        this.device = device;
        this.owner = owner;
        this.amplifier = amplifier;
        addDataSlots(data);
        if (device != null) refresh();
    }

    int installed() { return data.get(INSTALLED); }
    int level() { return data.get(LEVEL); }
    boolean cosmos() { return data.get(COSMOS) != 0; }
    boolean signal() { return data.get(SIGNAL) != 0; }
    boolean hasCrystal() { return data.get(CRYSTAL) != 0; }
    boolean hasMaterial() { return data.get(MATERIAL) != 0; }
    boolean canUpgrade() { return data.get(READY) != 0; }
    String status() { return STATES.get(data.get(STATUS)); }
    String mode() {
        if (amplifier) return data.get(POWDER) == 1 ? "powder" : "normal";
        return level() < Extraction.BAND_LEVEL ? "locked" : Extraction.BANDS.get(data.get(BAND));
    }

    String focus() { return key(FOCUS); }
    String input() { return key(INPUT); }
    String output(int lane) { return key(OUTPUT + lane); }

    private String key(int slot) {
        int index = data.get(slot) - 1;
        return index < 0 || index >= Extraction.ITEMS.size() ? "" : Extraction.ITEMS.get(index);
    }

    private void refresh() {
        var world = (ServerLevel) device.getLevel();
        nextRefresh = world.getGameTime() + 5;
        var machine = device.harvest;
        var vault = HarvestMachine.vault(world, device);
        int next = machine.installed + 1;
        boolean crystal = next <= Extraction.MAX && !machine.payment(owner).isEmpty();
        boolean material = next <= Extraction.MAX && vault != null
                && vault.count(Extraction.RANKS.get(next).feed()).compareTo(HarvestMachine.upgradeAmount(next)) >= 0;
        data.set(INSTALLED, machine.installed);
        data.set(LEVEL, machine.level);
        data.set(BAND, machine.band);
        data.set(POWDER, machine.powder ? 1 : 0);
        data.set(FOCUS, 1 + Extraction.ITEMS.indexOf(machine.focus));
        data.set(STATUS, STATES.indexOf(vault == null ? "missing_vault" : machine.run(world, device, false)));
        data.set(READY, vault != null && next <= Extraction.MAX && (owner.isCreative() || crystal && material) ? 1 : 0);
        data.set(CRYSTAL, crystal ? 1 : 0);
        data.set(MATERIAL, material ? 1 : 0);
        data.set(COSMOS, world.dimension().equals(QuantumTravel.COSMOS) ? 1 : 0);
        data.set(SIGNAL, world.hasNeighborSignal(device.getBlockPos()) ? 1 : 0);
        data.set(INPUT, 1 + Extraction.ITEMS.indexOf(machine.lastInput));
        for (int i = 0; i < LANES; i++)
            data.set(OUTPUT + i, i < machine.lastOutput.size() ? 1 + Extraction.ITEMS.indexOf(machine.lastOutput.get(i)) : 0);
    }

    @Override
    public void broadcastChanges() {
        if (device != null && !device.isRemoved() && device.getLevel().getGameTime() >= nextRefresh) refresh();
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return device == null || player == owner && !player.isSpectator() && !device.isRemoved()
                && player.level() == device.getLevel() && player.distanceToSqr(device.getBlockPos().getCenter()) <= 64
                && player.level().getBlockEntity(device.getBlockPos()) == device;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (device == null || !stillValid(player)) return false;
        var machine = device.harvest;
        var world = (ServerLevel) device.getLevel();
        boolean ok = switch (id) {
            case RUN -> machine.run(world, device, true).equals("success");
            case MODE -> machine.configure();
            case CLEAR -> machine.prioritize("");
            case DOWN, UP -> {
                int target = machine.level + (id == DOWN ? -1 : 1);
                if (target < 0 || target > machine.installed) yield false;
                machine.setLevel(target);
                yield true;
            }
            default -> id >= UPGRADE && id < UPGRADE + Extraction.MAX
                    && machine.upgrade(owner, HarvestMachine.vault(world, device), id - UPGRADE);
        };
        if (ok) device.setChanged();
        refresh();
        broadcastChanges();
        return ok;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
