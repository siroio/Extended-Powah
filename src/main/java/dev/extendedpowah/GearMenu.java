package dev.extendedpowah;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

final class GearMenu extends AbstractContainerMenu {
    static final int MODULE = 11;
    static final int CHANGE_MODE = 10;
    private final Player owner;
    private final ItemStack held;
    private final SimpleContainerData data = new SimpleContainerData(9);
    final Technology.Spec spec;

    static MutableComponent label(String key, Object... args) {
        return net.minecraft.network.chat.Component.translatable("tuning.extendedpowah." + key, args);
    }

    static void use(PlayerInteractEvent.RightClickItem event) {
        var player = event.getEntity();
        if (!player.isShiftKeyDown() || player.isSpectator() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (player.getMainHandItem().is(net.minecraft.world.item.Items.BOOK) && player.getOffhandItem().is(ExtendedPowah.ALLOY.get())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            if (player instanceof ServerPlayer server) ResearchMenu.open(server);
            return;
        }
        var spec = ExtendedPowah.spec(player.getMainHandItem().getItem());
        if (spec == null || !spec.gear()) return;
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        if (player instanceof ServerPlayer server) {
            var provider = new SimpleMenuProvider((id, inventory, user) -> new GearMenu(id, inventory, spec), label("title"));
            server.openMenu(provider, buffer -> buffer.writeUtf(spec.id()));
        }
    }

    GearMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, Technology.byId(buffer.readUtf()));
    }

    GearMenu(int id, Inventory inventory, Technology.Spec spec) {
        super(ExtendedPowah.TUNING.get(), id);
        owner = inventory.player;
        held = owner.getMainHandItem();
        this.spec = spec;
        addDataSlots(data);
        refresh();
    }

    @Override
    public boolean stillValid(Player player) {
        return player == owner && player.isAlive() && !player.isSpectator() && held == player.getMainHandItem()
                && held.getCount() == 1 && spec != null && spec.gear() && ExtendedPowah.spec(held.getItem()) == spec;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    int level(GearTuning track) { return data.get(track.ordinal()); }
    int capacitors(GearTuning track) { return data.get(2 + track.ordinal()); }
    int stock(GearTuning track) { return data.get(4 + track.ordinal()); }
    boolean drill() { return spec.family().equals("resonance_drill"); }
    boolean helmet() { return spec.family().equals("field_helmet"); }
    boolean hasModes() { return drill() || helmet(); }
    boolean canSwitch() {
        return hasModes() && level(GearTuning.CONTROL) >= (drill() ? DrillMode.PLANE.level : Visor.TOOL.level);
    }
    Visor visor() { return Visor.MODES.get(Math.clamp(data.get(7), 0, Visor.MODES.size() - 1)); }
    DrillMode mode() { return DrillMode.MODES.get(Math.clamp(data.get(7), 0, DrillMode.MODES.size()-1)); }
    int module() { return data.get(8); }
    boolean creative() { return data.get(6) != 0; }

    boolean canUpgrade(GearTuning track) {
        return level(track) < GearTuning.MAX && (creative()
                || capacitors(track) > 0 && stock(track) >= GearTuning.cost(level(track)));
    }

    private int count(Item item) {
        int total = 0;
        for (int i = 0; i < 36; i++) {
            var stack = owner.getInventory().getItem(i);
            if (stack.is(item)) total += stack.getCount();
        }
        return Math.min(total, Short.MAX_VALUE);
    }

    private void spend(Item item, int required) {
        for (int i = 0; i < 36 && required > 0; i++) {
            var stack = owner.getInventory().getItem(i);
            if (!stack.is(item)) continue;
            int taken = Math.min(required, stack.getCount());
            stack.shrink(taken);
            required -= taken;
        }
    }

    private void refresh() {
        if (!(owner instanceof ServerPlayer) || !stillValid(owner)) return;
        for (var track : GearTuning.TRACKS) {
            int current = track.level(held);
            int i = track.ordinal();
            data.set(i, current);
            data.set(2 + i, current == GearTuning.MAX ? 0 : count(MachineEntity.item(GearTuning.CAPACITORS.get(current))));
            data.set(4 + i, count(MachineEntity.item(track.material)));
        }
        data.set(6, owner.getAbilities().instabuild ? 1 : 0);
        if (drill()) data.set(8, DrillMode.module(held));
        if (drill()) data.set(7, DrillMode.selected(held).ordinal());
        if (helmet()) data.set(7, Visor.selected(held).ordinal());
    }

    @Override
    public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer) || !stillValid(player) || id < 0 || id > MODULE) return false;
        refresh();
        if (id == MODULE) {
            if (!drill() || level(GearTuning.CONTROL) < 4) return false;
            held.set(GearTuning.drillModule.get(), (module() + 1) % 3);
        } else if (id == CHANGE_MODE) {
            if (!canSwitch()) return false;
            int control = level(GearTuning.CONTROL);
            if (drill()) held.set(GearTuning.drillMode.get(), mode().next(control).ordinal());
            else held.set(GearTuning.visorMode.get(), visor().next(control).ordinal());
        } else {
            var track = GearTuning.TRACKS.get(id / GearTuning.MAX);
            int current = level(track);
            if (id != track.button(current) || !canUpgrade(track)) return false;
            if (!creative()) {
                spend(MachineEntity.item(GearTuning.CAPACITORS.get(current)), 1);
                spend(MachineEntity.item(track.material), GearTuning.cost(current));
            }
            track.install(held, spec, current + 1);
        }
        owner.getInventory().setChanged();
        broadcastChanges();
        return true;
    }
}
