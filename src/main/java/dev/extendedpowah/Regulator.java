package dev.extendedpowah;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;

import java.math.BigInteger;

final class Regulator {
    static final String[] INPUTS = {"fe","q","input","output","active","redstone","vault","DE","AM","GW","VE","SC","NE"};
    static final String[] MODES = {"normal","stop","start","auto","interlock"};
    static final String[] OPS = {">=", "<", "=", ">"};
    static final Direction[] SIDES = Direction.values();
    String owner = "";
    int mode, source, input, op, digits = 1, exponent;
    int priority, reserve, override;
    boolean running;

    int state(long tick) {
        if (!running || override == 1) return 0;
        if (!status.isEmpty() && !status.equals("success") && !status.equals("ready") && !status.equals("job")) return 2;
        return tick < activeUntil ? 1 : 0;
    }

    void report(long tick, String result) {
        status = result;
        if ("success".equals(result)) activeUntil = tick + 20;
    }
    boolean enabled;
    long sampleAt, activeUntil;
    String status = "";

    boolean allowed(ServerPlayer player, GridMachine machine) {
        var id = player.getUUID().toString();
        return player.isAlive() && !player.isSpectator() && player.getAbilities().mayBuild
                && (owner.isEmpty() || owner.equals(id)) && (machine.owner.isEmpty() || machine.owner.equals(id))
                && machine.getLevel() == player.level() && !machine.isRemoved()
                && player.level().isLoaded(machine.getBlockPos()) && player.level().getBlockEntity(machine.getBlockPos()) == machine
                && player.blockPosition().closerThan(machine.getBlockPos(), 64)
                && player.mayInteract((ServerLevel) player.level(), machine.getBlockPos());
    }

    BigInteger limit() { return BigInteger.valueOf(digits).multiply(BigInteger.TEN.pow(exponent)); }

    private static BigInteger count(Container inventory) {
        if (inventory == null) return null;
        long total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) total += inventory.getItem(i).getCount();
        return BigInteger.valueOf(total);
    }

    BigInteger read(ServerLevel level, GridMachine machine) {
        var pos = machine.getBlockPos();
        if (source > 0) pos = pos.relative(SIDES[source - 1]);
        if (!level.isLoaded(pos)) return null;
        if (input == 5) return BigInteger.valueOf(level.getBestNeighborSignal(pos));
        var entity = level.getBlockEntity(pos);
        if (!(entity instanceof GridMachine target)) return input == 2 && entity instanceof Container c ? count(c) : null;
        if (!target.owner.isEmpty() && !target.owner.equals(owner)) return null;
        if (!target.control.owner.isEmpty() && !target.control.owner.equals(owner)) return null;
        return switch (input) {
            case 0 -> target.grid.stored().energy();
            case 1 -> target.grid.stored().particles();
            case 2 -> target.inventory == null ? null : count(target.inventory.input);
            case 3 -> target.inventory == null ? null : count(target.inventory.auxiliary);
            case 4 -> target.control.state(level.getGameTime()) == 1 ? BigInteger.ONE : BigInteger.ZERO;
            case 6 -> target.vault == null || target.sample.isEmpty() ? null : target.vault.count(target.sample);
            default -> target.fields == null ? null : target.fields.stored(FieldBank.CHANNELS.get(input - 7));
        };
    }

    boolean matches(BigInteger value) {
        if (value == null) return false;
        int c = value.compareTo(limit());
        return switch (op) { case 0 -> c >= 0; case 1 -> c < 0; case 2 -> c == 0; default -> c > 0; };
    }

    boolean needsSignal() { return override == 0 && (mode == 0 || mode == 4); }

    boolean run(ServerLevel level, GridMachine machine, boolean normal) {
        running = override == 0 ? evaluate(level, machine, normal) : override == 2 && !owner.isEmpty();
        return running;
    }

    private boolean evaluate(ServerLevel level, GridMachine machine, boolean normal) {
        if (mode == 0) return normal;
        if (mode == 1 || owner.isEmpty()) return false;
        if (mode == 2) return true;
        if (level.getGameTime() >= sampleAt) {
            enabled = matches(read(level, machine));
            sampleAt = level.getGameTime() + 5;
        }
        return enabled && (mode == 3 || normal);
    }

    void save(CompoundTag tag) {
        if (owner.isEmpty()) return;
        tag.putInt("priority",priority);
        tag.putInt("reserve",reserve);
        tag.putString("operator", owner);
        tag.putInt("operation", mode);
        tag.putInt("override", override);
        tag.putInt("senseSide", source);
        tag.putInt("sense", input);
        tag.putInt("compare", op);
        tag.putInt("mantissa", digits);
        tag.putInt("exponent", exponent);
    }

    void load(CompoundTag tag) {
        priority = Math.clamp(QuantumKey.readLong(tag,"priority"), 0, 3);
        reserve = Math.clamp(QuantumKey.readLong(tag,"reserve"), 0, 40);
        owner = MachineEntity.text(tag, "operator");
        override = Math.clamp(QuantumKey.readLong(tag,"override"), 0, 2);
        mode = Math.clamp(QuantumKey.readLong(tag,"operation"), 0, MODES.length-1);
        source = Math.clamp(QuantumKey.readLong(tag,"senseSide"), 0, SIDES.length);
        input = Math.clamp(QuantumKey.readLong(tag,"sense"), 0, INPUTS.length-1);
        op = Math.clamp(QuantumKey.readLong(tag,"compare"), 0, OPS.length-1);
        digits = tag.contains("mantissa") ? Math.clamp(QuantumKey.readLong(tag,"mantissa"), 0, 999) : 1;
        exponent = Math.clamp(QuantumKey.readLong(tag,"exponent"), 0, 2048);
        sampleAt = 0;
    }
}
