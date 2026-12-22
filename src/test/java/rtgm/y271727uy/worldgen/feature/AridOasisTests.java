package rtgm.y271727uy.worldgen.feature;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;

@GameTestHolder(RTGMod.MOD_ID + "_b")
@PrefixGameTestTemplate(false)
public final class AridOasisTests {
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void oasisRiverGates(GameTestHelper helper) {
        var chunk = new ChunkPos(0, 0);
        var zero = new Random() {
            @Override public int nextInt(int bound) { return 0; }
            @Override public float nextFloat() { return 0f; }
        };
        var dry = new RiverWorld(true);
        AridDecoration.oasis(dry, zero, chunk, false, 0f);
        helper.assertTrue(dry.changes.values().stream().anyMatch(s -> s.is(Blocks.ACACIA_LOG))
                        && dry.changes.values().stream().anyMatch(s -> s.is(Blocks.ACACIA_LEAVES)),
                "The acacia selector must still run on low banks outside the river gate");

        boolean cactus = false, cane = false;
        for (long seed = 0; seed < 160 && !(cactus && cane); seed++) {
            var below = new RiverWorld(false);
            var edge = new RiverWorld(false);
            AridDecoration.oasis(below, new Random(seed), chunk, true, Math.nextDown(0.7f));
            AridDecoration.oasis(edge, new Random(seed), chunk, true, 0.7f);
            helper.assertTrue(below.changes.isEmpty(), "Cactus or reeds ran below the source river gate");
            cactus |= edge.changes.values().stream().anyMatch(s -> s.is(Blocks.CACTUS));
            cane |= edge.changes.values().stream().anyMatch(s -> s.is(Blocks.SUGAR_CANE));
        }
        helper.assertTrue(cactus && cane, "Oasis cactus and reeds did not both reach the inclusive river gate");
        helper.succeed();
    }

    private static final class RiverWorld implements FeatureWorld {
        final boolean grass;
        final Map<BlockPos, BlockState> changes = new HashMap<>();

        RiverWorld(boolean grass) {
            this.grass = grass;
        }

        @Override public int surfaceY(int x, int z) { return 64; }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            BlockState moved = changes.get(pos);
            if (moved != null) return moved;
            if (pos.getY() > 64) return Blocks.AIR.defaultBlockState();
            if (pos.getY() < 64) return Blocks.DIRT.defaultBlockState();
            if (grass) return Blocks.GRASS_BLOCK.defaultBlockState();
            return (Math.floorMod(pos.getX(), 4) == 0 ? Blocks.WATER : Blocks.SAND).defaultBlockState();
        }

        @Override
        public boolean setBlockState(BlockPos pos, BlockState state, int flags) {
            changes.put(pos.immutable(), state);
            return true;
        }
    }
}
