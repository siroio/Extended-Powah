package dev.extendedpowah;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import owmii.powah.block.Blcks;

import static dev.extendedpowah.ExtendedPowah.*;
import static dev.extendedpowah.PowerGrid.compact;

final class MachineControls {
    private static void offer(MachineEntity machine, ServerPlayer player, ItemStack stack) {
        var inventory = machine.inventory;
        if (stack.isEmpty()) {
            player.getInventory().placeItemBackInInventory(inventory.removeItem(0, 99));
            return;
        }
        var current = inventory.getItem(0);
        if (!inventory.canPlaceItem(0, stack) || !current.isEmpty() && !ItemStack.isSameItemSameComponents(current, stack)) {
            ConsoleMenu.open(machine, player);
            return;
        }
        int moved = Math.min(stack.getCount(), stack.getMaxStackSize() - current.getCount());
        if (moved <= 0) return;
        inventory.setItem(0, stack.copyWithCount(current.getCount() + moved));
        stack.shrink(moved);
    }

    static void crown(ServerLevel level, ServerPlayer player, MachineEntity seed, ItemStack item) {
        if (level.dimension() != QuantumTravel.COSMOS || seed.station() != Beamline.Station.UNIVERSE
                || seed.growth != 3 || !seed.control.allowed(player,seed)
                || !item.is(MachineEntity.item("extendedpowah:stellar_crown"))) return;
        seed.growth = 4;
        item.consume(1,player);
        seed.setChanged();
        player.sendSystemMessage(Component.literal("10^1400 FE"),true);
    }

    static void use(PlayerInteractEvent.RightClickBlock event) {
        if (FieldTools.use(event)) return;
        var level = event.getLevel();
        if (!(level.getBlockState(event.getPos()).getBlock() instanceof MachineBlock block)) return;
        var item = event.getItemStack();
        if (event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND && event.getEntity().isShiftKeyDown()
                && level.getBlockEntity(event.getPos()) instanceof MachineEntity source && source.fields != null
                && source.fields.tier() < 3 && item.is(MachineEntity.item(GearTuning.CAPACITORS.get(2 + source.fields.tier())))) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (event.getEntity() instanceof ServerPlayer player && !player.isSpectator() && player.getAbilities().mayBuild
                    && player.mayInteract((ServerLevel) level, event.getPos()) && source.fields.expand()) {
                item.consume(1, player);
                source.setChanged();
                player.sendSystemMessage(Component.literal("×" + compact(source.fields.scale(1))), true);
            }
            return;
        }
        if (event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND
                && level.getBlockEntity(event.getPos()) instanceof MachineEntity target && target.inventory != null) {
            boolean shift = event.getEntity().isShiftKeyDown();
            boolean pedestal = target.station() == Beamline.Station.PEDESTAL;
            if (item.isEmpty() && !shift || pedestal && (item.isEmpty() || !shift)) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
                if (level instanceof ServerLevel && event.getEntity() instanceof ServerPlayer player && !player.isSpectator()) {
                    if (pedestal && (shift || !item.isEmpty())) offer(target, player, item);
                    else ConsoleMenu.open(target, player);
                }
                return;
            }
        }
        if (block instanceof LineBlock tech && (tech.station == Beamline.Station.FIELD_REFINERY || tech.station == Beamline.Station.STAR_LOOM)
                && item.is(net.minecraft.world.item.Items.BOOK) && event.getEntity().isShiftKeyDown()
                && event.getEntity().getOffhandItem().is(ALLOY.get())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (level instanceof ServerLevel server && event.getEntity() instanceof ServerPlayer player
                    && server.getBlockEntity(event.getPos()) instanceof MachineEntity machine && machine.control.allowed(player,machine)) {
                machine.research |= ResearchMenu.progress(player);
                machine.setChanged();
                player.sendSystemMessage(ControlMenu.label("applied",Integer.bitCount(machine.research)),true);
            }
            return;
        }
        if (block instanceof LineBlock line && line.station == Beamline.Station.UNIVERSE
                && item.is(MachineEntity.item("extendedpowah:stellar_crown"))) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (level instanceof ServerLevel server && event.getEntity() instanceof ServerPlayer player
                    && server.getBlockEntity(event.getPos()) instanceof MachineEntity seed) crown(server, player, seed, item);
            return;
        }
        if (block instanceof LineBlock line) {
            if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
            if ((line.station == Beamline.Station.EXTRACTOR || line.station == Beamline.Station.AMPLIFIER)
                    && !event.getEntity().isShiftKeyDown()) {
                String sample = item.isEmpty() ? "" : ResourceVault.key(item);
                if (!sample.isEmpty() && !Extraction.ITEMS.contains(sample)) return;
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
                if (level instanceof ServerLevel server && event.getEntity() instanceof ServerPlayer player
                        && !player.isSpectator() && server.getBlockEntity(event.getPos()) instanceof MachineEntity machine) {
                    if (!sample.isEmpty()) {
                        if (!machine.harvest.prioritize(sample)) {
                            player.sendSystemMessage(Component.translatable("harvest.extendedpowah.sample"));
                            return;
                        }
                        machine.setChanged();
                    }
                    HarvestMenu.open(machine, player);
                }
                return;
            }
            boolean vault = line.station == Beamline.Station.VAULT;
            boolean drill = line.station == Beamline.Station.DRILL;
            if (vault || drill && !item.isEmpty()) {
                if (item.getItem() instanceof net.minecraft.world.item.BlockItem && !item.isEmpty()
                        && !BulkStock.ALLOWED.contains(ResourceVault.key(item))) return;
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
                if (level instanceof ServerLevel server && event.getEntity() instanceof ServerPlayer player
                        && !player.isSpectator() && server.getBlockEntity(event.getPos()) instanceof MachineEntity machine) {
                    if (vault && item.isEmpty() && !player.isShiftKeyDown()) VaultMenu.open(machine, player);
                    else if (vault) machine.vault.interact(player, item);
                    else if (Strata.SAMPLES.contains(ResourceVault.key(item))) {
                        machine.sample = ResourceVault.key(item);
                        machine.setChanged();
                        LineOperations.inspect(server, machine, player, false);
                    } else player.sendSystemMessage(LineOperations.message("unsupported"));
                }
                return;
            }
            boolean coolant = line.station == Beamline.Station.CRYOSTAT && (item.is(net.minecraft.world.item.Items.BUCKET)
                    || QuantumCoolant.ALL.stream().skip(Technology.GRAVITON - 1).anyMatch(c -> item.is(c.bucket.get())));
            if (!item.isEmpty() && !coolant) return;
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (level instanceof ServerLevel server && event.getEntity() instanceof ServerPlayer player
                    && !player.isSpectator() && server.getBlockEntity(event.getPos()) instanceof MachineEntity machine) {
                if (coolant && QuantumCoolant.exchange(machine, player)) machine.setChanged();
                LineOperations.inspect(server, machine, player, !coolant && player.isShiftKeyDown());
            }
            return;
        }
        if (Resonator.supports(block.spec) && event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND
                && (item.is(RESONATOR.get()) || item.isEmpty() && event.getEntity().isShiftKeyDown())
                && level.getBlockEntity(event.getPos()) instanceof MachineEntity target
                && (item.is(RESONATOR.get()) || target.resonant)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (level instanceof ServerLevel && event.getEntity() instanceof ServerPlayer player && !player.isSpectator()) {
                if (item.isEmpty()) Resonator.remove(target, player);
                else Resonator.install(target, player, item);
            }
            return;
        }
        if (!block.isCollector() && !block.isPress()) {
            if (block.spec != null && block.spec.kind().equals("pipe")) return;
            if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || event.getEntity().isShiftKeyDown()
                    && !event.getItemStack().isEmpty() && !Battery.isBattery(event.getItemStack())) return;
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (level instanceof ServerLevel server && event.getEntity() instanceof ServerPlayer player
                    && !player.isSpectator() && server.getBlockEntity(event.getPos()) instanceof MachineEntity machine) {
                if (block == MATRIX.get()) Assembly.operate(server, machine, player);
                else Equipment.use(server, machine, player);
            }
            return;
        }
        boolean crystal = block.isPress() && event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND
                && item.is(MachineEntity.item("extendedpowah:crystal_block_graviton"));
        if (!crystal && !item.isEmpty() && !item.is(ALLOY.get()) && !item.is(CRYOGEL.get()) && !item.is(Blcks.DRY_ICE.get().asItem())
                && !item.is(QUANTUM_ORE.get().asItem()) && !item.is(QUARK_CORE.get().asItem())
                && !item.is(TACHYON_CORE.get().asItem()) && !item.is(TACHYON.get())) return;
        if (event.getEntity().isShiftKeyDown() && !item.isEmpty()) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(level instanceof ServerLevel server) || !(event.getEntity() instanceof ServerPlayer player)
                || player.isSpectator() || !(server.getBlockEntity(event.getPos()) instanceof MachineEntity machine)) return;

        boolean changed = block.isCollector()
                ? collector(server, machine, player, item)
                : press(server, machine, player, item);
        if (changed) {
            item.consume(1, player);
            machine.setChanged();
            server.playSound(null, event.getPos(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.6F, 1.4F);
        }
        status(server, machine, player);
    }

    private static boolean collector(ServerLevel level, MachineEntity machine, ServerPlayer player, ItemStack item) {
        var grid = machine.grid;
        if (item.is(Blcks.DRY_ICE.get().asItem())) return grid.refill(1);
        if (item.is(CRYOGEL.get())) return grid.refill(8);
        if (!item.is(ALLOY.get())) return false;
        return overclock(level, machine, player);
    }

    static boolean overclock(ServerLevel level, MachineEntity machine, ServerPlayer player) {
        var grid = machine.grid;
        var press = PipeNetwork.funding(level, machine.getBlockPos(), grid.upgradeCost());
        if (press == null || !grid.upgrade(press.grid)) {
            cost(player, grid.upgradeCost());
            return false;
        }
        press.setChanged();
        machine.signal(level, QuantumShow.UPGRADE);
        return true;
    }

    private static boolean press(ServerLevel level, MachineEntity machine, ServerPlayer player, ItemStack item) {
        if (item.is(MachineEntity.item("extendedpowah:crystal_block_graviton"))) {
            if (!Accelerator.trapAntiprotons(level, machine)) {
                if (machine.spec() == null || machine.spec().tier() < Technology.GRAVITON)
                    player.sendSystemMessage(label("collider_tier"));
                else {
                    Accelerator.report(level, machine.getBlockPos(), player, true);
                    cost(player, Flux.POLARIZATION);
                }
                return false;
            }
            player.getInventory().placeItemBackInInventory(ANTIPROTON.toStack());
            return true;
        }
        if (item.is(TACHYON.get())) {
            Accelerator.report(level, machine.getBlockPos(), player, true);
            return false;
        }
        if (item.is(TACHYON_CORE.get().asItem())) {
            if (!Accelerator.formHiggs(level, machine)) {
                Accelerator.report(level, machine.getBlockPos(), player, true);
                cost(player, machine.processingCost(Flux.HIGGS));
                return false;
            }
            player.getInventory().placeItemBackInInventory(new ItemStack(HIGGS_CORE.get()));
            return true;
        }
        boolean makeQuarkCore = item.is(QUANTUM_ORE.get().asItem());
        if (!makeQuarkCore && !item.is(QUARK_CORE.get().asItem())) return false;
        if (makeQuarkCore) {
            if (!machine.grid.spend(machine.processingCost(Flux.KEI))) {
                cost(player, machine.processingCost(Flux.KEI));
                return false;
            }
            machine.signal(level, QuantumShow.CONDENSE);
        } else if (!Accelerator.formTachyon(level, machine)) {
            Accelerator.report(level, machine.getBlockPos(), player, false);
            cost(player, machine.processingCost(Flux.GAI));
            return false;
        }
        player.getInventory().placeItemBackInInventory(makeQuarkCore
                ? new ItemStack(QUARK_CORE.get()) : new ItemStack(TACHYON.get()));
        return true;
    }

    static void cost(ServerPlayer player, Flux required) {
        player.sendSystemMessage(Component.translatable("message.extendedpowah.cost",
                compact(required.energy()), compact(required.particles())));
    }

    private static void status(ServerLevel level, MachineEntity machine, ServerPlayer player) {
        var pos = machine.getBlockPos();
        var grid = machine.grid;
        boolean powered = level.hasNeighborSignal(pos);
        if (machine.block().isPress()) {
            var balance = grid.stored();
            player.sendSystemMessage(Component.translatable("message.extendedpowah.press", compact(balance.energy()),
                    compact(balance.particles()), label(powered ? "export" : "store")), true);
            if (player.isShiftKeyDown()) {
                Accelerator.report(level, pos, player, false);
                player.sendSystemMessage(Component.translatable("message.extendedpowah.exact",
                        balance.energy().toString(), balance.particles().toString()));
            }
            return;
        }

        var base = level.getBlockState(pos.below());
        String state;
        if (machine.findPress(level) == null) state = "disconnected";
        else if (base.is(HIGGS_CORE.get())) state = "higgs";
        else if (base.is(TACHYON_CORE.get())) state = "perpetual";
        else if (!level.dimension().equals(QuantumKey.DESTINATION)) state = "outside";
        else if (!PhotonPulse.openSky(level, pos)) state = "covered";
        else if (!base.is(QUARK_CORE.get()) && grid.coolant() < (powered ? 4 : 1)) state = "dry";
        else state = "ready";
        player.sendSystemMessage(Component.translatable("message.extendedpowah.collector",
                compact(grid.multiplier()), grid.coolant(), powered ? 4 : 1, label(state)), true);
        if (player.isShiftKeyDown()) cost(player, grid.upgradeCost());
    }

    private static Component label(String key) {
        return Component.translatable("message.extendedpowah." + key);
    }
}
