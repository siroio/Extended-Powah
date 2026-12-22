package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

class MachineBlock extends Block implements EntityBlock {
    final Technology.Spec spec;

    MachineBlock(Properties properties) {
        this(properties, null);
    }

    MachineBlock(Properties properties, Technology.Spec spec) {
        super(properties.strength(6, 1200).requiresCorrectToolForDrops().lightLevel(state -> spec == null ? 7 : Math.min(15, 5 + 2 * spec.tier())));
        this.spec = spec;
    }

    static MachineBlock equipment(Properties properties, Technology.Spec spec) {
        properties.noOcclusion();
        if (spec.kind().equals("pipe")) return new ConduitBlock(properties, spec);
        if (spec.kind().equals("factory")) return new FacingMachineBlock(properties, spec);
        return switch (spec.family()) {
            case "energizing_orb", "energizing_rod", "ender_gate", "energy_hopper", "energy_discharger" ->
                    new MountedMachine(properties, spec);
            case "magmator", "furnator" -> new FacingMachineBlock(properties, spec);
            case "player_transmitter" -> new TransmitterBlock(properties, spec);
            default -> new MachineBlock(properties, spec);
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (spec != null && spec.family().equals("solar_panel")) return box(0, 0, 0, 16, 1, 16);
        if (this instanceof LineBlock line && line.station == Beamline.Station.PEDESTAL)
            return box(1, 0, 1, 15, 14.25, 15);
        return super.getShape(state, level, pos, context);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connectedState(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    BlockState connectedState(BlockState state, Level level, BlockPos pos) {
        if (this instanceof NeighborMachine connected) {
            for (var side : Direction.values()) {
                var neighbor = pos.relative(side);
                if (level.isLoaded(neighbor))
                    state = connected.connect(state, side, level.getBlockState(neighbor), level, neighbor);
            }
        }
        return state;
    }

    boolean isPress() { return spec == null ? this == ExtendedPowah.PRESS.get() : spec.kind().equals("press"); }
    boolean isCollector() { return spec == null ? this == ExtendedPowah.COLLECTOR.get() : spec.kind().equals("collector"); }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int data) {
        if (id < 0 || id > QuantumShow.HARVEST.ordinal()) return false;
        if (level.isClientSide()) QuantumVisuals.start(level, pos, QuantumShow.values()[id], data == 1);
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != ExtendedPowah.MACHINE.get()) return null;
        if (level.isClientSide() && (isPress() || this == ExtendedPowah.MATRIX.get()))
            return (world, pos, block, entity) -> ((MachineEntity) entity).checkCasing(world);
        if (!(level instanceof ServerLevel server)) return null;
        if (this == ExtendedPowah.MATRIX.get())
            return (world, pos, block, entity) -> {
                var machine = (MachineEntity) entity;
                if (machine.control.run(server, machine, true)) Assembly.tick(server, machine);
            };
        if (isCollector()) {
            return (world, pos, block, entity) -> {
                var machine = (MachineEntity) entity;
                if (machine.control.run(server, machine, true) && (machine.resonant || server.getGameTime() % 20 == 0)) machine.collect(server, server.getGameTime());
            };
        }
        if (spec != null && !isPress()) return (world, pos, block, entity) -> ((MachineEntity) entity).tick(server);
        if (!isPress()) return null;
        return (world, pos, block, entity) -> ((MachineEntity) entity).export(server);
    }
}
