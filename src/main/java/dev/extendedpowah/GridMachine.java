package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.HashSet;

abstract class GridMachine extends BlockEntity {
    private static final Direction[] SIDES = Direction.values();
    PowerGrid grid = new PowerGrid();
    int casingStage = -1;

    void checkCasing(Level level) {
        if (casingStage >= 0 && (level.getGameTime() + worldPosition.asLong()) % 20 != 0) return;
        casingStage = AcceleratorLayout.stage(part -> {
            var pos = worldPosition.offset(part.x(), part.y(), part.z());
            return level.isLoaded(pos) && Accelerator.matches(level.getBlockState(pos), part.kind());
        });
    }

    GridMachine(BlockPos pos, BlockState state) {
        super(ExtendedPowah.MACHINE.get(), pos, state);
    }

    MachineBlock block() { return (MachineBlock) getBlockState().getBlock(); }
    Technology.Spec spec() { return block().spec; }

    MachineEntity findPress(ServerLevel level) {
        var queue = new ArrayDeque<BlockPos>();
        var seen = new HashSet<BlockPos>();
        queue.add(worldPosition);
        seen.add(worldPosition);
        while (!queue.isEmpty()) {
            BlockPos current = queue.remove();
            for (Direction side : SIDES) {
                var next = current.relative(side);
                if (!level.isLoaded(next)) continue;
                var state = level.getBlockState(next);
                if (state.is(ExtendedPowah.PIPE.get())) {
                    if (seen.add(next)) queue.add(next);
                } else if (!current.equals(worldPosition) && state.getBlock() instanceof MachineBlock machine && (machine.isPress() || machine == ExtendedPowah.MATRIX.get())
                        && level.getBlockEntity(next) instanceof MachineEntity press) {
                    return press;
                }
            }
        }
        return null;
    }

    void collect(ServerLevel level, long tick) {
        var base = level.getBlockState(worldPosition.below());
        boolean higgs = base.is(ExtendedPowah.HIGGS_CORE.get());
        boolean unlimited = higgs || base.is(ExtendedPowah.TACHYON_CORE.get());
        if (!unlimited && (!PhotonCycle.strikes(tick) || !level.dimension().equals(QuantumKey.DESTINATION)
                || !PhotonPulse.openSky(level, worldPosition))) return;

        boolean cooled = unlimited || base.is(ExtendedPowah.QUARK_CORE.get());
        if (!cooled && grid.coolant() == 0) return;
        var press = findPress(level);
        if (press == null || !grid.harvest(press.grid, level.hasNeighborSignal(worldPosition), cooled, higgs)) return;
        if (!cooled) setChanged();
        press.setChanged();
        signal(level, QuantumShow.HARVEST);
    }

    void signal(ServerLevel level, QuantumShow show) {
        level.blockEvent(worldPosition, getBlockState().getBlock(), show.ordinal(), 0);
    }

    void export(ServerLevel level) {
        if (grid.stored().energy().signum() == 0 || !level.hasNeighborSignal(worldPosition)) return;
        for (Direction side : SIDES) {
            var target = worldPosition.relative(side);
            if (!level.isLoaded(target)) continue;
            int sent = grid.export(amount -> MachineEntity.send(level, target, side.getOpposite(), amount));
            if (sent > 0) setChanged();
        }
    }

    CompoundTag contents() {
        var tag = new CompoundTag();
        tag.putByteArray("energy", grid.stored().energy().toByteArray());
        tag.putByteArray("particles", grid.stored().particles().toByteArray());
        tag.putByteArray("multiplier", grid.multiplier().toByteArray());
        tag.putInt("coolant", grid.coolant());
        return tag;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(DataComponents.CUSTOM_DATA, CustomData.of(contents()));
    }
}
