package dev.extendedpowah;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(ExtendedPowah.ID)
public final class ExtendedPowah {
    public static final String ID = "extendedpowah";

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);

    static final DeferredBlock<Block> STORM_ORE = BLOCKS.registerBlock("storm_ore",
            p -> new Block(p.strength(5, 6).requiresCorrectToolForDrops().lightLevel(state -> 9)));

    public ExtendedPowah(IEventBus bus) {
        ITEMS.registerItem("rift_key", RiftKey::new);
        ITEMS.registerSimpleBlockItem(STORM_ORE);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(ExtendedPowah::creativeTab);
        NeoForge.EVENT_BUS.addListener(RiftTravel::registerCommands);
        NeoForge.EVENT_BUS.addListener(RiftStorm::playerTick);
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.INGREDIENTS)) {
            ITEMS.getEntries().forEach(item -> event.accept(item.get()));
        }
    }
}
