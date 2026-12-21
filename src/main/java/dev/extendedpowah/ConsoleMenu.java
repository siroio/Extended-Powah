package dev.extendedpowah;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.math.BigInteger;
import java.util.List;

import static dev.extendedpowah.ConsoleInventory.Layout;

final class ConsoleMenu extends AbstractContainerMenu {
    private static final List<String> RESULTS = List.of("", "frame", "phase", "formula", "unpack", "drain",
            "resonance", "job", "unloaded", "prism", "obstruction", "span", "lens", "receiver", "incoherent",
            "tower", "ingredients", "coolant", "electron", "positron", "power", "full", "ready", "success",
            "warehouse", "sample", "reagents", "pending", "buffered", "fuel", "field_isotope", "field_neutron",
            "field_plasma", "field_pulsar", "baseline", "awaiting", "winding_fuel");
    final Layout layout;
    final int playerStart;
    final SimpleContainerData readings = new SimpleContainerData(11);
    private final MachineEntity machine;
    private final SimpleContainer projections = new SimpleContainer(4);
    private long nextRefresh;
    private long clearMessage;

    static void open(MachineEntity machine, ServerPlayer player) {
        var provider = new SimpleMenuProvider((id, inventory, user) -> new ConsoleMenu(id, inventory, machine),
                machine.block().getName());
        player.openMenu(provider, buffer -> buffer.writeEnum(machine.inventory.layout));
    }

    ConsoleMenu(int id, Inventory player, RegistryFriendlyByteBuf buffer) {
        this(id, player, null, new ConsoleInventory(null, buffer.readEnum(Layout.class)));
    }

    ConsoleMenu(int id, Inventory player, MachineEntity owner) {
        this(id, player, owner, owner.inventory);
    }

    private ConsoleMenu(int id, Inventory player, MachineEntity owner, ConsoleInventory inventory) {
        super(ExtendedPowah.CONSOLE.get(), id);
        machine = owner;
        layout = inventory.layout;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            boolean input = i < layout.inputs;
            int n = input ? i : i - layout.inputs;
            int x = (input ? 15 : 177) + 20 * (n % 3);
            int y = 52 + 20 * (n / 3);
            if (layout == Layout.PEDESTAL) {
                x = input ? 32 : 104 + n * 25;
                y = 62;
            } else if (layout == Layout.CORE && !input) x = 197;
            addSlot(new Slot(inventory, i, x, y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return inventory.canPlaceItem(getContainerSlot(), stack);
                }

                @Override
                public int getMaxStackSize() {
                    return !input && layout == Layout.PEDESTAL ? 16 : super.getMaxStackSize();
                }
            });
        }
        if (linked()) {
            for (int i = 0; i < 4; i++) {
                addSlot(new Slot(projections, i, 86 + 20 * i, 52) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                    @Override public boolean mayPickup(Player player) { return false; }
                });
            }
        }
        playerStart = slots.size();
        for (int i = 0; i < 36; i++) {
            int index = (i + 9) % 36;
            addSlot(new Slot(player, index, 45 + i % 9 * 18, 144 + i / 9 * 18 + (i >= 27 ? 4 : 0)));
        }
        addDataSlots(readings);
        if (owner != null) refresh();
    }

    boolean linked() {
        return layout == Layout.LINE || layout == Layout.CORE || layout == Layout.PULSAR || layout == Layout.MATRIX;
    }

    boolean canStart() { return linked() || layout == Layout.SOURCE; }

    private void measure(int index, BigInteger value) {
        var digits = value.toString();
        readings.set(index, Integer.parseInt(digits.substring(0, Math.min(4, digits.length()))));
        readings.set(index + 1, digits.length() - 1);
    }

    String amount(int index) {
        var number = Integer.toString(readings.get(index));
        int exponent = readings.get(index + 1);
        return exponent < 4 ? number : number.charAt(0) + "." + number.substring(1) + "E" + exponent;
    }

    Component message() {
        int id = readings.get(4);
        if (readings.get(7) > 0 && (id == 0 || id == RESULTS.indexOf("job")))
            return label("working", readings.get(7) - 1, amount(8));
        if (id > 0) return id <= RESULTS.indexOf("job") ? label(RESULTS.get(id)) : LineOperations.message(RESULTS.get(id));
        if (readings.get(10) > 0) return label("external");
        if (layout == Layout.FACTORY && readings.get(5) != 0) return label("network");
        return label(layout.name().toLowerCase(java.util.Locale.ROOT));
    }

    static Component label(String key, Object... args) {
        return Component.translatable("console.extendedpowah." + key, args);
    }

    private void refresh() {
        var level = (ServerLevel) machine.getLevel();
        var center = machine.getBlockPos();
        nextRefresh = level.getGameTime() + 4;
        if (level.getGameTime() >= clearMessage) readings.set(4, 0);
        measure(0, machine.grid.stored().energy());
        measure(2, machine.grid.stored().particles());
        readings.set(5, level.hasNeighborSignal(center) ? 1 : 0);
        readings.set(10, machine.inventory.destination(level) != machine.inventory.auxiliary
                || machine.inventory.feed(level) != machine.inventory.input ? 1 : 0);
        if (layout == Layout.MATRIX) {
            var job = machine.crafter.job;
            readings.set(7, job == null ? 0 : 1 + job.percent());
            if (job != null) measure(8, job.missing());
        }
        if (linked()) {
            int mask = 0;
            for (int i = 0; i < 4; i++) {
                var pedestal = PhaseStation.projector(level, center, PhaseStation.SIDES.get(i));
                if (pedestal != null) mask |= 1 << i;
                projections.setItem(i, pedestal == null ? ItemStack.EMPTY : pedestal.inventory.getItem(0).copy());
            }
            readings.set(6, mask);
        }
    }

    @Override
    public void broadcastChanges() {
        if (machine != null && !machine.isRemoved() && machine.getLevel().getGameTime() >= nextRefresh) refresh();
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button != 0 || !canStart() || machine == null || !stillValid(player)) return false;
        var level = (ServerLevel) machine.getLevel();
        var status = layout == Layout.MATRIX ? Assembly.poll(level, machine, true)
                : LineOperations.run(level, machine, true).status();
        clearMessage = level.getGameTime() + 80;
        readings.set(4, Math.max(0, RESULTS.indexOf(status)));
        refresh();
        broadcastChanges();
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return machine == null || !player.isSpectator() && machine.inventory.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !stillValid(player)) return ItemStack.EMPTY;
        var slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        var stack = slot.getItem();
        var original = stack.copy();
        if (index < playerStart) {
            if (!moveItemStackTo(stack, playerStart, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!ConsoleInventory.unpacked(stack)) return ItemStack.EMPTY;
            int end = layout.settings() ? layout.inputs + layout.auxiliary : layout.inputs;
            if (!moveItemStackTo(stack, 0, end, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
