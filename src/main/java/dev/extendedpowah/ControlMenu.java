package dev.extendedpowah;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

final class ControlMenu extends AbstractContainerMenu {
    final SimpleContainerData data = new SimpleContainerData(104);
    private final ServerPlayer operator;
    private final MachineEntity anchor;
    private MachineEntity target;
    private final java.util.List<MachineEntity> nodes = new java.util.ArrayList<>();
    private java.math.BigInteger production, consumption;
    private long refreshAt, nextPoint, nextTotal;

    private void summary(long tick) {
        int[] states = new int[3];
        var total = java.math.BigInteger.ZERO;
        for (var node : nodes) {
            if (node.control.owner.isEmpty()) continue;
            states[node.control.state(tick)]++;
            total = total.add(node.grid.stored().energy());
        }
        for (int i=0; i<3; i++) data.set(69+i,Math.min(32767,states[i]));
        if (tick >= nextTotal) {
            nextTotal = tick+20;
            for (int i=72; i<95; i++) data.set(i,data.get(i+1));
            data.set(95,Math.min(32767,total.bitLength()));
        }
        String amount = total.toString();
        data.set(96,Integer.parseInt(amount.substring(0,Math.min(4,amount.length()))));
        data.set(97,amount.length()-1);
        data.set(98,target.control.override);
    }

    private void discover() {
        nodes.add(anchor);
        var level = (ServerLevel) operator.level();
        var pos = anchor.getBlockPos();
        for (int x = (pos.getX()-64)>>4; x <= (pos.getX()+64)>>4; x++)
            for (int z = (pos.getZ()-64)>>4; z <= (pos.getZ()+64)>>4; z++) {
                var chunk = level.getChunkSource().getChunkNow(x,z);
                if (chunk == null) continue;
                for (var entity : chunk.getBlockEntities().values())
                    if (entity instanceof MachineEntity m && m != anchor && !m.control.owner.isEmpty()
                            && m.control.allowed(operator,m)) nodes.add(m);
            }
        nodes.subList(1,nodes.size()).sort(java.util.Comparator.comparing(MachineEntity::getBlockPos));
    }

    private void history(long tick) {
        if (tick < nextPoint) return;
        nextPoint = tick + 20;
        var grid = target.grid;
        if (production != null) {
            for (int i=20; i<66; i++) data.set(i,data.get(i+2));
            data.set(66,grid.produced.subtract(production).max(java.math.BigInteger.ZERO).bitLength());
            data.set(67,grid.consumed.subtract(consumption).max(java.math.BigInteger.ZERO).bitLength());
        }
        production = grid.produced;
        consumption = grid.consumed;
    }

    static Component label(String key, Object... args) {
        return Component.translatable("control.extendedpowah." + key, args);
    }

    static void open(ServerPlayer player, MachineEntity machine) {
        if (!machine.control.allowed(player, machine) || !machine.getBlockPos().closerThan(player.blockPosition(), 8)) return;
        player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new ControlMenu(id, inventory, machine),
                label("title")), buffer -> {});
    }

    ControlMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, (MachineEntity)null);
    }

    ControlMenu(int id, Inventory inventory, MachineEntity machine) {
        super(ExtendedPowah.REGULATOR.get(), id);
        operator = inventory.player instanceof ServerPlayer sp ? sp : null;
        anchor = target = machine;
        addDataSlots(data);
        if (machine != null) { discover(); refresh(); }
    }

    @Override
    public boolean stillValid(Player player) {
        return anchor == null || player == operator && anchor.control.allowed(operator, anchor)
                && anchor.getBlockPos().closerThan(player.blockPosition(), 8);
    }

    private void refresh() {
        var level = (ServerLevel) operator.level();
        if (!stillValid(operator)) return;
        if (target != anchor && !target.control.allowed(operator,target)) select(0);
        nodes.removeIf(node -> node != anchor && !node.control.allowed(operator,node));
        refreshAt = level.getGameTime() + 5;
        var c = target.control;
        data.set(0,c.mode);
        data.set(1,c.source);
        data.set(2,c.input);
        data.set(3,c.op);
        data.set(4,c.digits);
        data.set(5,c.exponent);
        var value = c.read(level,target);
        String amount = value == null ? "0" : value.toString();
        data.set(6,value == null ? -1 : Integer.parseInt(amount.substring(0, Math.min(4,amount.length()))));
        data.set(7,amount.length()-1);
        data.set(8,c.matches(value) ? 1 : 0);
        data.set(9,nodes.indexOf(target)+1);
        data.set(10,nodes.size());
        data.set(11,Math.max(0,ConsoleMenu.RESULTS.indexOf(c.status)));
        data.set(12,c.priority);
        data.set(13,c.reserve);
        data.set(14,net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(target.block()));
        var delta = target.getBlockPos().subtract(anchor.getBlockPos());
        data.set(15,delta.getX());
        data.set(16,delta.getY());
        data.set(17,delta.getZ());
        data.set(18,target.vault != null ? 1 : 0);
        data.set(19,c.state(level.getGameTime())==1 ? 1 : 0);
        data.set(99,target.factory == null ? 0 : 1);
        if (target.factory != null) {
            ConsoleMenu.measure(data,100,Factory.peak(target));
            ConsoleMenu.measure(data,102,target.factory.processed);
        }
        history(level.getGameTime());
        summary(level.getGameTime());
        data.set(68,1 + FILTERS.indexOf(target.sample));
    }

    static final java.util.List<String> FILTERS = BulkStock.ALLOWED.stream().sorted().toList();

    private void select(int index) {
        target = nodes.get(index);
        production = consumption = null;
        nextPoint = 0;
        for (int i=20; i<68; i++) data.set(i,0);
    }

    @Override
    public void broadcastChanges() {
        if (operator != null && operator.level().getGameTime() >= refreshAt) refresh();
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (player != operator || !stillValid(player) || !target.control.allowed(operator,target)) return false;
        var c = target.control;
        switch (id) {
            case 0 -> c.mode = (c.mode+1)%Regulator.MODES.length;
            case 1 -> c.source = (c.source+1)%7;
            case 2 -> c.input = (c.input+1)%Regulator.INPUTS.length;
            case 3 -> c.op = (c.op+1)%4;
            case 4,5,6,7 -> c.digits = Math.clamp(c.digits + new int[]{-10,-1,1,10}[id-4],0,999);
            case 8,9,10,11 -> c.exponent = Math.clamp(c.exponent + new int[]{-12,-1,1,12}[id-8],0,2048);
            case 12,13 -> {
                int i = nodes.indexOf(target);
                do i = Math.floorMod(i+(id==12 ? -1 : 1),nodes.size());
                while (!nodes.get(i).control.allowed(operator,nodes.get(i)));
                select(i);
                refresh();
                return true;
            }
            case 14,15,19 -> {
                for (var m : nodes) if (!m.control.owner.isEmpty() && m.control.allowed(operator,m)) {
                    m.control.override = id==19 ? 0 : id==14 ? 2 : 1;
                    m.control.sampleAt = 0;
                    m.setChanged();
                }
                refresh();
                return true;
            }
            case 16,17,18 -> {
                if (target.vault == null) return false;
                if (id == 16) c.priority = (c.priority+1)%4;
                if (id == 17) c.reserve = (c.reserve+1)%41;
                if (id == 18) {
                    int i = FILTERS.indexOf(target.sample)+1;
                    target.sample = i == FILTERS.size() ? "" : FILTERS.get(i);
                }
            }
            default -> { return false; }
        }
        c.override = 0;
        c.owner = operator.getUUID().toString();
        c.sampleAt = 0;
        target.setChanged();
        refresh();
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
