package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.math.BigInteger;

abstract class GridMachine extends BlockEntity {
    private BulkLiquid liquid = BulkLiquid.EMPTY;
    private BulkLiquid.Supply supply;
    CoolantTank tank = CoolantTank.EMPTY;
    PowerGrid grid = new PowerGrid();
    final AssemblyCrafter crafter;
    final Factory factory;
    final ConsoleInventory inventory;
    final MatterSynthesis synthesis;
    final ResourceVault vault;
    final Stellar.Delivery delivery;
    final Regulator control = new Regulator();
    final FieldBank fields;
    final HarvestMachine harvest;
    String sample = "";
    CosmicProgram program;
    int research;
    int growth;
    DenseFlux dense = DenseFlux.EMPTY;
    boolean awakened;
    int sensorBits = -1;
    long nextLineCheck;
    long nextLineFlash;
    int casingStage = -1;
    int fuel;
    boolean resonant;
    private boolean connectionsReady;
    String owner = "";
    String dimension = "";
    BlockPos link = BlockPos.ZERO;
    final java.util.List<String> ingredients = new java.util.ArrayList<>();

    void checkCasing(Level level) {
        if (casingStage >= 0 && (level.getGameTime() + worldPosition.asLong()) % 20 != 0) return;
        java.util.function.Predicate<AcceleratorLayout.Part> present = part -> {
            var pos = worldPosition.offset(part.x(), part.y(), part.z());
            return level.isLoaded(pos) && Accelerator.matches(level.getBlockState(pos), part.kind());
        };
        casingStage = block() == ExtendedPowah.MATRIX.get()
                ? (Assembly.FRAME.stream().allMatch(present) ? AcceleratorShell.ASSEMBLY_STAGE : 0)
                : AcceleratorLayout.stage(present);
    }

    GridMachine(BlockPos pos, BlockState state) {
        super(ExtendedPowah.MACHINE.get(), pos, state);
        crafter = state.is(ExtendedPowah.MATRIX.get()) ? new AssemblyCrafter() : null;
        factory = spec() != null && spec().kind().equals("factory") ? new Factory() : null;
        if (station() == Beamline.Station.CONTROL) program = CosmicProgram.CASIMIR;
        fields = FieldBank.forStation(station());
        harvest = HarvestMachine.create(station());
        inventory = ConsoleInventory.create(this);
        synthesis = station() == Beamline.Station.CORE ? new MatterSynthesis() : null;
        vault = station() == Beamline.Station.VAULT ? new ResourceVault(this) : null;
        delivery = station() == Beamline.Station.COLUMN || station() == Beamline.Station.COMPRESSOR
                || station() == Beamline.Station.FORGE || Frontier.of(station()) != null ? new Stellar.Delivery() : null;
    }

    Beamline.Station station() { return block() instanceof LineBlock line ? line.station : null; }
    MachineBlock block() { return (MachineBlock) getBlockState().getBlock(); }
    Technology.Spec spec() { return block().spec; }

    BulkLiquid stock() {
        if (!FluidMachine.isGenerator(this)) return liquid;
        if (supply == null) supply = new BulkLiquid.Supply(FluidMachine.product(this));
        return supply.available(level.getGameTime());
    }

    void updateStock(BulkLiquid next) {
        if (supply != null) supply.remaining = next;
        else liquid = next;
    }

    @Override
    public void setRemoved() {
        if (getLevel() instanceof ServerLevel && getBlockState().getBlock() instanceof ConduitBlock) StorageLink.invalidate();
        super.setRemoved();
    }

    boolean isPipe() { return spec() != null && spec().kind().equals("pipe"); }

    boolean hasPowerPort() {
        if (isPipe()) return spec().carries(Technology.Medium.POWER);
        return !block().isCollector() && vault == null && station() != Beamline.Station.PEDESTAL
                && station() != Beamline.Station.FIELD_CELL && (spec() == null || !spec().line().bulkFluid());
    }

    int acceptedPower(int request) {
        if (request <= 0 || isRemoved() || emitting()) return 0;
        var limit = inputLimit();
        if (limit == null) return request;
        return limit.energy().subtract(grid.stored().energy()).max(BigInteger.ZERO)
                .min(BigInteger.valueOf(request)).intValue();
    }

    boolean emitting() {
        if (station() == Beamline.Station.PULSAR || station() == Beamline.Station.UNIVERSE) return true;
        if (synthesis != null) return level != null && !synthesis.pending() && inventory.auxiliary.isEmpty()
                && !level.getBlockState(worldPosition.above()).is(net.minecraft.world.level.block.Blocks.BARREL);
        if (spec() != null && (spec().kind().equals("generator") || spec().family().equals("ender_gate")
                || spec().family().equals("energy_discharger"))) return true;
        return (block().isPress() || spec() != null && spec().kind().equals("storage"))
                && level != null && level.hasNeighborSignal(worldPosition);
    }

    Flux inputLimit() {
        if (harvest != null) return Extraction.power(harvest.level);
        return program == null ? null : program.cost;
    }

    boolean accepts(ServerLevel level, Technology.Medium medium) {
        if (vault != null || station() == Beamline.Station.FIELD_CELL || station() == Beamline.Station.PEDESTAL) return false;
        var limit = inputLimit();
        if (limit != null) return switch (medium) {
            case POWER -> grid.stored().energy().compareTo(limit.energy()) < 0;
            case QUARKS -> grid.stored().particles().compareTo(limit.particles()) < 0;
            default -> false;
        };
        if (block().isPress() || station() != null) return !emitting();
        if (block() == ExtendedPowah.MATRIX.get()) return true;
        if (spec() == null) return false;
        return switch (spec().kind()) {
            case "factory" -> medium == Technology.Medium.POWER;
            case "storage" -> !level.hasNeighborSignal(worldPosition);
            case "charger", "processor", "wireless" -> medium == Technology.Medium.POWER
                    && !spec().family().equals("energy_discharger") && !spec().family().equals("ender_gate");
            default -> false;
        };
    }

    MachineEntity findPress(ServerLevel level) {
        return PipeNetwork.firstSink(level, worldPosition);
    }

    void collect(ServerLevel level, long tick) {
        if (!grid.stored().equals(Flux.EMPTY)) PipeNetwork.push(level, this);
        var base = level.getBlockState(worldPosition.below());
        boolean higgs = base.is(ExtendedPowah.HIGGS_CORE.get());
        boolean unlimited = higgs || base.is(ExtendedPowah.TACHYON_CORE.get());
        if (!unlimited && (!PhotonCycle.strikes(tick) || !level.dimension().equals(QuantumKey.DESTINATION)
                || !PhotonPulse.openSky(level, worldPosition))) return;

        boolean cooled = unlimited || base.is(ExtendedPowah.QUARK_CORE.get());
        if (!cooled && grid.coolant() == 0) return;
        if (findPress(level) == null) return;
        var boost = spec() == null ? BigInteger.ONE : spec().stage().rate();
        if (resonant) boost = boost.multiply(Resonator.GAIN);
        if (!grid.harvest(grid, level.hasNeighborSignal(worldPosition), cooled, higgs, boost)) return;
        setChanged();
        PipeNetwork.push(level, this);
        if (!resonant || tick % 20 == 0) signal(level, QuantumShow.HARVEST);
    }

    void signal(ServerLevel level, QuantumShow show) {
        level.blockEvent(worldPosition, getBlockState().getBlock(), show.ordinal(), 0);
    }

    void tick(ServerLevel level) {
        if (!connectionsReady) {
            connectionsReady = true;
            var connected = block().connectedState(getBlockState(), level, worldPosition);
            if (connected != getBlockState()) level.setBlockAndUpdate(worldPosition, connected);
        }
        if (factory != null) factory.processed = BigInteger.ZERO;
        if (!control.run(level, this, true)) return;
        if (spec() != null && spec().line().bulkFluid()) {
            FluidMachine.generate(level, this);
            return;
        }
        if (isPipe()) {
            if (level.getGameTime() % 4 == 0) PipeNetwork.pump(level, this);
            return;
        }
        if (factory != null) factory.tick(level, this);
        else Equipment.tick(level, this);
    }

    void output(ServerLevel level) {
        if (grid.stored().equals(Flux.EMPTY)) return;
        PipeNetwork.distribute(level, this, true);
    }

    void export(ServerLevel level) {
        if (!grid.stored().equals(Flux.EMPTY) && control.run(level, this, level.hasNeighborSignal(worldPosition))) output(level);
    }

    void loadState(CompoundTag tag) {
        control.load(tag);
        research = (int) QuantumKey.readLong(tag,"research") & 2047;
        long savedGrowth = QuantumKey.readLong(tag, "growth");
        growth = savedGrowth >= 0 && savedGrowth <= 4 ? (int)savedGrowth : 0;
        if (station() == Beamline.Station.STAR_LOOM)
            dense = DenseFlux.decode(MachineEntity.text(tag,"denseFlux"));
        awakened = station() == Beamline.Station.UNIVERSE && growth == 4
                && "cosmos-2048".equals(MachineEntity.text(tag,"awakening"));
        resonant = Resonator.supports(spec()) && Resonator.installed(tag);
        if (crafter != null) crafter.load(tag);
        if (factory != null) factory.load(tag);
        if (synthesis != null) synthesis.load(tag);
        if (vault != null) vault.load(tag);
        if (fields != null) fields.load(tag);
        if (harvest != null) harvest.load(tag);
        if (program != null) program = CosmicProgram.ALL.get(Math.clamp(QuantumKey.readLong(tag, "cosmicProgram"), 0, CosmicProgram.ALL.size() - 1));
        if (vault != null || station() == Beamline.Station.DRILL) {
            String id = MachineEntity.text(tag, "sample");
            sample = BulkStock.ALLOWED.contains(id) ? id : "";
        }
        if (delivery != null) {
            delivery.clear();
            String id = MachineEntity.text(tag, "stellar");
            for (var plan : Stellar.values()) {
                if (!plan.name().equals(id) || plan.recipe.station != station()) continue;
                for (var part : plan.parts)
                    delivery.receive(plan, part, MachineEntity.amount(tag, "delivered/" + part.item()));
            }
        }
        if (FluidMachine.isTank(this)) liquid = BulkLiquid.restore(MachineEntity.text(tag, "fluidKind"), QuantumKey.readLong(tag, "fluidAmount"));
        tank = CoolantTank.restore(QuantumKey.readLong(tag, "coolantTier"), QuantumKey.readLong(tag, "coolantTicks"));
        owner = MachineEntity.text(tag, "owner");
        dimension = MachineEntity.text(tag, "dimension");
        link = BlockPos.of(QuantumKey.readLong(tag, "link"));
        ingredients.clear();
        String inputs = MachineEntity.text(tag, "ingredients");
        if (!inputs.isBlank()) ingredients.addAll(java.util.List.of(inputs.split(",")));
    }

    Flux processingCost(Flux base) {
        if (spec() == null) return base;
        var divisor = BigInteger.TWO.pow(spec().tier());
        return new Flux(base.energy().divide(divisor), base.particles().divide(divisor));
    }

    CompoundTag contents() {
        var tag = new CompoundTag();
        control.save(tag);
        if (research != 0) tag.putInt("research",research);
        if (growth > 0) tag.putInt("growth",growth);
        if (!dense.equals(DenseFlux.EMPTY)) tag.putString("denseFlux",dense.encode());
        if (awakened) tag.putString("awakening","cosmos-2048");
        tag.putByteArray("energy", grid.stored().energy().toByteArray());
        tag.putByteArray("particles", grid.stored().particles().toByteArray());
        tag.putByteArray("multiplier", grid.multiplier().toByteArray());
        tag.putInt("coolant", grid.coolant());
        if (liquid.kind() != BulkLiquid.Kind.NONE) {
            tag.putString("fluidKind", liquid.kind().name());
            tag.putLong("fluidAmount", liquid.amount());
        }
        if (tank.tier() > 0) {
            tag.putLong("coolantTier", tank.tier());
            tag.putLong("coolantTicks", tank.ticks());
        }
        if (resonant) tag.putLong(Resonator.TAG, 1);
        tag.putInt("fuel", fuel);
        tag.putString("owner", owner);
        tag.putString("dimension", dimension);
        tag.putLong("link", link.asLong());
        tag.putString("ingredients", String.join(",", ingredients));
        if (crafter != null) crafter.save(tag);
        if (factory != null) factory.save(tag);
        if (synthesis != null) synthesis.save(tag);
        if (vault != null) vault.save(tag);
        if (fields != null) fields.save(tag);
        if (harvest != null) harvest.save(tag);
        if (program != null) tag.putLong("cosmicProgram", program.ordinal());
        if (!sample.isEmpty()) tag.putString("sample", sample);
        if (delivery != null && delivery.plan() != null) {
            tag.putString("stellar", delivery.plan().name());
            for (var part : delivery.plan().parts)
                tag.putByteArray("delivered/" + part.item(), delivery.received(part).toByteArray());
        }
        return tag;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(DataComponents.CUSTOM_DATA, CustomData.of(contents()));
        if (inventory != null && !inventory.isEmpty()) components.set(DataComponents.CONTAINER, inventory.snapshot());
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return station() == Beamline.Station.PEDESTAL
                ? net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this) : null;
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        control.save(tag);
        if (research != 0) tag.putInt("research",research);
        if (growth > 0) tag.putInt("growth",growth);
        if (station() == Beamline.Station.PEDESTAL) {
            var image = net.minecraft.world.item.component.ItemContainerContents.fromItems(
                    java.util.List.of(inventory.getItem(0)));
            var ops = registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
            tag.put("slots", net.minecraft.world.item.component.ItemContainerContents.CODEC.encodeStart(ops, image).getOrThrow());
        }
        return tag;
    }
}
