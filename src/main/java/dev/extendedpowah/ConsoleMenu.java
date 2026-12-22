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
    static final List<String> RESULTS = List.of("", "frame", "phase", "formula", "unpack", "drain",
            "resonance", "job", "unloaded", "prism", "obstruction", "span", "lens", "receiver", "incoherent",
            "tower", "ingredients", "coolant", "electron", "positron", "power", "full", "ready", "success",
            "warehouse", "sample", "reagents", "pending", "buffered", "fuel", "field_isotope", "field_neutron",
            "field_plasma", "field_pulsar", "baseline", "awaiting", "winding_fuel", "iron", "coil", "cell", "lamp",
            "detuned", "bank", "locked", "ambiguous", "compression_core", "compression_sensor",
            "compression_cell", "compression_coil", "compression_mixed", "compression_phase", "compression_fuel", "compression_bank",
            "need_field_cell", "need_fields", "negative_full", "feedback", "probe_missing", "need_vacuum_cavity",
            "need_neutron_reflector", "need_coherence_array", "need_seed", "star_dimension", "star_fields", "star_fuel", "star_full",
            "focus_stock", "crown_stock", "missing_vault", "base", "select",
            "dense_signal", "dense_star", "dense_seed", "dense_done",
            "dense_owner", "dense_start", "dense_fields", "dense_shard",
            "dense_empty", "dense_full", "dense_pipe", "dense_send",
            "dense_ready", "dense_low");
    final Layout layout;
    final int playerStart;
    final SimpleContainerData readings = new SimpleContainerData(38);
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
            int y = (layout == Layout.CONTROL ? 42 : 52) + 20 * (n / 3);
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
        if (owner != null) {
            refresh();
            if (layout == Layout.SOURCE || layout == Layout.ARRAY || layout == Layout.CONTROL) scan((ServerLevel) owner.getLevel(), false);
        }
    }

    boolean linked() {
        return layout == Layout.ARRAY || layout == Layout.LINE || layout == Layout.CORE || layout == Layout.PULSAR || layout == Layout.MATRIX;
    }

    boolean canStart() { return linked() || layout == Layout.SOURCE || layout == Layout.CONTROL; }

    CosmicProgram program() {
        return CosmicProgram.ALL.get(Math.clamp(readings.get(17), 0, CosmicProgram.ALL.size() - 1));
    }

    private void sampleFields(ServerLevel level) {
        var center = machine.getBlockPos();
        var cell = CosmicRig.cell(level, center);
        readings.set(17, machine.program.ordinal());
        for (var channel : FieldBank.CHANNELS)
            {
                var stored = cell == null ? BigInteger.ZERO : cell.fields.stored(channel);
                readings.set(18 + channel.ordinal(), stored.min(BigInteger.valueOf(32767)).intValue());
                measure(26 + 2 * channel.ordinal(), stored);
            }
        for (int side : CosmicProgram.SIDES) {
            readings.set(side < 0 ? 15 : 16, CosmicRig.actual(level, center, side));
            readings.set(side < 0 ? 24 : 25, cell == null ? 0 : machine.program.target(cell.fields, side));
        }
    }

    private void measure(int index, BigInteger value) {
        measure(readings, index, value);
    }

    static void measure(SimpleContainerData readings, int index, BigInteger value) {
        var digits = value.toString();
        readings.set(index, Integer.parseInt(digits.substring(0, Math.min(4, digits.length()))));
        readings.set(index + 1, digits.length() - 1);
    }

    String amount(int index) {
        return amount(readings, index);
    }

    static String amount(SimpleContainerData readings, int index) {
        var number = Integer.toString(readings.get(index));
        int exponent = readings.get(index + 1);
        return exponent < 4 ? number : number.charAt(0) + "." + number.substring(1) + "E" + exponent;
    }

    boolean star() {
        return layout == Layout.PULSAR && readings.get(17) == -1;
    }

    Degeneracy burn() {
        int mode = readings.get(17);
        return layout == Layout.PULSAR && mode > 0 ? Degeneracy.values()[mode - 1] : null;
    }

    Component message() {
        int id = readings.get(4);
        if (layout == Layout.CONTROL) {
            if (id == 0) return label("control");
            if (id == RESULTS.indexOf("ready")) return label("field_ready");
            var result = LineOperations.message(RESULTS.get(id));
            if (readings.get(11) == 2)
                return Component.literal("Δ " + readings.get(12) + " " + readings.get(13) + " " + readings.get(14) + "  ").append(result);
            return result;
        }
        if (readings.get(7) > 0 && (id == 0 || id == RESULTS.indexOf("job")))
            return label("working", readings.get(7) - 1, amount(8));
        if (star() && id == 0) return label("star_setup");
        var burn = burn();
        if (burn != null && (id == 0 || readings.get(11) != 2)) {
            var header = label("compression_dial", readings.get(15), burn.west, readings.get(16), burn.east);
            return header.copy().append("\n").append(id == 0 ? label("compression_help") : LineOperations.message(RESULTS.get(id)));
        }
        if (layout == Layout.LINE && readings.get(15) > 0) {
            int signal = readings.get(15) - 1;
            var selected = LineOperations.selectedRoute(signal);
            var header = selected == null ? label("recombine_auto", signal)
                    : label("recombine", signal, ItemBatch.stack(selected.outputs.getFirst()).getHoverName());
            return id <= 0 ? header : header.copy().append("\n").append(LineOperations.message(RESULTS.get(id)));
        }
        if (layout == Layout.ARRAY && (id == 0 || readings.get(11) != 2)) {
            int mode = readings.get(17);
            var head = mode == 0 ? label("measure", readings.get(15), readings.get(16))
                    : label("operation", readings.get(15), readings.get(16),
                    ItemBatch.stack(Beamline.Process.values()[mode - 1].outputs.getFirst()).getHoverName());
            return id <= 0 ? head : head.copy().append("\n").append(LineOperations.message(RESULTS.get(id)));
        }
        if ((layout == Layout.SOURCE || layout == Layout.ARRAY || layout == Layout.PULSAR) && id > 0 && readings.get(11) != 0) {
            var prefix = readings.get(11) == 1 ? LineOperations.message("phase", readings.get(12), readings.get(13), readings.get(14))
                    : label("offset", readings.get(12), readings.get(13), readings.get(14)).copy();
            return prefix.append("\n").append(LineOperations.message(RESULTS.get(id)));
        }
        if (layout == Layout.MATRIX && readings.get(31)>0 && (id == 0 || id == RESULTS.indexOf("formula"))) {
            var spec = Technology.ASSEMBLY.get(readings.get(31)-1);
            return label("component",new ItemStack(MachineEntity.item(spec.catalyst())).getHoverName(),spec.catalystCount());
        }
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
        if (layout == Layout.CONTROL) sampleFields(level);
        if (layout == Layout.FACTORY) {
            measure(26, Factory.peak(machine));
            measure(28, machine.factory.processed);
        }
        if (machine.station() == Beamline.Station.STAR_LOOM) {
            var mode = VacuumAmplifier.mode(level,machine);
            readings.set(26,mode.ordinal());
            if (mode != VacuumAmplifier.Mode.NORMAL) {
                readings.set(27,machine.dense.stage());
                readings.set(28,machine.dense.output().coefficient());
                readings.set(29,machine.dense.input().coefficient());
                readings.set(30,level.getBestNeighborSignal(center));
                scan(level,false);
            }
        }
        if (machine.station() == Beamline.Station.RECOMBINER) {
            int signal = level.getBestNeighborSignal(center);
            if (readings.get(15) != signal + 1) readings.set(4, 0);
            readings.set(15, signal + 1);
        }
        if (layout == Layout.PULSAR) {
            var input = PhaseStation.ingredients(level, machine);
            var modes = CompressionRig.modes(input);
            int selection = ArtificialStar.selected(input) ? -1 : modes.size() == 1 ? modes.getFirst().ordinal() + 1 : 0;
            if (selection != readings.get(17) && readings.get(4) != RESULTS.indexOf("success")) readings.set(4, 0);
            readings.set(17, selection);
            if (selection > 0) {
                readings.set(15, CompressionRig.signal(level, center, -1));
                readings.set(16, CompressionRig.signal(level, center, 1));
            }
        }
        if (layout == Layout.ARRAY) {
            var line = Frontier.of(machine.station());
            var dial = FrontierRig.dial(level, center);
            var reading = dial.reading(line);
            var mode = dial.process(line);
            if (readings.get(15) != reading.a() || readings.get(16) != reading.b()) readings.set(4, 0);
            readings.set(15, reading.a());
            readings.set(16, reading.b());
            readings.set(17, mode == null ? 0 : mode.ordinal() + 1);
        }
        if (layout == Layout.MATRIX) {
            var job = machine.crafter.job;
            var source = machine.inventory.feed(level);
            var spec = Technology.upgrade(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(source.getItem(0).getItem()).toString());
            readings.set(31, job == null && spec!=null && spec.component()!=null
                    ? Technology.ASSEMBLY.indexOf(spec)+1 : 0);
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

    private void scan(ServerLevel level, boolean execute) {
        var result = LineOperations.run(level, machine, execute);
        var path = result.path();
        var fault = result.fault();
        readings.set(11, 0);
        if (fault != null) {
            var delta = fault.subtract(machine.getBlockPos());
            readings.set(11, 2);
            readings.set(12, delta.getX());
            readings.set(13, delta.getY());
            readings.set(14, delta.getZ());
        } else if (path != null) {
            readings.set(11, 1);
            readings.set(12, path.west().phase());
            readings.set(13, path.up().phase());
            readings.set(14, path.east().phase());
        }
        readings.set(4, Math.max(0, RESULTS.indexOf(result.status())));
        clearMessage = level.getGameTime() + 160;
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!canStart() || machine == null || !stillValid(player)) return false;
        if (VacuumAmplifier.mode((ServerLevel) machine.getLevel(),machine) != VacuumAmplifier.Mode.NORMAL
                && (!(player instanceof ServerPlayer user) || !machine.control.allowed(user,machine))) return false;
        boolean probe = layout == Layout.SOURCE || layout == Layout.ARRAY || layout == Layout.PULSAR || layout == Layout.CONTROL;
        if (button != 0 && !(button == 1 && probe) && !(button == 2 && layout == Layout.CONTROL)) return false;
        var level = (ServerLevel) machine.getLevel();
        if (layout == Layout.MATRIX) {
            clearMessage = level.getGameTime() + 80;
            readings.set(4, Math.max(0, RESULTS.indexOf(Assembly.poll(level, machine, true))));
        } else {
            if (button == 2) {
                machine.program = CosmicProgram.ALL.get((machine.program.ordinal() + 1) % CosmicProgram.ALL.size());
                machine.setChanged();
                CosmicRig.updateProbes(level, machine);
            }
            scan(level, button == 0);
        }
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
