package dev.extendedpowah;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;

@Mod(ExtendedPowah.ID)
public final class ExtendedPowah {
    public static final String ID = "extendedpowah";

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
    static final Supplier<MenuType<ConsoleMenu>> CONSOLE = MENUS.register("console",
            () -> IMenuTypeExtension.create(ConsoleMenu::new));
    static final Supplier<MenuType<HarvestMenu>> HARVEST_MENU = MENUS.register("harvest",
            () -> IMenuTypeExtension.create(HarvestMenu::new));
    static final Supplier<MenuType<VaultMenu>> VAULT_MENU = MENUS.register("resource_vault",
            () -> IMenuTypeExtension.create(VaultMenu::new));
    static final Supplier<MenuType<ControlMenu>> REGULATOR = MENUS.register("regulator",
            () -> IMenuTypeExtension.create(ControlMenu::new));
    static final Supplier<MenuType<ResearchMenu>> RESEARCH = MENUS.register("research",
            () -> IMenuTypeExtension.create(ResearchMenu::new));
    static final Supplier<MenuType<GearMenu>> TUNING = MENUS.register("gear_tuning",
            () -> IMenuTypeExtension.create(GearMenu::new));
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ID);
    static final Supplier<SoundEvent> ACCELERATION = SOUNDS.register("acceleration", SoundEvent::createVariableRangeEvent);
    static final Supplier<SoundEvent> IMPACT = SOUNDS.register("impact", SoundEvent::createVariableRangeEvent);
    static final Supplier<SoundEvent> TRANSIT = SOUNDS.register("transit", SoundEvent::createVariableRangeEvent);
    static final Supplier<SoundEvent> PULSE = SOUNDS.register("pulse", SoundEvent::createVariableRangeEvent);

    static final DeferredBlock<Block> QUANTUM_ORE = BLOCKS.registerBlock("quantum_ore",
            p -> new Block(p.strength(5, 6).requiresCorrectToolForDrops().lightLevel(state -> 9)));

    static final DeferredBlock<MachineBlock> COLLECTOR = BLOCKS.registerBlock("photon_collector", MachineBlock::new);
    static final DeferredBlock<MachineBlock> MATRIX = BLOCKS.registerBlock("assembly_matrix", MachineBlock::new);
    static final DeferredBlock<MachineBlock> PRESS = BLOCKS.registerBlock("particle_accelerator", MachineBlock::new);
    static final DeferredBlock<Block> PIPE = BLOCKS.registerBlock("quantum_pipe",
            p -> new Block(p.strength(3, 8).requiresCorrectToolForDrops().lightLevel(state -> 5)));
    static final DeferredBlock<Block> QUARK_CORE = BLOCKS.registerBlock("quark_core",
            p -> new Block(p.strength(8, 1200).requiresCorrectToolForDrops().lightLevel(state -> 12)));
    static final DeferredBlock<Block> TACHYON_CORE = BLOCKS.registerBlock("tachyon_core",
            p -> new Block(p.strength(10, 1200).requiresCorrectToolForDrops().lightLevel(state -> 15)));
    static final DeferredBlock<Block> HIGGS_CORE = BLOCKS.registerBlock("higgs_core",
            p -> new Block(p.strength(12, 1200).requiresCorrectToolForDrops().lightLevel(state -> 15)));
    static final DeferredBlock<Block> COIL = BLOCKS.registerBlock("magnetic_coil",
            p -> new Block(p.strength(6, 100).requiresCorrectToolForDrops().lightLevel(state -> 8)));
    static final DeferredItem<Item> PHOTON = ITEMS.registerSimpleItem("photon_capsule");
    static final DeferredItem<Item> TACHYON = ITEMS.registerSimpleItem("tachyon_particle");
    static final DeferredItem<Item> ALLOY = ITEMS.registerSimpleItem("quantum_alloy");
    static final DeferredItem<Item> CRYOGEL = ITEMS.registerSimpleItem("cryogel");
    static final DeferredItem<Item> POSITRON = ITEMS.registerSimpleItem("positron_trap");
    static final DeferredItem<Item> ANTIPROTON = ITEMS.registerSimpleItem("antiproton_trap");
    static final DeferredItem<Item> RESONATOR = ITEMS.registerSimpleItem("vacuum_resonator");
    static final DeferredBlock<Block> BUS = BLOCKS.registerBlock("matter_bus",
            p -> new Block(p.noOcclusion().strength(5, 12).requiresCorrectToolForDrops().lightLevel(s -> 7)));
    static final DeferredBlock<Block> FIELD_PROBE = BLOCKS.registerBlock("field_probe", FieldProbe::new);
    static final DeferredBlock<Block> FIELD_CONDUIT = BLOCKS.registerBlock("field_conduit",
            p -> new Block(p.noOcclusion().strength(5, 12).requiresCorrectToolForDrops().lightLevel(s -> 10)));
    static final EnumMap<LineUpgrade, DeferredBlock<Block>> UPGRADES = new EnumMap<>(LineUpgrade.class);
    static final DeferredBlock<Block> DETECTOR = BLOCKS.registerBlock("flavor_detector",
            p -> new Block(p.noOcclusion().strength(6, 1200).requiresCorrectToolForDrops().lightLevel(s -> 12)));
    static final DeferredBlock<Block> PRISM = BLOCKS.registerBlock("beam_prism",
            p -> new Block(p.noOcclusion().strength(6, 1200).requiresCorrectToolForDrops().lightLevel(s -> 12)));

    private static final DeferredRegister<BlockEntityType<?>> MACHINES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    static final Supplier<BlockEntityType<MachineEntity>> MACHINE = MACHINES.register("machine", MachineEntity::createType);

    public ExtendedPowah(IEventBus bus) {
        QuantumCoolant.register(bus, BLOCKS, ITEMS);
        GearTuning.register(bus);
        GearItems.register(bus);
        ITEMS.registerItem("quantum_key", QuantumKey::new);
        for (var part : Components.PARTS) ITEMS.registerSimpleItem(part.id());
        for (var product : Industry.PRODUCTS) ITEMS.registerSimpleItem(product.id());
        ITEMS.registerSimpleBlockItem(PRISM);
        ITEMS.registerSimpleBlockItem(BUS);
        ITEMS.registerSimpleBlockItem(FIELD_CONDUIT);
        ITEMS.registerSimpleBlockItem(FIELD_PROBE);
        ITEMS.registerItem("horizon_key", QuantumKey::new);
        ITEMS.registerItem("cosmic_anchor", QuantumKey::new);
        ITEMS.registerSimpleBlockItem(DETECTOR);
        for (var upgrade : LineUpgrade.values()) {
            var block = BLOCKS.registerBlock(upgrade.id,
                    p -> new Block(p.noOcclusion().strength(6, 1200).requiresCorrectToolForDrops().lightLevel(s -> 12)));
            UPGRADES.put(upgrade, block);
            ITEMS.registerSimpleBlockItem(block);
        }
        for (var id : Beamline.ITEMS) ITEMS.registerSimpleItem(id);
        for (var station : Beamline.Station.values())
            ITEMS.registerSimpleBlockItem(BLOCKS.registerBlock(station.id, p -> new LineBlock(p, station)));
        for (var block : List.of(QUANTUM_ORE, COLLECTOR, PRESS, MATRIX, PIPE, COIL, QUARK_CORE, TACHYON_CORE, HIGGS_CORE)) {
            ITEMS.registerSimpleBlockItem(block);
        }
        for (var spec : Technology.ALL) {
            if (spec.kind().equals("bucket")) continue;
            switch (spec.kind()) {
                case "item" -> ITEMS.registerSimpleItem(spec.id());
                case "gear" -> ITEMS.registerItem(spec.id(), props -> GearItems.create(spec, props));
                case "portable" -> ITEMS.registerItem(spec.id(), props -> new Item(props.stacksTo(1)));
                case "solid" -> ITEMS.registerSimpleBlockItem(BLOCKS.registerBlock(spec.id(),
                        props -> {
                            props.strength(8, 1200).requiresCorrectToolForDrops();
                            if (spec.family().equals("plasma_source")) return new Block(props.noOcclusion().lightLevel(state -> 15));
                            return new Block(props.lightLevel(state -> 12));
                        }));
                default -> ITEMS.registerSimpleBlockItem(BLOCKS.registerBlock(spec.id(), props -> MachineBlock.equipment(props, spec)));
            }
        }
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.extendedpowah"))
                .icon(TACHYON::toStack)
                .withSearchBar()
                .displayItems((parameters, output) -> {
                    var manual = FieldManual.stack();
                    if (!manual.isEmpty()) output.accept(manual);
                    ITEMS.getEntries().forEach(item -> output.accept(item.get()));
                })
                .build());
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        MENUS.register(bus);
        MACHINES.register(bus);
        RECIPES.register("factory_upgrade", () -> FactoryUpgrade.SERIALIZER);
        RECIPES.register(bus);
        SOUNDS.register(bus);
        NeoForge.EVENT_BUS.addListener(MachineControls::use);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, GearMenu::use);
        bus.addListener(ExtendedPowah::creativeTab);
        bus.addListener(Transfer::register);
        NeoForge.EVENT_BUS.addListener(QuantumTravel::registerCommands);
        NeoForge.EVENT_BUS.addListener(FieldManual::login);
        NeoForge.EVENT_BUS.addListener(PhotonPulse::playerTick);
        NeoForge.EVENT_BUS.addListener(FieldGear::tick);
        NeoForge.EVENT_BUS.addListener(ExtendedPowah::itemHint);
    }

    static Block[] machineBlocks() {
        return BLOCKS.getEntries().stream().map(Supplier::get).filter(MachineBlock.class::isInstance).toArray(Block[]::new);
    }

    static Technology.Spec spec(Block block) {
        if (block instanceof MachineBlock machine) return machine.spec;
        var key = BuiltInRegistries.BLOCK.getKey(block);
        return ID.equals(key.getNamespace()) ? Technology.byId(key.getPath()) : null;
    }

    static Technology.Spec spec(Item item) {
        var key = BuiltInRegistries.ITEM.getKey(item);
        return ID.equals(key.getNamespace()) ? Technology.byId(key.getPath()) : null;
    }

    private static void itemHint(ItemTooltipEvent event) {
        var item = event.getItemStack().getItem();
        if (ID.equals(BuiltInRegistries.ITEM.getKey(item).getNamespace())) {
            var spec = spec(item);
            var data = event.getItemStack().get(DataComponents.CUSTOM_DATA);
            if (Resonator.supports(spec) && data != null && Resonator.installed(data.copyTag()))
                event.getToolTip().add(Component.translatable("message.extendedpowah.already_resonant")
                        .withStyle(ChatFormatting.GOLD));
            if (spec != null && spec.kind().equals("portable"))
                event.getToolTip().add(Component.translatable("message.extendedpowah.charge", PowerGrid.compact(Battery.read(event.getItemStack()))));
            if (spec != null && spec.kind().equals("pipe")) {
                String key = spec.tier() >= Technology.GRAVITON ? "unlimited" : "transfer";
                var limits = new java.util.ArrayList<String>();
                for (var medium : Technology.Medium.values()) if (spec.carries(medium)) {
                    limits.add(switch (medium) {
                        case POWER -> PowerGrid.compact(spec.stage().limit(java.math.BigInteger.TEN.pow(100))) + " FE";
                        case QUARKS -> PowerGrid.compact(spec.stage().limit(java.math.BigInteger.TEN.pow(100))) + " Q";
                        case ITEM -> "×" + spec.batch(medium);
                        case FLUID -> spec.batch(medium) + " mB";
                    });
                }
                event.getToolTip().add(Component.translatable("message.extendedpowah." + key, String.join(" / ", limits)));
            }
            if (spec != null && spec.gear()) {
                var stack = event.getItemStack();
                event.getToolTip().add(GearMenu.label("hint", GearTuning.OUTPUT.level(stack), GearTuning.CONTROL.level(stack))
                        .withStyle(ChatFormatting.GOLD));
            }
            var part = Components.ITEMS.get(BuiltInRegistries.ITEM.getKey(item).toString());
            if (part != null) {
                int width = part.station().equals("table") ? (part.inputs().size()==4 ? 2 : 3) : 2;
                for (int i=0; i<part.inputs().size(); i+=width) {
                    var row = Component.literal("");
                    for (int j=i; j<Math.min(i+width,part.inputs().size()); j++) {
                        if (j>i) row.append(" · ");
                        row.append(new net.minecraft.world.item.ItemStack(MachineEntity.item(part.inputs().get(j))).getHoverName());
                    }
                    event.getToolTip().add(row.withStyle(ChatFormatting.GRAY));
                }
                if (part.energy()>0) event.getToolTip().add(Component.literal(part.energy()+" FE").withStyle(ChatFormatting.GOLD));
            }
            if (spec != null && spec.component()!=null)
                event.getToolTip().add(ConsoleMenu.label("component",new net.minecraft.world.item.ItemStack(
                        MachineEntity.item(spec.component())).getHoverName(),spec.workshop()!=null ? 1 : spec.catalystCount())
                        .copy().withStyle(ChatFormatting.YELLOW));
            event.getToolTip().add(Component.translatable(item.getDescriptionId() + ".hint").withStyle(ChatFormatting.AQUA));
        }
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.INGREDIENTS)) {
            ITEMS.getEntries().forEach(item -> event.accept(item.get()));
        }
    }
}
