package dev.extendedpowah;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

final class LineBlock extends MachineBlock {
    static final int BEAM = 12;
    static final int PROJECTION = 13;
    final Beamline.Station station;

    LineBlock(Properties properties, Beamline.Station station) {
        super(properties.noOcclusion());
        this.station = station;
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, net.minecraft.core.BlockPos pos, int id, int data) {
        if (id == PROJECTION && station == Beamline.Station.PEDESTAL && data >= 0 && data < 4) {
            if (level.isClientSide() && level.getBlockEntity(pos) instanceof MachineEntity target)
                target.inventory.project(PhaseStation.SIDES.get(data).getOpposite(), level.getGameTime());
            return true;
        }
        if (id != BEAM || station != Beamline.Station.SPLITTER
                && station != Beamline.Station.PULSAR && station != Beamline.Station.CONTROL && Frontier.of(station) == null) return super.triggerEvent(state, level, pos, id, data);
        if (level.isClientSide()) QuantumVisuals.illuminate(level, pos);
        return true;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != ExtendedPowah.MACHINE.get() || !(level instanceof ServerLevel server)
                || station == Beamline.Station.RECEIVER || station == Beamline.Station.PEDESTAL) return null;
        return (world, pos, block, entity) -> {
            var machine = (MachineEntity) entity;
            if ((station == Beamline.Station.CORE || station == Beamline.Station.PULSAR || station == Beamline.Station.UNIVERSE) && machine.emitting())
                machine.output(server);
            if (station == Beamline.Station.CONTROL && server.getGameTime() % 4 == 0)
                CosmicRig.updateProbes(server, machine);
            if (server.getGameTime() >= machine.nextLineCheck && machine.control.run(server, machine, server.hasNeighborSignal(pos))) {
                var result = LineOperations.run(server, machine, true);
                machine.control.status = result.status();
                if (result.status().equals("success")) machine.control.activeUntil = server.getGameTime() + 20;
                if (station == Beamline.Station.FIELD_CELL) machine.nextLineCheck = server.getGameTime() + 10;
                else if (!result.status().equals("success")) machine.nextLineCheck = server.getGameTime() + 4;
            }
        };
    }
}
