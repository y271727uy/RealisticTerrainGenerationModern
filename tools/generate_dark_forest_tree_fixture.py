"""Run unmodified RTGC roofed-forest tree shapes against the shared legacy test world."""
import hashlib
import json
from pathlib import Path
import runpy
import shutil
import subprocess

ROOT = Path(__file__).resolve().parents[1]
palm = runpy.run_path(str(ROOT / 'tools/generate_palm_fixture.py'))
upstream = palm['UP']
source = ROOT / 'build/rtgc-dark-forest-oracle/src'
classes = ROOT / 'build/rtgc-dark-forest-oracle/classes'
tree_path = 'rtg/api/world/gen/feature/tree/rtg/'

def write(path, content):
    target = source / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(content, encoding='utf-8')

for path in palm['SRC'].rglob('*.java'):
    relative = path.relative_to(palm['SRC'])
    target = source / relative
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(path, target)

names = ['TreeRTGCeibaPentandra', 'TreeRTGRhizophoraMucronata', 'TreeRTGAcaciaBucheri']
paths = [tree_path + name + '.java' for name in names]
for path in paths:
    write(path, (upstream / path).read_text(encoding='utf-8'))

block_path = 'net/minecraft/init/Blocks.java'
blocks = (source / block_path).read_text(encoding='utf-8')
blocks = blocks.replace('birch_log', 'dark_oak_log').replace('birch_leaves', 'dark_oak_leaves')
write(block_path, blocks.rstrip()[:-1] + 'public static final Block LEAVES2=BIRCH_LEAVES;\n}')
write('rtg/api/util/RTGTreeData.java', 'package rtg.api.util; public class RTGTreeData {}')

base_path = tree_path + 'TreeRTG.java'
helpers = [
    '    protected boolean debugPlaceLogBlock(World world, BlockPos pos, IBlockState logBlock, int generateFlag, SkylightTracker tracker) {',
    '    protected boolean placeTrunkBlock(World world, BlockPos pos, int generateFlag, SkylightTracker tracker) {',
    '    protected boolean inAir(World world, BlockPos below) {',
    '    protected BlockPos dropToGround(World world, BlockPos pos) {',
]
base = (source / base_path).read_text(encoding='utf-8')
base = base.replace('public abstract int furthestLikelyExtension();', 'public int furthestLikelyExtension(){return 5;}')
base = base.replace(',Blocks.SAND.getDefaultState()', '')
write(base_path, base.rstrip()[:-1] + '''
protected boolean canGrowInWater;
protected int maxAllowedObstruction=4;
protected float lowestVariableTrunkProportion=.25f,trunkProportionVariability=.25f;
public float estimatedSize(){return 1;}
public void setMaxAllowedObstruction(int value){maxAllowedObstruction=value;}
''' + '\n'.join(palm['g']['method'](signature) for signature in helpers) + '\n}')

write('DarkForestTreeOracle.java', '''
import java.util.Random;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import rtg.api.world.gen.feature.tree.rtg.*;

public class DarkForestTreeOracle {
    public static void main(String[] args) throws Exception {
        for (long seed : new long[]{0,1,-1,123456789L})
        for (String shape : new String[]{"ceiba","mucronata","mountain","bucheri"})
        for (int size = 0; size < 2; size++)
        for (boolean bare : new boolean[]{false,true})
        for (int scenario = 0; scenario < 6; scenario++)
        for (int x : new int[]{-16,15}) {
            int trunk = (shape.equals("mountain") || shape.equals("bucheri") ? 3 : 2) + size;
            int crown = (shape.equals("mountain") ? 7 : shape.equals("bucheri") ? 3 : 5)
                + size * (shape.equals("mountain") || shape.equals("bucheri") ? 5 : 3);
            var tree = switch (shape) {
                case "ceiba" -> new TreeRTGCeibaPentandra();
                case "mucronata" -> new TreeRTGRhizophoraMucronata();
                case "mountain" -> new TreeRTGRhizophoraMucronata(3,4,13f,.32f,.1f);
                default -> new TreeRTGAcaciaBucheri();
            };
            int z = -1 - x;
            var world = new World(scenario,64,x,z);
            var random = new Random(seed);
            tree.setLogBlock(Blocks.LOG2.getDefaultState());
            tree.setLeavesBlock(Blocks.LEAVES2.getDefaultState());
            tree.setTrunkSize(trunk);
            tree.setCrownSize(crown);
            tree.setMaxAllowedObstruction(shape.equals("mountain") ? 4 : 6);
            tree.setNoLeaves(bare);
            int y = scenario == 3 ? 73 : 65;
            boolean result = tree.generate(world,random,new BlockPos(x,y,z));
            System.out.println(seed+"\t"+shape+"\t"+trunk+"\t"+crown+"\t"+bare
                +"\t"+scenario+"\t"+x+"\t"+y+"\t"+z+"\t"+result+"\t"+world.changed.size()
                +"\t"+world.digest()+"\t"+random.nextLong());
        }
    }
}
''')
classes.mkdir(parents=True, exist_ok=True)
subprocess.run(['javac', '-encoding', 'UTF-8', '-d', str(classes),
                *(str(path) for path in sorted(source.rglob('*.java')))], check=True)
result = subprocess.run(['java', '-Xmx768m', '-cp', str(classes), 'DarkForestTreeOracle'],
                        text=True, capture_output=True, check=True)
resources = ROOT / 'src/test/resources'
(resources / 'rtgc-dark-forest-tree-golden.tsv').write_text(
    '# Unmodified RTGC roofed-forest trees and skylight tracker.\n' + result.stdout, encoding='utf-8')
paths.extend([base_path, tree_path + 'SkylightTracker.java'])
(resources / 'rtgc-dark-forest-tree-source.json').write_text(json.dumps({
    path: hashlib.sha256((upstream / path).read_bytes()).hexdigest() for path in paths
}, indent=2) + '\n', encoding='utf-8')
print('Roofed-forest trees:', len(result.stdout.splitlines()), 'independent samples.')
