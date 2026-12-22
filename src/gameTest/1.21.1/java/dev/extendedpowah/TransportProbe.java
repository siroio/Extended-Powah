package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.items.ItemHandlerHelper;

final class TransportProbe {
    static void reserve(net.minecraft.gametest.framework.GameTestHelper helper, MachineEntity vault) {
        var port = new VaultPort(vault);
        helper.assertTrue(port.getStackInSlot(1).getCount() == 54 && port.extractItem(1,64,true).getCount() == 54,"Reserve visibility");
    }
    static int items(ServerLevel level, BlockPos pos, ItemStack stack, boolean extract, boolean simulate) {
        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.WEST);
        if (handler == null) return 0;
        if (!extract) return stack.getCount() - ItemHandlerHelper.insertItemStacked(handler, stack, simulate).getCount();
        for (int i = 0; i < handler.getSlots(); i++) {
            if (!ItemStack.isSameItemSameComponents(stack, handler.getStackInSlot(i))) continue;
            var result = handler.extractItem(i, stack.getCount(), simulate);
            if (!result.isEmpty()) return ItemStack.isSameItemSameComponents(result, stack) ? result.getCount() : -1;
        }
        return 0;
    }

    static java.util.function.IntSupplier cachedDrain(ServerLevel level, BlockPos pos) {
        var handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.WEST);
        return () -> handler.drain(50, FluidAction.EXECUTE).getAmount();
    }

    static int fluid(ServerLevel level, BlockPos pos, Fluid fluid, int amount, boolean extract, boolean simulate) {
        var handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.WEST);
        if (handler == null) return 0;
        var action = simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE;
        var stack = new FluidStack(fluid, amount);
        return extract ? handler.drain(stack, action).getAmount() : handler.fill(stack, action);
    }
}
