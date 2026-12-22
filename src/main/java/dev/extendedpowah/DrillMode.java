package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

enum DrillMode {
    SINGLE(0, "single"), PLANE(2, "plane"), VEIN(4, "vein");

    static final List<DrillMode> MODES = List.of(values());
    private static final Map<ServerPlayer, Cut> PENDING = new WeakHashMap<>();
    private static final Direction[] SIDES = Direction.values();
    private record Cut(ResourceKey<Level> dimension, BlockPos pos, BlockState state, ItemStack tool,
                       Direction.Axis axis, DrillMode mode) {}

    final int level;
    final String id;

    DrillMode(int level, String id) {
        this.level = level;
        this.id = id;
    }

    static int module(ItemStack tool) {
        return GearTuning.CONTROL.level(tool) < 4 ? 0 : tool.getOrDefault(GearTuning.drillModule.get(), 0);
    }

    static DrillMode selected(ItemStack stack) {
        int id = stack.getOrDefault(GearTuning.drillMode.get(), 0);
        if (id <= 0 || id >= MODES.size()) return SINGLE;
        var mode = MODES.get(id);
        return GearTuning.CONTROL.level(stack) >= mode.level ? mode : SINGLE;
    }

    DrillMode next(int control) {
        var next = MODES.get((ordinal() + 1) % MODES.size());
        return control >= next.level ? next : SINGLE;
    }

    static void queue(ItemStack tool, BlockState state, BlockPos pos, ServerPlayer player) {
        if (player.isShiftKeyDown() || state.hasBlockEntity() || PENDING.containsKey(player)) return;
        var mode = selected(tool);
        if (mode == SINGLE || mode == VEIN && !state.is(Tags.Blocks.ORES) && !state.is(ExtendedPowah.QUANTUM_ORE.get())) return;
        var axis = Direction.Axis.Y;
        if (mode == PLANE) {
            if (!(player.pick(player.blockInteractionRange(), 1, false) instanceof BlockHitResult hit)
                    || !hit.getBlockPos().equals(pos)) return;
            axis = hit.getDirection().getAxis();
        }
        PENDING.put(player, new Cut(player.level().dimension(), pos.immutable(), state, tool, axis, mode));
    }

    static void finish(ServerPlayer player) {
        var cut = PENDING.get(player);
        if (cut == null) return;
        try {
            var level = (ServerLevel) player.level();
            if (!cut.dimension.equals(level.dimension()) || !level.isLoaded(cut.pos) || !level.getBlockState(cut.pos).isAir()
                    || !player.isAlive() || player.isSpectator() || player.isShiftKeyDown()
                    || player.getMainHandItem() != cut.tool || selected(cut.tool) != cut.mode) return;
            if (cut.mode == VEIN) followVein(level, player, cut);
            else plane(level, player, cut);
        } finally {
            PENDING.remove(player);
        }
    }

    private static void plane(ServerLevel level, ServerPlayer player, Cut cut) {
        int radius = module(cut.tool) == 1 ? 2 : 1;
        for (int a = -radius; a <= radius; a++) for (int b = -radius; b <= radius; b++) {
            if (a == 0 && b == 0) continue;
            var pos = switch (cut.axis) {
                case X -> cut.pos.offset(0, a, b);
                case Y -> cut.pos.offset(a, 0, b);
                case Z -> cut.pos.offset(a, b, 0);
            };
            mine(level, player, cut, pos);
        }
    }

    private static void followVein(ServerLevel level, ServerPlayer player, Cut cut) {
        var queue = new ArrayDeque<BlockPos>();
        var seen = new HashSet<BlockPos>();
        queue.add(cut.pos);
        seen.add(cut.pos);
        int remaining = (GearTuning.CONTROL.level(cut.tool) == 5 ? 32 : 16)
                * (module(cut.tool) == 1 ? 2 : 1) - 1;
        while (!queue.isEmpty()) {
            var current = queue.removeFirst();
            for (var direction : SIDES) {
                var pos = current.relative(direction);
                if (!seen.add(pos) || !mine(level, player, cut, pos)) continue;
                if (--remaining == 0) return;
                queue.addLast(pos);
            }
        }
    }

    private static boolean mine(ServerLevel level, ServerPlayer player, Cut cut, BlockPos pos) {
        if (!level.isLoaded(pos) || !level.getWorldBorder().isWithinBounds(pos) || !player.mayInteract(level, pos)
                || player.getMainHandItem() != cut.tool || player.distanceToSqr(pos.getCenter()) > 100) return false;
        var state = level.getBlockState(pos);
        if (module(cut.tool) == 2 && !state.equals(cut.state)) return false;
        if (state.isAir() || state.hasBlockEntity() || !state.getFluidState().isEmpty()
                || state.getDestroySpeed(level, pos) < 0 || !cut.tool.isCorrectToolForDrops(state)) return false;
        if ((cut.mode == VEIN || module(cut.tool) == 2) && !state.is(cut.state.getBlock())) return false;
        return player.gameMode.destroyBlock(pos) && level.getBlockState(pos).isAir();
    }
}
