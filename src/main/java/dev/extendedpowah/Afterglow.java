package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import java.util.ArrayDeque;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = ExtendedPowah.ID)
final class Afterglow {
    private static final WeakHashMap<ServerLevel, ArrayDeque<BlockPos>> pending = new WeakHashMap<>();

    @SubscribeEvent
    static void loaded(ChunkEvent.Load event) {
        if (!event.isNewChunk() || !(event.getLevel() instanceof ServerLevel level)
                || !level.dimension().equals(QuantumTravel.HORIZON)) return;
        var chunk = event.getChunk().getPos();
        pending.computeIfAbsent(level,k -> new ArrayDeque<>()).add(new BlockPos(chunk.getMinBlockX(),50,chunk.getMinBlockZ()));
    }

    @SubscribeEvent
    static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.dimension().equals(QuantumTravel.HORIZON)) return;
        var queue = pending.get(level);
        if (queue == null || queue.isEmpty()) return;
        var origin = queue.remove();
        if (level.isLoaded(origin)) shape(level,origin);
    }

    static int relief(long seed, int x, int z) {
        double bend = Math.sin(z*0.058 + (seed & 255))*9;
        double valley = Math.abs(Math.sin((x+bend)*0.071 + ((seed>>>8)&255)));
        return valley < 0.29 ? (int)(valley*21)-6 : 0;
    }

    static boolean beacon(long seed, BlockPos pos) {
        long hash = (pos.getX()>>4)*341873128712L + (pos.getZ()>>4)*132897987541L + seed;
        return ((hash ^ (hash >>> 17)) & 3) == 0;
    }

    static boolean rich(ServerLevel level, BlockPos pos) {
        return level.dimension().equals(QuantumTravel.HORIZON) && pos.distSqr(new BlockPos(0,pos.getY(),0)) >= 1024
                && beacon(level.getSeed(),pos);
    }

    static void shape(ServerLevel level, BlockPos origin) {
        boolean tower = beacon(level.getSeed(),origin);
        int height = 10 + Math.floorMod(level.getSeed() + origin.getX()/16 + origin.getZ()/16, 13);
        for (int dx=0; dx<16; dx++) for (int dz=0; dz<16; dz++) {
            var pos = origin.offset(dx,0,dz);
            int x = pos.getX(), z = pos.getZ();
            if (Math.abs(x)<=15 && Math.abs(z)<=15 || !level.getBlockState(pos).is(Blocks.AMETHYST_BLOCK)
                    || !level.getBlockState(pos.above()).isAir()) continue;
            int radius = Math.abs(dx-8)+Math.abs(dz-8);
            if (tower && radius <= 3) {
                int top = height - radius*3;
                for (int i=1; i<=top; i++) {
                    var at = pos.above(i);
                    if (!level.getBlockState(at).isAir()) break;
                    var block = i==top || i%5==0 ? Blocks.SEA_LANTERN : radius==0 ? ExtendedPowah.QUANTUM_ORE.get()
                            : (i+radius)%3==0 ? Blocks.AMETHYST_BLOCK : Blocks.TINTED_GLASS;
                    level.setBlock(at,block.defaultBlockState(),2);
                }
            } else {
                int depth = -relief(level.getSeed(),x,z);
                for (int i=0; i<depth; i++) {
                    var at = pos.below(i);
                    if (!level.getBlockState(at).is(i==0 ? Blocks.AMETHYST_BLOCK : i<=4 ? Blocks.CALCITE : Blocks.DEEPSLATE)) break;
                    level.setBlock(at,Blocks.AIR.defaultBlockState(),2);
                }
            }
        }
    }
}
