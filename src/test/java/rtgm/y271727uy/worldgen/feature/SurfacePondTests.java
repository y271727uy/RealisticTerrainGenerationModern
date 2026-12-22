package rtgm.y271727uy.worldgen.feature;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.TreePortTests;

@GameTestHolder(RTGMod.MOD_ID + "_b")
@PrefixGameTestTemplate(false)
public final class SurfacePondTests {
    @GameTest(template = "empty")
    public static void undergroundBasinAndLavaLiner(GameTestHelper helper) {
        var chunk = new ChunkPos(-5, 8);
        var center = chunk.getWorldPosition().offset(20, 24, 20);
        var start = center.offset(-8, -4, -8);
        var end = start.offset(15, 7, 15);
        for (var liquid : new Block[]{Blocks.WATER, Blocks.LAVA}) {
            var world = new GenerationFeatureWorld(TreePortTests.flatRegion(helper, chunk, 30));
            for (var pos : BlockPos.betweenClosed(start, end)) world.setBlockState(pos, Blocks.DEEPSLATE.defaultBlockState(), 2);
            helper.assertTrue(UndergroundLake.place(world, new Random(1234), center, liquid.defaultBlockState()),
                    "The underground basin should carve a sealed rock volume");
            long pool = BlockPos.betweenClosedStream(start.offset(0, 3, 0), end.atY(center.getY() - 1))
                    .filter(pos -> world.getBlockState(pos).is(liquid) && world.getBlockState(pos.above()).isAir()).count();
            helper.assertTrue(pool >= 10, "Expected a flat fluid surface with an air pocket above");
            helper.assertTrue(BlockPos.betweenClosedStream(start, end)
                            .anyMatch(pos -> world.getBlockState(pos).is(Blocks.STONE)) == (liquid == Blocks.LAVA),
                    "Only a lava lake should line the basin with stone");
            helper.assertTrue(BlockPos.betweenClosedStream(start.atY(30), end.atY(30))
                            .allMatch(pos -> world.getBlockState(pos).is(Blocks.GRASS_BLOCK)),
                    "An underground basin should leave the surface intact");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void naturallyGeneratedUndergroundLakes(GameTestHelper helper) {
        helper.assertTrue(hasNaturalLake(helper, new BlockPos(-16246, 51, 8218), Blocks.WATER),
                "Expected a naturally generated underground water lake");
        // These positions pass the lava draw. The surrounding rock still determines whether each lake fits.
        var lavaSites = new BlockPos[]{new BlockPos(-9400, 47, 12037), new BlockPos(-9300, 26, 11641),
                new BlockPos(-9233, 34, 11931), new BlockPos(-9089, 31, 11829), new BlockPos(-8930, 49, 11806)};
        boolean lava = false;
        for (var site : lavaSites) {
            if (hasNaturalLake(helper, site, Blocks.LAVA)) {
                lava = true;
                break;
            }
        }
        helper.assertTrue(lava, "Expected a naturally generated underground lava lake");
        helper.succeed();
    }

    private static boolean hasNaturalLake(GameTestHelper helper, BlockPos center, Block liquid) {
        var level = helper.getLevel();
        int count = 0;
        for (int dx = -7; dx <= 6; dx++) {
            for (int dz = -7; dz <= 6; dz++) {
                var pos = center.offset(dx, -1, dz);
                var chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.FEATURES, true);
                if (chunk.getBlockState(pos).is(liquid) && chunk.getBlockState(pos.above()).isAir()) count++;
            }
        }
        return count >= 10;
    }

    @GameTest(template = "empty")
    public static void undergroundLakeLeavesAquiferIntact(GameTestHelper helper) {
        var chunk = new ChunkPos(10, -8);
        var world = new GenerationFeatureWorld(TreePortTests.flatRegion(helper, chunk, 30));
        var center = chunk.getWorldPosition().offset(20, 24, 20);
        var start = center.offset(-8, -4, -8);
        var end = start.offset(15, 7, 15);
        for (var pos : BlockPos.betweenClosed(start, end)) {
            var block = pos.getY() == center.getY() ? Blocks.WATER : Blocks.STONE;
            world.setBlockState(pos, block.defaultBlockState(), 2);
        }
        helper.assertTrue(!UndergroundLake.place(world, new Random(1234), center, Blocks.LAVA.defaultBlockState()),
                "A lava basin should not break into an existing aquifer");
        helper.assertTrue(BlockPos.betweenClosedStream(start.atY(center.getY()), end.atY(center.getY()))
                        .allMatch(pos -> world.getBlockState(pos).is(Blocks.WATER)),
                "A rejected basin should leave the aquifer intact");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void naturallyGeneratedSurfacePond(GameTestHelper helper) {
        var level = helper.getLevel();
        // Both positions pass the source's chance draw in the test world's seed.
        for (var center : new BlockPos[]{new BlockPos(-16277, 69, 8146), new BlockPos(-9552, 68, 12028)}) {
            var low = center.offset(-7, -3, -7);
            var high = center.offset(6, 3, 6);
            for (int z = low.getZ() >> 4; z <= high.getZ() >> 4; z++) {
                for (int x = low.getX() >> 4; x <= high.getX() >> 4; x++) {
                    level.getChunk(x, z, ChunkStatus.FEATURES, true);
                }
            }
            for (int y = low.getY(); y <= high.getY(); y++) {
                long water = BlockPos.betweenClosedStream(low.atY(y), high.atY(y))
                        .filter(pos -> level.getChunk(pos).getBlockState(pos).is(Blocks.WATER)
                                && level.getChunk(pos).getBlockState(pos.above()).isAir()).count();
                if (water >= 10) {
                    helper.succeed();
                    return;
                }
            }
        }
        helper.fail("Expected an exposed pond above sea level in naturally generated land");
    }

    @GameTest(template = "empty")
    public static void pondWaterlineAndChunkEdge(GameTestHelper helper) {
        var chunk = new ChunkPos(4, -5);
        var region = TreePortTests.flatRegion(helper, chunk, 64);
        var world = new GenerationFeatureWorld(region);
        var center = chunk.getWorldPosition().offset(22, 90, 22);
        helper.assertTrue(SurfacePond.place(world, new Random(1234), center, pos -> Blocks.GRASS_BLOCK.defaultBlockState()),
                "A level bank with a solid floor should retain the pond");
        var start = center.offset(-8, -26, -8);
        var end = start.offset(15, 0, 15);
        long wet = BlockPos.betweenClosedStream(start, end).filter(pos -> world.getBlockState(pos).is(Blocks.WATER)).count();
        helper.assertTrue(wet >= 10 && wet < 196, "Unexpected area at the shoreline");
        helper.assertTrue(BlockPos.betweenClosedStream(start, end)
                        .anyMatch(pos -> pos.getX() > chunk.getMaxBlockX() && world.getBlockState(pos).is(Blocks.WATER)),
                "The basin should continue across the chunk edge");
        helper.assertTrue(BlockPos.betweenClosedStream(start.above(), end.above())
                        .noneMatch(pos -> world.getBlockState(pos).is(Blocks.WATER)),
                "Water rose above the lowest shore");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pondRejectsLeakingBasin(GameTestHelper helper) {
        var chunk = new ChunkPos(-3, 6);
        var region = TreePortTests.flatRegion(helper, chunk, 64);
        var world = new GenerationFeatureWorld(region);
        var center = chunk.getWorldPosition().offset(20, 90, 20);
        var start = center.offset(-8, -28, -8);
        var end = start.offset(15, 0, 15);
        for (var pos : BlockPos.betweenClosed(start, end)) world.setBlockState(pos, Blocks.AIR.defaultBlockState(), 2);
        helper.assertTrue(!SurfacePond.place(world, new Random(1234), center, pos -> Blocks.GRASS_BLOCK.defaultBlockState()),
                "A leaking boundary should reject the pond");
        helper.assertTrue(BlockPos.betweenClosedStream(start.above(2), end.above(2))
                        .allMatch(pos -> world.getBlockState(pos).is(Blocks.GRASS_BLOCK)),
                "A rejected pond changed the unbroken surface");
        helper.succeed();
    }
}
