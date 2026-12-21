package dev.extendedpowah;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

final class QuantumCoolant {
    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ExtendedPowah.ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, ExtendedPowah.ID);
    static final List<QuantumCoolant> ALL = new ArrayList<>();
    final String id;
    final Supplier<FluidType> type;
    final Supplier<FlowingFluid> source;
    final Supplier<FlowingFluid> flowing;
    final Supplier<BucketItem> bucket;
    private final Supplier<LiquidBlock> block;

    private QuantumCoolant(Technology.Spec spec, DeferredRegister.Blocks blocks, DeferredRegister.Items items) {
        id = "coolant_" + spec.stage().id();
        type = TYPES.register(id, () -> new FluidType(FluidType.Properties.create()
                .descriptionId("fluid.extendedpowah." + id).canConvertToSource(false)
                .lightLevel(Math.min(15, 10 + spec.tier())).temperature(273 + spec.stage().powahCoolant())
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
        source = FLUIDS.register(id, () -> new BaseFlowingFluid.Source(properties()));
        flowing = FLUIDS.register("flowing_" + id, () -> new BaseFlowingFluid.Flowing(properties()));
        block = blocks.registerBlock(id, p -> new LiquidBlock(source.get(), CoolantPort.liquid(p).replaceable()
                .noLootTable().liquid().strength(100).pushReaction(PushReaction.DESTROY).lightLevel(s -> Math.min(15, 10 + spec.tier()))));
        bucket = items.registerItem(spec.id(), p -> new BucketItem(source.get(), p.stacksTo(1).craftRemainder(Items.BUCKET)));
    }

    static void register(IEventBus bus, DeferredRegister.Blocks blocks, DeferredRegister.Items items) {
        for (var spec : Technology.ALL) {
            if (spec.kind().equals("bucket")) ALL.add(new QuantumCoolant(spec, blocks, items));
        }
        TYPES.register(bus);
        FLUIDS.register(bus);
    }

    private BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(type, source, flowing).block(block).bucket(bucket).explosionResistance(100);
    }

    static int tier(Fluid fluid) {
        for (int i = 0; i < ALL.size(); i++) if (fluid == ALL.get(i).source.get()) return i + 1;
        return 0;
    }

    static boolean exchange(GridMachine machine, ServerPlayer player) {
        var held = player.getMainHandItem();
        var tank = machine.tank;
        ItemStack result;
        if (held.is(Items.BUCKET)) {
            if (tank.amount() < 1000) return false;
            result = new ItemStack(ALL.get(tank.tier() - 1).bucket.get());
            machine.tank = tank.drain(1000);
        } else {
            var spec = ExtendedPowah.spec(held.getItem());
            if (spec == null || !spec.kind().equals("bucket")) return false;
            var filled = tank.fill(spec.tier(), 1000);
            if (filled.amount() - tank.amount() != 1000) return false;
            machine.tank = filled;
            result = new ItemStack(Items.BUCKET);
        }
        held.consume(1, player);
        if (!player.hasInfiniteMaterials()) player.getInventory().placeItemBackInInventory(result);
        return true;
    }

    static Fluid fluid(int tier) {
        return tier == 0 ? Fluids.EMPTY : ALL.get(tier - 1).source.get();
    }
}
