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
    final SimpleContainerData data = new SimpleContainerData(12);
    private final ServerPlayer operator;
    private final MachineEntity anchor;
    private MachineEntity target;
    private long refreshAt;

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
        if (machine != null) refresh();
    }

    @Override
    public boolean stillValid(Player player) {
        return anchor == null || player == operator && anchor.control.allowed(operator, anchor)
                && anchor.getBlockPos().closerThan(player.blockPosition(), 8);
    }

    private void refresh() {
        var level = (ServerLevel) operator.level();
        if (!stillValid(operator) || !target.control.allowed(operator, target)) return;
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
            default -> { return false; }
        }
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
