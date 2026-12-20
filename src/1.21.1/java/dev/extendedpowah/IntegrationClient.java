package dev.extendedpowah;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = ExtendedPowah.ID, value = Dist.CLIENT)
public final class IntegrationClient {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        if (ModList.get().isLoaded("architectury")) event.enqueueWork(Tooltips::register);
    }

    private static final class Tooltips {
        static void register() {
            dev.architectury.event.events.client.ClientTooltipEvent.ITEM.register((stack, lines, context, flag) -> {
                var spec = ExtendedPowah.spec(stack.getItem());
                if (spec == null || !spec.manufactured() || spec.tier() < 3) return;
                if (!Screen.hasShiftDown()) {
                    lines.add(Component.translatable("guide.extendedpowah.shift").withStyle(ChatFormatting.DARK_AQUA));
                    return;
                }
                int slot = 1;
                for (var layer : PhaseControl.program(spec, MachineEntity::hasItem)) {
                    var name = MachineEntity.item(layer.item()).getDefaultInstance().getHoverName();
                    lines.add(Component.translatable("guide.extendedpowah.target", slot++, name,
                            layer.target().toString()).withStyle(ChatFormatting.AQUA));
                }
            });
        }
    }
}
