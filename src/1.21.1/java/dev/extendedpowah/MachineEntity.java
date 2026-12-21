package dev.extendedpowah;

import mekanism.api.Action;
import mekanism.api.inventory.qio.IQIOComponent;
import mekanism.api.inventory.qio.IQIOFrequency;
import mekanism.api.security.IBlockSecurityUtils;
import mekanism.api.security.SecurityMode;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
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

    static boolean hasItem(String key) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse(key));
    }

    static net.minecraft.world.item.Item item(String key) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.parse(key)).orElseThrow();
    }

    static MaterialStorage qio(ServerLevel level, BlockPos pos, String id) {
        if (!id.equals("mekanism:qio_dashboard") || !(level.getBlockEntity(pos) instanceof IQIOComponent component)
                || IBlockSecurityUtils.INSTANCE.getSecurityMode(level, pos) != SecurityMode.PUBLIC) return null;
        var frequency = component.getQIOFrequency();
        return frequency != null && frequency.isValid() && frequency.getSecurity() == SecurityMode.PUBLIC
                ? qioStorage(frequency) : null;
    }

    static MaterialStorage qioStorage(IQIOFrequency frequency) {
        return new MaterialStorage() {
            public long extract(ItemStack item, long count, boolean simulate) {
                return frequency.massExtract(item, count, simulate ? Action.SIMULATE : Action.EXECUTE);
            }

            public long insert(ItemStack item, long count, boolean simulate) {
                return frequency.massInsert(item, count, simulate ? Action.SIMULATE : Action.EXECUTE);
            }
        };
    }

    static ItemStack smelt(ServerLevel level, ItemStack stack) {
        var input = new SingleRecipeInput(stack.copyWithCount(1));
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level)
                .map(holder -> holder.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    static String dimension(ServerLevel level) {
        return level.dimension().location().toString();
    }

    static CompoundTag compound(CompoundTag tag, String name) {
        return tag.getCompound(name);
    }

    static String text(CompoundTag tag, String name) {
        return tag.getString(name);
    }

    static boolean day(ServerLevel level) {
        return level.isDay();
    }

    static net.minecraft.world.item.ItemStack assemble(owmii.powah.block.energizing.EnergizingRecipe recipe,
                                                       Energizing.Inputs input, ServerLevel level) {
        return recipe.assemble(input, level.registryAccess());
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
        return receiver == null || !receiver.canReceive() ? 0 : receiver.receiveEnergy(offer, false);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("grid", contents());
        if (inventory != null && !inventory.isEmpty()) {
            var ops = registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
            tag.put("slots", ItemContainerContents.CODEC.encodeStart(ops, inventory.snapshot()).getOrThrow());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        restore(tag.getCompound("grid"));
        if (inventory != null) {
            var ops = registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
            inventory.restore(tag.contains("slots")
                    ? ItemContainerContents.CODEC.parse(ops, tag.get("slots")).getOrThrow() : ItemContainerContents.EMPTY);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        var data = components.get(DataComponents.CUSTOM_DATA);
        if (data != null) restore(data.copyTag());
        if (inventory != null) inventory.restore(components.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
    }

    void restore(CompoundTag data) {
        loadState(data);
        fuel = Math.max(0, data.getInt("fuel"));
        grid = new PowerGrid(new Flux(amount(data, "energy"), amount(data, "particles")),
                amount(data, "multiplier"), data.getInt("coolant"));
    }

    static BigInteger amount(CompoundTag data, String name) {
        return PowerGrid.readAmount(data.getByteArray(name));
    }
}
