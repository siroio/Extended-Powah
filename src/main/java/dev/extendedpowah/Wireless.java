package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

final class Wireless {
    private static final String SOURCE = "extendedpowah_ender_cell";
    private static final String DIMENSION = "extendedpowah_ender_dimension";

    static boolean bind(ServerLevel level, GridMachine machine, ServerPlayer player) {
        var owner = player.getUUID().toString();
        if (!machine.owner.isEmpty() && !machine.owner.equals(owner)) return false;
        var data = player.getPersistentData();
        var pos = machine.getBlockPos();
        switch (machine.spec().family()) {
            case "ender_cell" -> {
                data.putString(DIMENSION, MachineEntity.dimension(level));
                data.putLong(SOURCE, pos.asLong());
            }
            case "ender_gate" -> {
                if (!data.contains(SOURCE)) return false;
                var dimension = MachineEntity.text(data, DIMENSION);
                pos = BlockPos.of(QuantumKey.readLong(data, SOURCE));
                if (cell(level, dimension, pos, owner) == null) return false;
                machine.link = pos;
                machine.dimension = dimension;
            }
            case "player_transmitter" -> {}
            default -> { return false; }
        }
        machine.owner = owner;
        machine.setChanged();
        player.sendSystemMessage(Component.translatable("message.extendedpowah.link", pos.getX(), pos.getY(), pos.getZ()));
        return true;
    }

    private static MachineEntity cell(ServerLevel level, String dimension, BlockPos pos, String owner) {
        if (owner.isEmpty()) return null;
        for (var world : level.getServer().getAllLevels()) {
            if (MachineEntity.dimension(world).equals(dimension) && world.isLoaded(pos)
                    && world.getBlockEntity(pos) instanceof MachineEntity source && source.spec() != null
                    && source.spec().family().equals("ender_cell") && owner.equals(source.owner)) return source;
        }
        return null;
    }

    static void pull(ServerLevel level, GridMachine gate) {
        var cell = cell(level, gate.dimension, gate.link, gate.owner);
        if (cell == null) return;
        var stage = Technology.STAGES.get(Math.min(gate.spec().tier(), cell.spec().tier()) - 1);
        var stored = cell.grid.stored();
        if (stored.equals(Flux.EMPTY)) return;
        cell.grid.transfer(gate.grid, new Flux(stage.limit(stored.energy()), stage.limit(stored.particles())));
        cell.setChanged();
        gate.setChanged();
    }

    static void charge(ServerLevel level, GridMachine transmitter) {
        if (transmitter.owner.isEmpty() || transmitter.grid.stored().energy().signum() == 0) return;
        for (var player : level.getServer().getPlayerList().getPlayers()) {
            if (player.getUUID().toString().equals(transmitter.owner)) {
                Equipment.chargeContents(transmitter, player.getInventory(), false);
                return;
            }
        }
    }
}
