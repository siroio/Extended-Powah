package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import static dev.extendedpowah.PowerGrid.compact;

final class FieldTools {
    record Construction(int placed, int remaining, int blocked, int unloaded) {}
    record Survey(int count, Flux balance) {}

    static boolean use(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return false;
        var spec = ExtendedPowah.spec(event.getItemStack().getItem());
        if (spec == null) return false;
        boolean probe = spec.family().equals("flux_probe");
        if (!probe && !spec.family().equals("frame_projector")) return false;
        var pos = event.getPos();
        var target = event.getLevel().getBlockEntity(pos) instanceof MachineEntity machine ? machine : null;
        var line = target == null ? null : Frontier.of(target.station());
        boolean sneak = event.getEntity().isShiftKeyDown();
        if (!probe && line == null) return false;
        if (probe && !sneak && target == null) return false;
        if (probe && !sneak && target.crafter != null) {
            var upgrade = Technology.upgrade(ExtendedPowah.ID + ":" + spec.id());
            if (upgrade != null && event.getEntity().getOffhandItem().is(MachineEntity.item(upgrade.catalyst()))) return false;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof ServerPlayer player
                && !player.isSpectator()) {
            if (probe && target != null && sneak && player.getOffhandItem().is(Items.COMPARATOR)) {
                ControlMenu.open(player, target);
                return true;
            }
            int rating = (int) GearTuning.OUTPUT.equippedValue(spec, event.getItemStack());
            if (!probe) {
                var result = construct(level, player, pos, line, rating, sneak);
                player.sendSystemMessage(Component.translatable("message.extendedpowah.construction",
                        result.placed, result.remaining, result.blocked, result.unloaded), true);
            } else if (sneak) {
                var result = survey(level, pos, rating);
                player.sendSystemMessage(Component.translatable("message.extendedpowah.survey", rating,
                        result.count, compact(result.balance.energy()), compact(result.balance.particles())), true);
            } else {
                Assembly.balance(target, player);
            }
        }
        return true;
    }

    private static ItemStack iron(ServerPlayer player) {
        var plain = new ItemStack(Items.IRON_BLOCK);
        if (player.getAbilities().instabuild) return plain;
        for (int i = 0; i < 36; i++) {
            var stack = player.getInventory().getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, plain)) return stack;
        }
        var offhand = player.getOffhandItem();
        return ItemStack.isSameItemSameComponents(offhand, plain) ? offhand : ItemStack.EMPTY;
    }

    static Construction construct(ServerLevel level, ServerPlayer player, BlockPos center, Frontier line, int limit, boolean preview) {
        int placed = 0, remaining = 0, blocked = 0, unloaded = 0;
        int attempts = preview || !player.getAbilities().mayBuild || player.isSpectator() ? 0 : limit;
        var stack = ItemStack.EMPTY;
        for (var part : line.frame.parts()) {
            if (part.kind() != Megastructure.Kind.IRON) continue;
            var p = part.point();
            var pos = center.offset(p.x(), p.y(), p.z());
            if (!level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos)) {
                blocked++;
                continue;
            }
            if (!level.isLoaded(pos)) {
                unloaded++;
                continue;
            }
            var state = level.getBlockState(pos);
            if (state.is(Blocks.IRON_BLOCK)) continue;
            if (!state.isAir() || !player.mayInteract(level, pos)) {
                blocked++;
                continue;
            }
            if (attempts > 0 && stack.isEmpty()) {
                stack = iron(player);
                if (stack.isEmpty()) attempts = 0;
            }
            if (attempts == 0) {
                remaining++;
                continue;
            }
            attempts--;
            var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
            stack.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, hit));
            if (level.getBlockState(pos).is(Blocks.IRON_BLOCK)) placed++;
            else blocked++;
        }
        if (placed > 0) player.getInventory().setChanged();
        return new Construction(placed, remaining, blocked, unloaded);
    }

    static Survey survey(ServerLevel level, BlockPos center, int radius) {
        int count = 0;
        var balance = Flux.EMPTY;
        for (int x = (center.getX() - radius) >> 4; x <= (center.getX() + radius) >> 4; x++) {
            for (int z = (center.getZ() - radius) >> 4; z <= (center.getZ() + radius) >> 4; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (var entity : chunk.getBlockEntities().values()) {
                    if (entity instanceof MachineEntity machine && !machine.isRemoved()
                            && Math.abs(center.getX() - machine.getBlockPos().getX()) <= radius
                            && Math.abs(center.getY() - machine.getBlockPos().getY()) <= radius
                            && Math.abs(center.getZ() - machine.getBlockPos().getZ()) <= radius) {
                        count++;
                        balance = balance.plus(machine.grid.stored());
                    }
                }
            }
        }
        return new Survey(count, balance);
    }
}
