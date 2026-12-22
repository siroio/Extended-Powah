package dev.extendedpowah;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.math.BigInteger;

final class SettlementChecks {
    static void verify(GameTestHelper helper, ServerLevel level, MachineEntity device, ResourceVault vault, BulkCharge cost, String missing) {
        var power = device.grid.stored();
        cost.materials().forEach((id,n) -> vault.store(id,n,false));
        for (var id : cost.materials().keySet()) {
            vault.take(id,BigInteger.ONE);
            helper.assertTrue(LineOperations.run(level,device,true).status().equals(missing), "One short: " + id);
            vault.store(id,BigInteger.ONE,false);
            intact(helper,vault,cost);
        }
        var output = device.inventory.auxiliary;
        for (int slot=0; slot<output.getContainerSize(); slot++) output.setItem(slot,new ItemStack(Items.STONE,64));
        helper.assertTrue(LineOperations.run(level,device,true).status().equals("full"),"Full output must block settlement");
        output.clearContent();
        intact(helper,vault,cost);
        device.grid.spend(power);
        helper.assertTrue(LineOperations.run(level,device,true).status().equals("power"),"No power");
        device.grid.credit(power);
        helper.assertTrue(LineOperations.run(level,device,false).status().equals("ready")
                && device.grid.stored().equals(power) && !device.inventory.input.isEmpty(),"Preview preserves all inputs");
        intact(helper,vault,cost);
    }

    static void intact(GameTestHelper helper, ResourceVault vault, BulkCharge cost) {
        cost.materials().forEach((id,n) -> helper.assertTrue(vault.count(id).equals(n),"Unexpected debit: "+id));
    }

    static void empty(GameTestHelper helper, ResourceVault vault, BulkCharge cost) {
        cost.materials().forEach((id,n) -> helper.assertTrue(vault.count(id).signum()==0,"Incomplete debit: "+id));
    }
}
