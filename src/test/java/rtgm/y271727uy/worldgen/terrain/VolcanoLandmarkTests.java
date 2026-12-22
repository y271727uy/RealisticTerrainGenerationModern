package rtgm.y271727uy.worldgen.terrain;

import rtgm.y271727uy.worldgen.VanillaPools;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.ClimateRidges;
import rtgm.y271727uy.worldgen.RtgBiomeSource;
import rtgm.y271727uy.worldgen.TerrainNoise;

@GameTestHolder(RTGMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VolcanoLandmarkTests {
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void volcanicRiverSuppression(GameTestHelper helper) {
        var noise = new TerrainNoise(123456789L);
        var rivers = noise.rivers();
        helper.assertTrue(rivers.rawStrength(-9269, -789) < 0f && rivers.strength(-9269, -789) == 0f,
                "The candidate's inner radius must block the river");
        helper.assertTrue(noise.columns(-9269, -789).volcano(-9269, -789) == null,
                "A suppressed river must still reject its overlapping volcanic site");
        float edge = rivers.strength(-9322, -789);
        helper.assertTrue(edge < 0f && edge > rivers.rawStrength(-9322, -789),
                "The outer ring must soften the river while retaining flow");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void volcanicCraterAndMagmaChamber(GameTestHelper helper) {
        if (VanillaPools.changed(helper)) return;
        var level = helper.getLevel();
        var sampler = level.getChunkSource().randomState().sampler();
        var noise = ((ClimateRidges) sampler.weirdness()).noise();

        // An eligible continental landmark for the GameTest seed 123456789.
        int x = 5318, z = 4670;
        var centre = new BlockPos(x, 127, z);
        var crater = noise.columns(x, z).volcano(x, z);
        helper.assertTrue(crater != null && crater.lavaY() == 127 && crater.ashDepth() == 6,
                "Expected the sampled volcanic crater");

        int rimX = x + 44;
        var rim = noise.columns(rimX, z).volcano(rimX, z);
        helper.assertTrue(rim != null && rim.height() > crater.height() + 32f && rim.ashDepth() >= 5,
                "Volcanic rim did not rise above the crater");
        helper.assertTrue(noise.columns(x + 170, z).volcano(x + 170, z) == null,
                "Volcanic cone extended beyond its footprint");

        var biome = level.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(
                QuartPos.fromBlock(x), QuartPos.fromBlock(144), QuartPos.fromBlock(z), sampler);
        helper.assertTrue(biome.is(RtgBiomeSource.VOLCANIC_ISLAND), "Crater has the wrong surface biome");

        var rimChunkPos = new ChunkPos(new BlockPos(rimX, 0, z));
        var rimChunk = level.getChunk(rimChunkPos.x, rimChunkPos.z, ChunkStatus.SURFACE, true);
        boolean ash = false, basalt = false;
        for (int y = (int) rim.height() - 14; y <= (int) rim.height() + 6; y++) {
            var block = rimChunk.getBlockState(new BlockPos(rimX, y, z));
            ash |= block.is(Blocks.BLACKSTONE);
            basalt |= block.is(Blocks.BASALT);
        }
        helper.assertTrue(ash && basalt, "Volcanic surface paint is missing");

        var centreChunk = new ChunkPos(centre);
        var surface = level.getChunk(centreChunk.x, centreChunk.z, ChunkStatus.SURFACE, true);
        helper.assertTrue(surface.getBlockState(centre).is(Blocks.LAVA)
                        && surface.getFluidState(centre).isSource(),
                "Volcanic pool did not reach its source lava level");
        // Sample the liner outside the vent so it can also be checked in previously finished chunks.
        var pool = centre.offset(16, 0, 0);
        var poolColumn = noise.columns(pool.getX(), z).volcano(pool.getX(), z);
        helper.assertTrue(poolColumn != null && poolColumn.lavaY() == crater.lavaY(), "Expected a pool column");
        var poolChunk = new ChunkPos(pool);
        var poolSurface = level.getChunk(poolChunk.x, poolChunk.z, ChunkStatus.SURFACE, true);
        int floor = poolColumn.lavaY();
        while (floor > poolSurface.getMinBuildHeight() && poolSurface.getBlockState(pool.atY(floor)).is(Blocks.LAVA)) {
            floor--;
        }
        helper.assertTrue(floor < poolColumn.lavaY() && poolSurface.getBlockState(pool.atY(floor)).is(Blocks.OBSIDIAN),
                "Crater floor is missing its obsidian liner at Y=" + floor);

        var finished = level.getChunk(centreChunk.x, centreChunk.z, ChunkStatus.CARVERS, true);
        helper.assertTrue(finished.getBlockState(centre.atY(18)).is(Blocks.LAVA), "Magma chamber is missing");
        helper.assertTrue(finished.getBlockState(centre.atY(6)).is(Blocks.OBSIDIAN), "Magma chamber shell is missing");
        helper.assertTrue(finished.getBlockState(centre.atY(70)).is(Blocks.LAVA), "Volcanic vent is missing");
        helper.assertTrue(finished.getBlockState(centre.offset(7, 70 - centre.getY(), 0)).is(Blocks.OBSIDIAN),
                "Volcanic vent shell is missing");
        var decorated = level.getChunk(centreChunk.x, centreChunk.z, ChunkStatus.FEATURES, true);
        helper.assertTrue(decorated.getBlockState(centre.atY(6)).is(Blocks.OBSIDIAN), "Decoration broke the magma shell");
        helper.succeed();
    }
}
