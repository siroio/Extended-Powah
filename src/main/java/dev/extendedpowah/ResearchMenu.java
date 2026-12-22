package dev.extendedpowah;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.List;
import static dev.extendedpowah.Beamline.Part;
import static dev.extendedpowah.ControlMenu.label;

final class ResearchMenu extends AbstractContainerMenu {
    record Topic(String id, int parents, Part goal, Part reward) {}
    static final List<Topic> TOPICS = List.of(
            new Topic("power",0,new Part("quantum_alloy"),new Part("photon_capsule",8)),
            new Topic("cell",1,new Part("field_cell"),new Part("field_conduit",16)),
            new Topic("fission",2,new Part("field_refinery"),new Part("cold_cartridge",4)),
            new Topic("am",4,new Part("am_lens"),new Part("positron_bunch",16)),
            new Topic("gw",4,new Part("gw_lens"),new Part("neutron_lamella",8)),
            new Topic("ve",4,new Part("ve_lens"),new Part("phonon_crystal",16)),
            new Topic("focus",56,new Part("confluence_core"),new Part("casimir_plate",4)),
            new Topic("sun",2,new Part("stellar_nucleus"),new Part("quark_plasma",8)),
            new Topic("sea",192,new Part("horizon_key"),new Part("ve_lens")),
            new Topic("shards",256,new Part("horizon_shard",32),new Part("confluence_core")),
            new Topic("crown",512,new Part("stellar_crown"),new Part("crystal_planck",4)));
    static final String KEY = "extendedpowah:research";
    final SimpleContainerData data = new SimpleContainerData(4);
    private final Player owner;

    static void open(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider((id,inventory,user) -> new ResearchMenu(id,inventory),
                label("research")),buffer -> {});
    }

    ResearchMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) { this(id,inventory); }

    ResearchMenu(int id, Inventory inventory) {
        super(ExtendedPowah.RESEARCH.get(),id);
        owner = inventory.player;
        addDataSlots(data);
        refresh();
    }

    static int progress(Player player) {
        var tag = MachineEntity.compound(player.getPersistentData(),Player.PERSISTED_NBT_TAG);
        return (int)QuantumKey.readLong(tag,KEY) & ((1<<TOPICS.size())-1);
    }

    Topic topic() { return TOPICS.get(data.get(0)); }
    boolean done() { return (data.get(1)&(1<<data.get(0))) != 0; }
    boolean unlocked() { return (data.get(1)&topic().parents)==topic().parents; }
    boolean ready() { return !done() && unlocked() && data.get(2)>=topic().goal.count() && data.get(3)>0; }

    private void refresh() {
        if (!(owner instanceof ServerPlayer)) return;
        data.set(1,progress(owner));
        data.set(2,Math.min(32767,owner.getInventory().countItem(ItemBatch.stack(topic().goal).getItem())));
        data.set(3,owner.getInventory().getFreeSlot() >= 0 ? 1 : 0);
    }

    @Override
    public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return owner == player && player.isAlive() && !player.isSpectator()
                && player.getMainHandItem().is(Items.BOOK) && player.getOffhandItem().is(ExtendedPowah.ALLOY.get());
    }

    @Override
    public boolean clickMenuButton(Player player,int id) {
        if (!(player instanceof ServerPlayer) || !stillValid(player)) return false;
        if (id>=0 && id<TOPICS.size()) data.set(0,id);
        else {
            refresh();
            if (id != 20 + data.get(0) || !ready()) return false;
            var persisted = MachineEntity.compound(owner.getPersistentData(),Player.PERSISTED_NBT_TAG);
            var reward = ItemBatch.stack(topic().reward);
            int slot = owner.getInventory().getFreeSlot();
            if (slot < 0 || reward.isEmpty() || reward.getCount() > reward.getMaxStackSize()) return false;
            persisted.putInt(KEY,data.get(1) | (1<<data.get(0)));
            owner.getPersistentData().put(Player.PERSISTED_NBT_TAG,persisted);
            owner.getInventory().setItem(slot,reward);
        }
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player,int index) { return ItemStack.EMPTY; }
}
