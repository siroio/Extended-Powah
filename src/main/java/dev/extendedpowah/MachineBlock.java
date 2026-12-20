package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

final class MachineBlock extends Block implements EntityBlock {
    final Technology.Spec spec;

    MachineBlock(Properties properties) {
        this(properties, null);
    }

    MachineBlock(Properties properties, Technology.Spec spec) {
        super(properties.strength(6, 1200).requiresCorrectToolForDrops().lightLevel(state -> spec == null ? 7 : 5 + 2 * spec.tier()));
        this.spec = spec;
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
        if (isCollector()) {
            return (world, pos, block, entity) -> {
                if (server.getGameTime() % 20 == 0) ((MachineEntity) entity).collect(server, server.getGameTime());
            };
        }
        if (spec != null && !isPress()) return (world, pos, block, entity) -> ((MachineEntity) entity).tick(server);
        if (!isPress()) return null;
        return (world, pos, block, entity) -> ((MachineEntity) entity).export(server);
    }
}
