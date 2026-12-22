package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import rtgm.y271727uy.worldgen.TerrainAccess;
import rtgm.y271727uy.worldgen.terrain.UndergroundRiver;

/** The RTGC hanging vine pass after biome decoration. */
public final class RiverCaveVines {
    private static final int MIN_Y = UndergroundRiver.WATER_LEVEL + 1;
    private static final int MAX_Y = 115;

    private RiverCaveVines() {}

    public static void decorate(WorldGenLevel level, ChunkPos chunk) {
        var noise = TerrainAccess.of(level.getLevel().getChunkSource().randomState());
        if (noise == null) return;
        var rivers = noise.rivers();
        int originX = chunk.getMinBlockX(), originZ = chunk.getMinBlockZ();
        var columns = noise.columns(originX, originZ);
        var random = new Random(DecorationLayout.chunkSeed(noise.seed(), chunk.x, chunk.z));
        var pos = new BlockPos.MutableBlockPos();
        var above = new BlockPos.MutableBlockPos();
        for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) {
            int x = originX + dx, z = originZ + dz;
            // Rebuild the deterministic carve mask when FEATURES resumes from a saved SURFACE chunk.
            if (UndergroundRiver.sectionAt(rivers, columns, x, z) == null) continue;
            float junction = rivers.junctionStrength(x, z);
            float chance = junction > 0f ? 0.42f * junction : 0.06f * rivers.tunnelStrength(x, z);
            if (random.nextFloat() >= chance) continue;
            int top = Math.min(MAX_Y, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1);
            for (int y = top; y >= MIN_Y; y--) {
                pos.set(x, y, z);
                if (!level.getBlockState(pos).isAir()) continue;
                above.set(x, y + 1, z);
                if (!level.getBlockState(above).isFaceSturdy(level, above, Direction.DOWN)) continue;
                hang(level, random, pos);
                break;
            }
        }
    }

    private static void hang(WorldGenLevel level, Random random, BlockPos start) {
        int targetY = start.getY() - random.nextInt(start.getY() - MIN_Y + 1);
        var cursor = start.mutable();
        int tailY = start.getY();
        while (tailY > targetY && level.getBlockState(cursor.setY(tailY - 1)).isAir()) tailY--;

        var stem = Blocks.CAVE_VINES_PLANT.defaultBlockState();
        // Native cave vines support vertical chains. A mature tip preserves the sampled length.
        var tip = Blocks.CAVE_VINES.defaultBlockState().setValue(GrowingPlantHeadBlock.AGE,
                GrowingPlantHeadBlock.MAX_AGE);
        for (int y = start.getY(); y >= tailY; y--) {
            level.setBlock(cursor.setY(y), y == tailY ? tip : stem, Block.UPDATE_CLIENTS);
        }
    }
}
