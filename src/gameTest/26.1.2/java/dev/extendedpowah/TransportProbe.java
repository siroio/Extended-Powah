package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

final class TransportProbe {
    static void reserve(net.minecraft.gametest.framework.GameTestHelper helper, MachineEntity vault) {
        var port = new VaultPort(vault);
        var resource = port.getResource(1);
        try (var tx = Transaction.openRoot()) {
            helper.assertTrue(port.getAmountAsLong(1)==54 && port.extract(1,resource,64,tx)==54
                    && port.getAmountAsLong(1)==0 && port.extract(1,resource,1,tx)==0,"Reserve inside transaction");
        }
        helper.assertTrue(port.getAmountAsLong(1)==54,"Aborted withdrawal restores the exportable amount");
    }
    static int items(ServerLevel level, BlockPos pos, ItemStack stack, boolean extract, boolean simulate) {
        return move(level.getCapability(Capabilities.Item.BLOCK, pos, Direction.WEST),
                ItemResource.of(stack), stack.getCount(), extract, simulate);
    }

    static java.util.function.IntSupplier cachedDrain(ServerLevel level, BlockPos pos) {
        var handler = level.getCapability(Capabilities.Fluid.BLOCK, pos, Direction.WEST);
        var resource = handler.getResource(0);
        return () -> move(handler, resource, 50, true, false);
    }

    static int fluid(ServerLevel level, BlockPos pos, Fluid fluid, int amount, boolean extract, boolean simulate) {
        return move(level.getCapability(Capabilities.Fluid.BLOCK, pos, Direction.WEST),
                FluidResource.of(fluid), amount, extract, simulate);
    }

    private static <T extends Resource> int move(ResourceHandler<T> handler, T resource, int amount, boolean extract, boolean simulate) {
        if (handler == null) return 0;
        try (var tx = Transaction.openRoot()) {
            int moved = extract ? handler.extract(resource, amount, tx) : handler.insert(resource, amount, tx);
            if (!simulate) tx.commit();
            return moved;
        }
    }
}
