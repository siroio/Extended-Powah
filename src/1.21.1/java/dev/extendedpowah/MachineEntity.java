package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import owmii.powah.block.energizing.EnergizingOrbTile;

import java.math.BigInteger;

final class MachineEntity extends GridMachine {
    MachineEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    static BlockEntityType<MachineEntity> createType() {
        return BlockEntityType.Builder.of(MachineEntity::new, ExtendedPowah.machineBlocks()).build(null);
    }

    static net.minecraft.world.item.Item item(String key) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.parse(key)).orElseThrow();
    }

    static boolean charged(net.minecraft.world.item.ItemStack stack) {
        var storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        return storage != null && storage.getEnergyStored() > 0;
    }

    static int send(ServerLevel level, BlockPos target, Direction side, int offer) {
        if (level.getBlockEntity(target) instanceof EnergizingOrbTile orb) {
            return orb.currRecipe() == null ? 0 : (int) orb.fillEnergy(offer);
        }
        var receiver = level.getCapability(Capabilities.EnergyStorage.BLOCK, target, side);
        return receiver == null ? 0 : receiver.receiveEnergy(offer, false);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("grid", contents());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        restore(tag.getCompound("grid"));
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        var data = components.get(DataComponents.CUSTOM_DATA);
        if (data != null) restore(data.copyTag());
    }

    private void restore(CompoundTag data) {
        grid = new PowerGrid(new Flux(amount(data, "energy"), amount(data, "particles")),
                amount(data, "multiplier"), data.getInt("coolant"));
    }

    static BigInteger amount(CompoundTag data, String name) {
        return PowerGrid.readAmount(data.getByteArray(name));
    }
}
