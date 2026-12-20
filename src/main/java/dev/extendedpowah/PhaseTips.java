package dev.extendedpowah;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;

final class PhaseTips {
    static void register(BooleanSupplier shift) {
        dev.architectury.event.events.client.ClientTooltipEvent.ITEM.register((stack, lines, context, flag) -> {
            var spec = ExtendedPowah.spec(stack.getItem());
            boolean resonance = stack.is(ExtendedPowah.RESONATOR.get()) || stack.is(ExtendedPowah.ANTIPROTON.get());
            if (!resonance && (spec == null || !spec.manufactured() || spec.tier() < 3)) return;
            if (!shift.getAsBoolean()) {
                lines.add(Component.translatable("guide.extendedpowah.shift").withStyle(ChatFormatting.DARK_AQUA));
                return;
            }
            int slot = 1;
            if (resonance) lines.add(Component.translatable("guide.extendedpowah.standard_charge")
                    .withStyle(ChatFormatting.GOLD));
            var program = resonance ? PhaseControl.standardResonance(MachineEntity::hasItem)
                    : PhaseControl.program(spec, MachineEntity::hasItem);
            for (var layer : program) {
                var name = MachineEntity.item(layer.item()).getDefaultInstance().getHoverName();
                lines.add(Component.translatable("guide.extendedpowah.target", slot++, name,
                        layer.target().toString()).withStyle(ChatFormatting.AQUA));
            }
        });
    }
}
