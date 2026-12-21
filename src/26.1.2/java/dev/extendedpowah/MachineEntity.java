package dev.extendedpowah;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import owmii.powah.block.energizing.EnergizingOrbBlockEntity;

import java.math.BigInteger;

final class MachineEntity extends GridMachine {
    MachineEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    static BlockEntityType<MachineEntity> createType() {
        return new BlockEntityType<>(MachineEntity::new, ExtendedPowah.machineBlocks());
    }

    static boolean hasItem(String key) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.Identifier.parse(key));
    }

    static net.minecraft.world.item.Item item(String key) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.Identifier.parse(key)).orElseThrow();
    }

    static MaterialStorage qio(ServerLevel level, BlockPos pos, String id) {
        return null;
    }

    static ItemStack smelt(ServerLevel level, ItemStack stack) {
        var input = new SingleRecipeInput(stack.copyWithCount(1));
        return level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level)
                .map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    static String dimension(ServerLevel level) {
        return level.dimension().identifier().toString();
    }

    static CompoundTag compound(CompoundTag tag, String name) {
        return tag.getCompoundOrEmpty(name);
    }

    static String text(CompoundTag tag, String name) {
        return tag.getStringOr(name, "");
    }

    static boolean day(ServerLevel level) {
        return level.isBrightOutside();
    }

    static net.minecraft.world.item.ItemStack assemble(owmii.powah.block.energizing.EnergizingRecipe recipe,
                                                       Energizing.Inputs input, ServerLevel level) {
        return recipe.assemble(input);
    }

    static boolean charged(net.minecraft.world.item.ItemStack stack) {
        var storage = stack.getCapability(Capabilities.Energy.ITEM, net.neoforged.neoforge.transfer.access.ItemAccess.forStack(stack));
        return storage != null && storage.getAmountAsLong() > 0;
    }

    static int send(ServerLevel level, BlockPos target, Direction side, int offer) {
        if (level.getBlockEntity(target) instanceof EnergizingOrbBlockEntity orb) {
            return orb.currRecipe() == null ? 0 : (int) orb.fillEnergy(offer);
        }
        var receiver = level.getCapability(Capabilities.Energy.BLOCK, target, side);
        if (receiver == null) return 0;
        try (var tx = Transaction.openRoot()) {
            int accepted = receiver.insert(offer, tx);
            tx.commit();
            return accepted;
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("grid", CompoundTag.CODEC, contents());
        if (inventory != null && !inventory.isEmpty()) output.store("slots", ItemContainerContents.CODEC, inventory.snapshot());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.read("grid", CompoundTag.CODEC).ifPresent(this::restore);
        if (inventory != null) inventory.restore(input.read("slots", ItemContainerContents.CODEC).orElse(ItemContainerContents.EMPTY));
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        var data = components.get(DataComponents.CUSTOM_DATA);
        if (data != null) restore(data.copyTag());
        if (inventory != null) inventory.restore(components.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
    }

    void restore(CompoundTag data) {
        loadState(data);
        fuel = Math.max(0, data.getIntOr("fuel", 0));
        grid = new PowerGrid(new Flux(amount(data, "energy"), amount(data, "particles")),
                amount(data, "multiplier"), data.getIntOr("coolant", 0));
    }

    static BigInteger amount(CompoundTag data, String name) {
        return data.getByteArray(name).map(PowerGrid::readAmount).orElse(BigInteger.ZERO);
    }
}
