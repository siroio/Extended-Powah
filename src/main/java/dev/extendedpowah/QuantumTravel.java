package dev.extendedpowah;

import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

final class QuantumTravel {
    static final net.minecraft.resources.ResourceKey<Level> COSMOS = net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.DIMENSION, ModIds.key("artificial_universe"));
    static final net.minecraft.resources.ResourceKey<Level> HORIZON = net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.DIMENSION, ModIds.key("afterglow"));
    private static final String HOME = "extendedpowah:home";
    static final String GRACE_END = "extendedpowah:grace_end";

    static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("quantumreturn")
                .executes(context -> leave(context.getSource().getPlayerOrException()) ? 1 : 0));
    }

    static boolean remote(Level level) {
        return level.dimension().equals(QuantumKey.DESTINATION) || level.dimension().equals(COSMOS) || level.dimension().equals(HORIZON);
    }

    static void useKey(ServerPlayer player) {
        useKey(player, false);
    }

    static void useKey(ServerPlayer player, boolean anchor) {
        travel(player, anchor ? COSMOS : QuantumKey.DESTINATION);
    }

    static void travel(ServerPlayer player, net.minecraft.resources.ResourceKey<Level> key) {
        var source = player.level();
        if (remote(source)) {
            leave(player);
        } else if (source.dimension().equals(Level.OVERWORLD)) {
            var destination = source.getServer().getLevel(key);
            var home = player.blockPosition();
            if (destination != null && move(player, destination, BlockPos.ZERO)) {
                player.getPersistentData().putLong(HOME, home.asLong());
                player.getPersistentData().putLong(GRACE_END, destination.getGameTime() + 140);
                player.sendSystemMessage(Component.translatable(key == HORIZON ? "item.extendedpowah.horizon_key.hint" : key == COSMOS ? "message.extendedpowah.cosmic_arrival" : "message.extendedpowah.arrival"));
            } else if (destination == null) {
                player.sendSystemMessage(Component.translatable("message.extendedpowah.unavailable"));
            }
        } else {
            player.sendSystemMessage(Component.translatable("message.extendedpowah.wrong_world"), true);
        }
    }

    private static boolean leave(ServerPlayer player) {
        if (!remote(player.level())) {
            player.sendSystemMessage(Component.translatable("message.extendedpowah.wrong_world"), true);
            return false;
        }
        var overworld = player.level().getServer().overworld();
        var data = player.getPersistentData();
        var home = data.contains(HOME) ? BlockPos.of(QuantumKey.readLong(data, HOME)) : QuantumKey.spawn(overworld);
        if (!move(player, overworld, home)) return false;
        data.remove(HOME);
        data.remove(GRACE_END);
        return true;
    }

    private static boolean move(ServerPlayer player, ServerLevel target, BlockPos anchor) {
        var pos = landing(target, anchor);
        if (pos == null && target.dimension().equals(Level.OVERWORLD)) {
            pos = landing(target, QuantumKey.spawn(target));
        }
        if (pos == null || !QuantumKey.teleport(player, target, pos)) {
            player.sendSystemMessage(Component.translatable("message.extendedpowah.no_landing"));
            return false;
        }
        player.resetFallDistance();
        player.setDeltaMovement(Vec3.ZERO);
        return true;
    }

    static BlockPos landing(ServerLevel level, BlockPos anchor) {
        if (safe(level, anchor)) return anchor;
        for (var column : BlockPos.spiralAround(anchor, 12, Direction.EAST, Direction.SOUTH)) {
            if (!level.getWorldBorder().isWithinBounds(column)) continue;
            int surface = level.getChunkAt(column).getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    column.getX() & 15, column.getZ() & 15);
            var pos = new BlockPos(column.getX(), surface + 1, column.getZ());
            if (safe(level, pos)) return pos;
        }
        return null;
    }

    private static boolean safe(ServerLevel level, BlockPos feet) {
        var floor = feet.below();
        if (!level.getWorldBorder().isWithinBounds(feet) || !level.isInWorldBounds(floor)
                || !level.isInWorldBounds(feet.above())) return false;
        var state = level.getBlockState(floor);
        return state.isFaceSturdy(level, floor, Direction.UP) && state.getFluidState().isEmpty()
                && !state.is(Blocks.MAGMA_BLOCK) && !state.is(Blocks.CACTUS)
                && level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir();
    }
}
