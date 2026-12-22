package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.math.BigInteger;
import java.util.ArrayDeque;
import java.util.HashSet;

import static dev.extendedpowah.LineOperations.message;
import static java.math.BigInteger.valueOf;

final class ResourceVault implements MaterialStorage {
    private final BulkStock stock = new BulkStock();
    private final GridMachine device;

    ResourceVault(GridMachine device) { this.device = device; }

    void save(CompoundTag tag) {
        for (var id : stock.keys()) tag.putByteArray("stock/" + id, stock.count(id).toByteArray());
    }

    void load(CompoundTag tag) {
        for (var id : BulkStock.ALLOWED) {
            stock.extract(id, stock.count(id), false);
            stock.insert(id, MachineEntity.amount(tag, "stock/" + id), false);
        }
    }

    static ResourceVault find(ServerLevel level, BlockPos start) {
        if (!level.isLoaded(start)) return null;
        if (level.getBlockEntity(start) instanceof MachineEntity target) return target.vault;
        if (!level.getBlockState(start).is(ExtendedPowah.BUS.get())) return null;
        var queue = new ArrayDeque<BlockPos>();
        var seen = new HashSet<BlockPos>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty()) {
            var pos = queue.remove();
            for (var side : Direction.values()) {
                var next = pos.relative(side);
                if (seen.contains(next) || !level.isLoaded(next)) continue;
                if (level.getBlockEntity(next) instanceof MachineEntity target && target.vault != null) return target.vault;
                if (seen.size() < 128 && level.getBlockState(next).is(ExtendedPowah.BUS.get())) {
                    seen.add(next);
                    queue.add(next);
                }
            }
        }
        return null;
    }

    static String key(ItemStack stack) {
        if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty()) return "";
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    BigInteger process(ItemStack input, ItemStack output, BigInteger limit) {
        var used = stock.process(key(input), key(output), output.getCount(), limit);
        if (used.signum() > 0) device.setChanged();
        return used;
    }

    long available(int level, int band, BigInteger amount) {
        return Extraction.available(stock, level, band, amount);
    }

    boolean hasOre(String focus) { return Extraction.hasOre(stock, focus); }

    Extraction.Conversion selectOre(int cursor, String focus, boolean powder, BigInteger amount) {
        return Extraction.select(stock, cursor, focus, powder, amount);
    }

    BigInteger count(String id) { return stock.count(id); }

    BigInteger adjustInTransaction(String id, BigInteger delta) {
        return delta.signum() < 0 ? stock.extract(id, delta.negate(), false) : stock.insert(id, delta, false);
    }

    BigInteger store(String id, BigInteger count, boolean simulate) {
        var added = stock.insert(id, count, simulate);
        if (!simulate && added.signum() > 0) device.setChanged();
        return added;
    }

    @Override
    public long insert(ItemStack item, long count, boolean simulate) {
        return store(key(item), valueOf(count), simulate).longValueExact();
    }

    @Override
    public BigInteger take(String id, BigInteger request) {
        var moved = stock.extract(id, request, false);
        if (moved.signum() > 0) device.setChanged();
        return moved;
    }

    @Override
    public long extract(ItemStack item, long count, boolean simulate) {
        var id = key(item);
        return (simulate ? stock.extract(id, valueOf(count), true) : take(id, valueOf(count))).longValueExact();
    }

    void interact(ServerPlayer player, ItemStack hand) {
        if (!hand.isEmpty()) {
            var id = key(hand);
            if (!BulkStock.ALLOWED.contains(id)) {
                player.sendSystemMessage(message("unsupported"));
                return;
            }
            device.sample = id;
            device.setChanged();
            if (player.isShiftKeyDown()) {
                int moved = (int) insert(hand, hand.getCount(), false);
                if (!player.isCreative()) hand.shrink(moved);
            }
        } else if (player.isShiftKeyDown() && !device.sample.isEmpty()) {
            var stack = MachineEntity.item(device.sample).getDefaultInstance();
            int count = (int) extract(stack, stack.getMaxStackSize(), false);
            if (count > 0) player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack.copyWithCount(count));
        }
        player.sendSystemMessage(message("vault", stock.keys().size()));
        if (!device.sample.isEmpty()) show(player, device.sample);
    }

    private void show(ServerPlayer player, String id) {
        player.sendSystemMessage(message("stock", MachineEntity.item(id).getDefaultInstance().getHoverName(),
                stock.count(id).toString()));
    }

    BigInteger exportable() {
        int reserve = device.control.reserve;
        var locked = reserve == 0 ? BigInteger.ZERO : BigInteger.TEN.pow(reserve-1);
        return stock.count(device.sample).subtract(locked).max(BigInteger.ZERO);
    }

    String export(ServerLevel level) {
        if (device.sample.isEmpty() || exportable().signum() == 0) return "ingredients";
        var sides = java.util.List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);
        for (int i = 0; i < 4; i++) {
            var direction = sides.get((i+device.control.priority)%4);
            var pos = device.getBlockPos().relative(direction);
            if (!level.isLoaded(pos)) continue;
            var storage = MaterialStorage.external(level, pos, direction.getOpposite());
            if (storage == null) continue;
            var stack = MachineEntity.item(device.sample).getDefaultInstance();
            long request = exportable().min(valueOf(Long.MAX_VALUE)).longValueExact();
            long added = storage.insert(stack, request, false);
            if (added <= 0) continue;
            take(device.sample, valueOf(added));
            return "success";
        }
        return "warehouse";
    }

    static Strata base(ServerLevel level, GridMachine drill) {
        var block = level.getBlockState(drill.getBlockPos().below()).getBlock();
        String id = BuiltInRegistries.BLOCK.getKey(block).toString();
        for (var stratum : Strata.values()) if (stratum.base.equals(id)) return stratum;
        return null;
    }

    static BigInteger production(ServerLevel level, Strata stratum) {
        if (level.dimension().equals(QuantumTravel.HORIZON)) return stratum.yield().shiftLeft(3);
        return level.dimension().equals(QuantumTravel.COSMOS) ? stratum.yield().shiftLeft(4) : stratum.yield();
    }

    static String drill(ServerLevel level, GridMachine drill, boolean execute) {
        var stratum = base(level, drill);
        if (stratum == null) return "base";
        if (!Strata.SAMPLES.contains(drill.sample)) return "select";
        ResourceVault vault = HarvestMachine.vault(level, drill);
        if (vault == null) return "missing_vault";
        var price = stratum.fee(drill.sample);
        if (!drill.grid.stored().covers(price)) return "power";
        var quantity = production(level, stratum);
        if (!vault.store(drill.sample, quantity, true).equals(quantity)) return "full";
        if (!execute) return "ready";
        drill.grid.spend(price);
        vault.store(drill.sample, quantity, false);
        drill.setChanged();
        if (level.getGameTime() >= drill.nextLineFlash) {
            drill.nextLineFlash = level.getGameTime() + 20;
            drill.signal(level, QuantumShow.HARVEST);
        }
        return "success";
    }
}
