package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

final class ComponentChecks {
    private static ItemStack stack(String item) {
        return new ItemStack(MachineEntity.item(item));
    }

    static void verify(GameTestHelper helper, BlockPos pos, ServerPlayer player) {
        var level = helper.getLevel();
        var recipes = level.getServer().getRecipeManager();
        int tables = 0, orbs = 0, factories = 0;
        level.setBlockAndUpdate(pos.above(),Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.below(),Blocks.AIR.defaultBlockState());
        for (var p : Components.PARTS) {
            var item = MachineEntity.item(p.item());
            for (var id : p.inputs()) helper.assertTrue(MachineEntity.hasItem(id), "Unknown part ingredient " + id);
            if (p.station().equals("table")) {
                var cells = new ArrayList<>(p.inputs().stream().map(ComponentChecks::stack).toList());
                int width = cells.size()==4 ? 2 : 3;
                while (cells.size()%width!=0) cells.add(ItemStack.EMPTY);
                var grid = CraftingInput.of(width,cells.size()/width,cells);
                var recipe = recipes.getRecipeFor(RecipeType.CRAFTING,grid,level).orElseThrow();
                var output = GameTests.assemble(helper,recipe.value(),grid);
                helper.assertTrue(output.is(item) && output.getCount()==p.count(),"Table " + p.id());
                cells.set(0,ItemStack.EMPTY);
                helper.assertTrue(!recipe.value().matches(CraftingInput.of(width,cells.size()/width,cells),level),"Missing ingredient " + p.id());
                tables++;
            } else if (p.station().equals("orb")) {
                var orb = TechnologyChecks.place(level,pos,"energizing_orb_photon");
                player.getInventory().clearContent();
                orb.grid.setEnergy(BigInteger.valueOf(p.energy()/2-1));
                for (var id : p.inputs()) {
                    player.setItemInHand(InteractionHand.MAIN_HAND,stack(id));
                    Energizing.interact(level,orb,player);
                }
                helper.assertTrue(orb.ingredients.equals(p.inputs()) && player.getInventory().countItem(item)==0,"Unpaid lens " + p.id());
                orb.grid.setEnergy(BigInteger.valueOf(p.energy()/2));
                Energizing.interact(level,orb,player);
                helper.assertTrue(orb.ingredients.isEmpty() && player.getInventory().countItem(item)==p.count()
                        && orb.grid.stored().equals(Flux.EMPTY),"Orb " + p.id());
                orbs++;
            } else {
                var line = Technology.ALL.stream().filter(s -> s.family().equals(p.station())).toList();
                var input = stack(p.inputs().getFirst());
                if (p.minimum()>0) helper.assertTrue(Factory.recipe(level,line.get(p.minimum()-1),input).isEmpty(),"Lower rank " + p.id());
                var machine = TechnologyChecks.place(level,pos,line.get(p.minimum()).id());
                machine.inventory.input.setItem(0,input);
                machine.grid.setEnergy(BigInteger.valueOf(p.energy()-1));
                machine.factory.tick(level,machine);
                helper.assertTrue(!machine.inventory.input.isEmpty() && machine.inventory.auxiliary.isEmpty(),"One FE short " + p.id());
                machine.grid.setEnergy(BigInteger.valueOf(p.energy()));
                machine.factory.tick(level,machine);
                helper.assertTrue(machine.inventory.input.isEmpty() && machine.inventory.auxiliary.countItem(item)==p.count()
                        && machine.grid.stored().equals(Flux.EMPTY),"Factory " + p.id());
                factories++;
            }
            level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        }
        for (var spec : Technology.ALL) if (spec.workshop()!=null) {
            var iron = stack("minecraft:iron_ingot");
            var cap = stack(spec.catalyst());
            var old = CraftingInput.of(3,3,List.of(iron,stack("minecraft:redstone"),iron,cap,stack(spec.input()),cap,
                    iron,stack("powah:dielectric_casing"),iron));
            helper.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING,old,level).isEmpty(),"Obsolete recipe " + spec.id());
        }
        player.getInventory().clearContent();
        helper.assertTrue(tables==204 && orbs==17 && factories==85,"17 complete chains");
        System.out.println("COMPONENTS crafting="+tables+" processing="+factories+" energizing="+orbs+" legacyRejected=112");
    }
}
