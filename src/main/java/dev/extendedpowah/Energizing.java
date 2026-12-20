package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import owmii.powah.block.Blcks;
import owmii.powah.block.energizing.EnergizingRecipe;

import java.util.List;

import static java.math.BigInteger.*;

final class Energizing {
    record Inputs(List<String> keys) implements RecipeInput {
        @Override public int size() { return keys.size() + 1; }
        @Override public ItemStack getItem(int slot) {
            return slot == 0 ? ItemStack.EMPTY : new ItemStack(MachineEntity.item(keys.get(slot - 1)));
        }
    }

    @SuppressWarnings("unchecked")
    private static EnergizingRecipe find(ServerLevel level, Inputs inputs) {
        var type = (RecipeType<EnergizingRecipe>) BuiltInRegistries.RECIPE_TYPE.getOptional(EnergizingRecipe.ID).orElseThrow();
        return level.getServer().getRecipeManager().getRecipeFor(type, inputs, level).map(holder -> holder.value()).orElse(null);
    }

    static void interact(ServerLevel level, MachineEntity machine, ServerPlayer player) {
        var item = player.getMainHandItem();
        var items = machine.ingredients;
        if (player.isShiftKeyDown()) {
            for (var key : items) player.getInventory().placeItemBackInInventory(new ItemStack(MachineEntity.item(key)));
            items.clear();
            machine.setChanged();
        } else if (!item.isEmpty() && items.size() < 6) {
            if (!ItemStack.isSameItemSameComponents(item, new ItemStack(item.getItem()))) {
                player.sendSystemMessage(Component.translatable("message.extendedpowah.drain"));
                return;
            }
            items.add(BuiltInRegistries.ITEM.getKey(item.getItem()).toString());
            item.consume(1, player);
            machine.setChanged();
        }
        var inputs = new Inputs(items);
        var recipe = items.isEmpty() ? null : find(level, inputs);
        if (recipe != null) {
            var energy = valueOf(recipe.getScaledEnergy()).divide(TWO.pow(machine.spec().tier())).max(ONE);
            var cost = new Flux(energy, ZERO);
            if (machine.grid.spend(cost)) {
                var result = MachineEntity.assemble(recipe, inputs, level);
                items.clear();
                player.getInventory().placeItemBackInInventory(result);
                machine.signal(level, QuantumShow.CONDENSE);
                machine.setChanged();
                return;
            }
            MachineControls.cost(player, cost);
        }
        player.sendSystemMessage(Component.translatable("message.extendedpowah.orb", items.size(), String.join(", ", items)));
        Assembly.balance(machine, player);
    }

    static void transmit(ServerLevel level, GridMachine rod) {
        if (rod.grid.stored().energy().signum() == 0) return;
        var center = rod.getBlockPos();
        int radius = 2 + rod.spec().tier();
        for (var target : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            if (!level.isLoaded(target)) continue;
            var state = level.getBlockState(target);
            if (state.is(Blcks.ENERGIZING_ORB.get())) {
                int sent = rod.grid.export(offer -> MachineEntity.send(level, target, Direction.DOWN, offer));
                if (sent > 0) rod.setChanged();
            } else if (state.getBlock() instanceof MachineBlock block && block.spec != null
                    && block.spec.family().equals("energizing_orb") && level.getBlockEntity(target) instanceof MachineEntity orb) {
                var amount = rod.spec().stage().limit(rod.grid.stored().energy());
                rod.grid.transfer(orb.grid, new Flux(amount, ZERO));
                rod.setChanged();
                orb.setChanged();
            }
            if (rod.grid.stored().energy().signum() == 0) return;
        }
    }
}
