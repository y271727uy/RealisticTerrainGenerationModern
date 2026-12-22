package rtgm.y271727uy.worldgen.terrain;

import rtgm.y271727uy.worldgen.VanillaPools;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.ClimateRidges;

@GameTestHolder(RTGMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class UndergroundRiverTests {
    @GameTest(template = "empty")
    public static void riverCrossSections(GameTestHelper helper) {
        helper.assertTrue(new UndergroundRiver.Section(58, 70, 70)
                .equals(UndergroundRiver.crossSection(110, 1f, 0f, 1f)), "Full tunnel section");
        helper.assertTrue(new UndergroundRiver.Section(40, 105, 131)
                .equals(UndergroundRiver.crossSection(131, 1f, 1f, 1f)), "Full chamber and skylight");
        helper.assertTrue(new UndergroundRiver.Section(43, 90, 95)
                .equals(UndergroundRiver.crossSection(100, 1f, 0.775f, 1f)), "Chamber roof and tapered skylight");
        helper.assertTrue(UndergroundRiver.crossSection(58, 1f, 0f, 1f) == null, "No unsupported surface water");
        helper.assertTrue(UndergroundRiver.crossSection(120, 0.01f, 0f, 0.1f) == null, "No one-block water seam");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void mountainRiverInGeneratedSurface(GameTestHelper helper) {
        if (VanillaPools.changed(helper)) return;
        var level = helper.getLevel();
        var state = level.getChunkSource().randomState();
        var noise = ((ClimateRidges) state.sampler().weirdness()).noise();
        // This junction sits under a mountain chain for the GameTest seed.
        var sample = new BlockPos(-7430, 62, 220);
        int x = sample.getX(), z = sample.getZ();
        var chunkPos = new ChunkPos(sample);
        var columns = noise.columns(x, z);
        var section = UndergroundRiver.sectionAt(noise.rivers(), columns, x, z);
        helper.assertTrue(new UndergroundRiver.Section(49, 84, 84).equals(section),
                "Test position no longer has the expected mountain river section");
        var chunk = level.getChunk(chunkPos.x, chunkPos.z, ChunkStatus.SURFACE, true);
        boolean alreadyDecorated = chunk.getStatus().isOrAfter(ChunkStatus.FEATURES);
        for (int y = section.floor(); y <= section.top(); y++) {
            var stateAtPos = chunk.getBlockState(sample.atY(y));
            helper.assertTrue(y <= 62 ? stateAtPos.is(Blocks.WATER) && stateAtPos.getFluidState().isSource()
                            : stateAtPos.isAir() || (alreadyDecorated && stateAtPos.is(BlockTags.CAVE_VINES)),
                    "Unexpected mountain river state at " + sample.atY(y) + ": " + stateAtPos);
        }

        var decorated = level.getChunk(chunkPos.x, chunkPos.z);
        int vines = 0;
        for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) {
            int blockX = chunkPos.getMinBlockX() + dx, blockZ = chunkPos.getMinBlockZ() + dz;
            var river = UndergroundRiver.sectionAt(noise.rivers(), columns, blockX, blockZ);
            if (river == null) continue;
            for (int y = UndergroundRiver.WATER_LEVEL + 1; y <= river.top(); y++) {
                var pos = new BlockPos(blockX, y, blockZ);
                var block = decorated.getBlockState(pos);
                if (!block.is(Blocks.CAVE_VINES) || block.getValue(GrowingPlantHeadBlock.AGE) != GrowingPlantHeadBlock.MAX_AGE
                        || block.getValue(CaveVines.BERRIES)) continue;
                helper.assertTrue(block.canSurvive(level, pos), "Unsupported cave vine tip at " + pos);
                var support = pos.above();
                while (decorated.getBlockState(support).is(Blocks.CAVE_VINES_PLANT)) support = support.above();
                helper.assertTrue(decorated.getBlockState(support).isFaceSturdy(level, support, Direction.DOWN),
                        "Hanging cave vine has no solid ceiling at " + pos);
                vines++;
            }
        }
        helper.assertTrue(vines > 0, "No mature hanging vines in the generated mountain river");
        helper.succeed();
    }
}
