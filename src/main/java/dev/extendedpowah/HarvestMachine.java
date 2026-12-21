package dev.extendedpowah;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.math.BigInteger;
import java.util.List;

import static dev.extendedpowah.Beamline.Station;

final class HarvestMachine {
    final boolean amplifier;
    int installed;
    int level;
    int band;
    boolean powder;
    String focus = "";
    long used;
    int cursor;
    String lastInput = "";
    List<String> lastOutput = List.of();

    HarvestMachine(boolean amplifier) {
        this.amplifier = amplifier;
    }

    static HarvestMachine create(Station station) {
        if (station == Station.EXTRACTOR) return new HarvestMachine(false);
        if (station == Station.AMPLIFIER) return new HarvestMachine(true);
        return null;
    }

    static ResourceVault vault(ServerLevel level, GridMachine machine) {
        for (var side : Direction.Plane.HORIZONTAL) {
            var storage = ResourceVault.find(level, machine.getBlockPos().relative(side));
            if (storage != null) return storage;
        }
        return null;
    }

    void load(CompoundTag tag) {
        installed = Math.clamp(QuantumKey.readLong(tag, "harvestRank"), 0, Extraction.MAX);
        level = Math.clamp(QuantumKey.readLong(tag, "harvestLevel"), 0, installed);
        band = amplifier || level < Extraction.BAND_LEVEL ? 0
                : Math.clamp(QuantumKey.readLong(tag, "harvestBand"), 0, Extraction.BANDS.size()-1);
        powder = amplifier && QuantumKey.readLong(tag, "harvestPowder") != 0;
        String id = MachineEntity.text(tag, "harvestFocus");
        focus = Extraction.supports(id, level, amplifier) ? id : "";
        used = QuantumKey.readLong(tag, "harvestDrawn");
        cursor = Math.clamp(QuantumKey.readLong(tag, "harvestCursor"), 0, Extraction.ROUTES.size()-1);
    }

    void save(CompoundTag tag) {
        tag.putLong("harvestRank", installed);
        tag.putLong("harvestLevel", level);
        tag.putLong("harvestBand", band);
        tag.putLong("harvestPowder", powder ? 1 : 0);
        tag.putString("harvestFocus", focus);
        tag.putLong("harvestDrawn", used);
        tag.putLong("harvestCursor", cursor);
    }

    void setLevel(int target) {
        level = Math.clamp(target, 0, installed);
        if (level < Extraction.BAND_LEVEL) band = 0;
        if (!Extraction.supports(focus, level, amplifier)) focus = "";
        lastInput = "";
        lastOutput = List.of();
    }

    boolean prioritize(String id) {
        if (!id.isEmpty() && !Extraction.supports(id, level, amplifier)) return false;
        focus = id;
        if (!id.isEmpty()) band = 0;
        return true;
    }

    boolean configure() {
        if (amplifier) powder = !powder;
        else {
            if (level < Extraction.BAND_LEVEL) return false;
            band = (band + 1) % Extraction.BANDS.size();
            focus = "";
        }
        return true;
    }

    static BigInteger upgradeAmount(int next) {
        return BigInteger.TEN.pow(Extraction.RANKS.get(next).order());
    }

    ItemStack payment(ServerPlayer player) {
        if (installed >= Extraction.MAX) return ItemStack.EMPTY;
        var crystal = MachineEntity.item(Extraction.crystal(installed+1));
        for (int i = 0; i < 36; i++) {
            var stack = player.getInventory().getItem(i);
            if (stack.is(crystal)) return stack;
        }
        return ItemStack.EMPTY;
    }

    boolean upgrade(ServerPlayer player, ResourceVault vault, int expected) {
        if (expected != installed || installed >= Extraction.MAX || vault == null) return false;
        if (!player.isCreative()) {
            var crystal = payment(player);
            var feed = Extraction.RANKS.get(installed+1).feed();
            var amount = upgradeAmount(installed+1);
            if (crystal.isEmpty() || vault.count(feed).compareTo(amount) < 0) return false;
            vault.take(feed, amount);
            crystal.shrink(1);
            player.getInventory().setChanged();
        }
        setLevel(++installed);
        return true;
    }

    String run(ServerLevel world, MachineEntity device, boolean execute) {
        var cost = Extraction.power(level);
        if (!device.grid.stored().covers(cost)) return "power";
        var storage = vault(world, device);
        if (storage == null) return "missing_vault";
        var amount = Extraction.amount(level, amplifier, world.dimension().equals(QuantumTravel.COSMOS));
        if (amplifier) {
            var conversion = storage.selectOre(cursor, focus, powder, amount);
            if (conversion == null) return storage.hasOre(focus) ? "full" : "no_ore";
            if (!execute) return "ready";
            storage.take(conversion.input(), BigInteger.ONE);
            storage.store(conversion.output(), amount, false);
            cursor = (conversion.index() + 1) % Extraction.ROUTES.size();
            lastInput = conversion.input();
            lastOutput = List.of(conversion.output());
        } else {
            long possible = storage.available(level, band, amount);
            if (possible == 0) return "full";
            if (!execute) return "ready";
            var draw = Extraction.draw(possible, used, Extraction.RANKS.get(level).lanes(), focus, world.getRandom()::nextInt);
            for (var id : draw.products()) storage.store(id, amount, false);
            used = draw.used();
            lastOutput = draw.products();
        }
        device.grid.spend(cost);
        device.setChanged();
        if (world.getGameTime() >= device.nextLineFlash) {
            device.nextLineFlash = world.getGameTime() + 20;
            device.signal(world, amplifier ? QuantumShow.CONDENSE : QuantumShow.HARVEST);
        }
        return "success";
    }
}
