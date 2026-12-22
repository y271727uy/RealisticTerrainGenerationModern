package rtgm.y271727uy.worldgen.feature.tree;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import rtgm.y271727uy.RTGMod;
import rtgm.y271727uy.worldgen.feature.FeatureWorld;

/** Block-for-block comparison with the original generators in tools/generate_bop_tree_fixture.py. */
@GameTestHolder(RTGMod.MOD_ID + "_b")
@PrefixGameTestTemplate(false)
public final class BopTreeShapeTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void upstreamBopTreeParity(GameTestHelper helper) throws Exception {
        int count = 0;
        var failures = new TreeMap<String, Integer>();
        String first = null;
        try (var input = BopTreeShapeTests.class.getResourceAsStream("/rtgc-bop-tree-golden.tsv")) {
            for (String line : new String(input.readAllBytes(), StandardCharsets.UTF_8).lines().toList()) {
                if (line.startsWith("#")) continue;
                String[] row = line.split("\t");
                var random = new Random(Long.parseLong(row[0]));
                int x = Integer.parseInt(row[4]), z = Integer.parseInt(row[5]);
                var world = new OracleWorld(Integer.parseInt(row[3]), x, z);
                TreeRTG tree = shape(row[1]);
                TreeWood.OAK.applyTo(tree);
                tree.setTreeSize(Integer.parseInt(row[2]), random);
                boolean result = tree.generate(world, random, new BlockPos(x, 65 + Integer.parseInt(row[6]), z));
                String actual = tree.getTrunkSize() + "\t" + tree.getCrownSize() + "\t"
                        + Integer.toHexString(Float.floatToIntBits(tree.estimatedSize())) + "\t" + tree.furthestLikelyExtension()
                        + "\t" + result + "\t" + world.changed.size() + "\t" + digest(world.changed) + "\t" + random.nextLong();
                String expected = line.substring(line.indexOf(row[7], String.join("\t", java.util.Arrays.copyOf(row, 7)).length()));
                if (!actual.equals(expected)) {
                    failures.merge(row[1], 1, Integer::sum);
                    if (first == null) first = line + " -> " + actual;
                }
                count++;
            }
        }
        helper.assertTrue(failures.isEmpty(), "Tree shapes differ " + failures + ", first " + first);
        helper.assertTrue(count == 2784, "Incomplete tree fixture: " + count);
        helper.succeed();
    }

    private static TreeRTG shape(String kind) {
        return switch (kind) {
            case "fir" -> new MediumFirTree();
            case "redwood" -> new MediumFirTree(0.2f);
            case "jacaranda" -> new JacarandaTree();
            case "eucalyptus" -> new MediumEucalyptusTree();
            case "mahogany" -> new MahoganyTree();
            case "himalayan_birch" -> new HimalayanBirchTree();
            default -> throw new IllegalArgumentException(kind);
        };
    }

    private static String digest(Map<String, BlockState> states) throws Exception {
        var text = new StringBuilder();
        states.forEach((key, state) -> text.append(key).append('=').append(state.is(Blocks.OAK_WOOD) ? "oak_log:none"
                : BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath() + (state.is(Blocks.OAK_LOG) ? ":y" : "")).append(';'));
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.toString().getBytes(StandardCharsets.UTF_8)));
    }

    /** The oracle's scenarios: open ground, low and high ceilings, an old tree, sand and stone. */
    private static final class OracleWorld implements FeatureWorld {
        private static final int GROUND = 64;
        private final TreeMap<String, BlockState> changed = new TreeMap<>();
        private final int scenario, x, z;

        private OracleWorld(int scenario, int x, int z) {
            this.scenario = scenario;
            this.x = x;
            this.z = z;
        }

        @Override public BlockState getBlockState(BlockPos pos) {
            var state = changed.get(key(pos));
            return state != null ? state : base(pos).defaultBlockState();
        }

        private net.minecraft.world.level.block.Block base(BlockPos pos) {
            int dx = Math.abs(pos.getX() - x), dz = Math.abs(pos.getZ() - z), y = pos.getY();
            if ((scenario == 1 && y == GROUND + 4 || scenario == 2 && y == GROUND + 8) && dx <= 2 && dz <= 2) return Blocks.STONE;
            if (scenario == 3 && dx == 0 && dz == 0 && y > GROUND && y <= GROUND + 8) return Blocks.OAK_LOG;
            if (scenario == 3 && y == GROUND + 8 && dx <= 4 && dz <= 4) return Blocks.OAK_LEAVES;
            if (y > GROUND) return Blocks.AIR;
            return scenario == 4 ? Blocks.SAND : scenario == 5 ? Blocks.STONE : y == GROUND ? Blocks.GRASS_BLOCK : Blocks.DIRT;
        }

        @Override public boolean setBlockState(BlockPos pos, BlockState state, int flags) {
            changed.put(key(pos), state);
            return true;
        }

        private static String key(BlockPos pos) { return pos.getX() + "," + pos.getY() + "," + pos.getZ(); }
        @Override public int surfaceY(int x, int z) { return GROUND; }
        @Override public int minY() { return 0; }
        @Override public int maxY() { return 256; }
    }
}
