package dev.extendedpowah;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import static dev.extendedpowah.PowerGrid.compact;

final class AssemblyDisplay {
    private static void show(ServerPlayer player, String key, Object... values) {
        player.sendSystemMessage(Component.translatable("message.extendedpowah." + key, values));
    }

    static void settings(ServerPlayer player, AssemblyCrafter crafter, int grade) {
        show(player, "assembly");
        show(player, "speed", grade, crafter.tuning, Fabrication.MAX_TUNING, Fabrication.speed(grade, crafter.tuning));
        if (crafter.tuning < Fabrication.MAX_TUNING) {
            var cost = Fabrication.tuningCost(crafter.tuning);
            show(player, "tuning", compact(cost.energy()), compact(cost.particles()));
        }
    }

    private static void materials(ServerPlayer player, Fabrication job) {
        for (var part : job.parts()) {
            var name = new ItemStack(MachineEntity.item(part.item())).getHoverName();
            show(player, "material", name, job.stored(part.item()).toString(), part.amount().toString(), part.seed());
        }
    }

    static void preview(ServerPlayer player, Fabrication job, int grade, int tuning) {
        show(player, "barrel");
        materials(player, job);
        estimate(player, job, grade, tuning);
    }

    static void progress(ServerPlayer player, Fabrication job, PowerGrid grid, int grade, int tuning) {
        var name = Assembly.product(job.spec()).getHoverName();
        if (job.ready()) {
            show(player, "finished", name);
            return;
        }
        String phase = job.missing().signum() > 0 ? "replication" : "fabrication";
        show(player, !job.powered(grid) || grade < job.minimumCoil() ? "paused" : phase, name, job.percent());
        if (player.isShiftKeyDown()) materials(player, job);
        estimate(player, job, grade, tuning);
    }

    private static void estimate(ServerPlayer player, Fabrication job, int grade, int tuning) {
        if (grade < job.minimumCoil()) {
            show(player, "coil", job.minimumCoil(), grade);
        } else {
            show(player, "duration", Fabrication.speed(grade, tuning), job.ticksLeft(grade, tuning));
        }
        var cost = job.replicationCost();
        if (!cost.equals(Flux.EMPTY)) {
            boolean exact = player.isShiftKeyDown();
            show(player, "synthesis", exact ? cost.energy().toString() : compact(cost.energy()),
                    exact ? cost.particles().toString() : compact(cost.particles()));
        }
    }
}
