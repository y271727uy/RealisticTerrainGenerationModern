"""Execute the original RTGC IceSpikeRTG against the shared legacy test world."""
import hashlib
import json
from pathlib import Path
import runpy
import shutil
import subprocess

ROOT = Path(__file__).resolve().parents[1]
legacy = runpy.run_path(str(ROOT / 'tools/generate_dark_forest_tree_fixture.py'))
upstream = legacy['upstream']
source = ROOT / 'build/rtgc-ice-spike-oracle/src'
classes = ROOT / 'build/rtgc-ice-spike-oracle/classes'
tree_path = 'rtg/api/world/gen/feature/tree/rtg/'

def write(path, content):
    target = source / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(content, encoding='utf-8')

def read(path):
    return (source / path).read_text(encoding='utf-8')

for path in legacy['source'].rglob('*.java'):
    target = source / path.relative_to(legacy['source'])
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(path, target)

shape = tree_path + 'IceSpikeRTG.java'
write(shape, (upstream / shape).read_text(encoding='utf-8'))
base_path = tree_path + 'TreeRTG.java'
base = read(base_path).replace('Blocks.DIRT.getDefaultState());',
                               'Blocks.DIRT.getDefaultState(),Blocks.SNOW.getDefaultState());', 1)
base = base.replace('!name.equals("stone")', '!name.equals("stone")&&!name.equals("packed_ice")')
write(base_path, base.rstrip()[:-1] + '''
public void buildBranch(World world,Random rand,int x,int y,int z,int dx,int dz,int length,int leafSize,SkylightTracker tracker){}
public void buildLeaves(World world,int x,int y,int z,SkylightTracker tracker){}
}
''')
blocks_path = 'net/minecraft/init/Blocks.java'
write(blocks_path, read(blocks_path).rstrip()[:-1] + '''
public static final Block PACKED_ICE=new Block("packed_ice",Material.OTHER),
    SNOW=new Block("snow_block",Material.OTHER);
}
''')
block_path = 'net/minecraft/block/Block.java'
write(block_path, read(block_path).replace('b.name.equals("stone");',
    'b.name.equals("stone")||b.name.equals("snow_block")||b.name.equals("packed_ice");'))
world_path = 'net/minecraft/world/World.java'
write(world_path, read(world_path).replace('if(p.y()>height)', '''
if(scenario==7&&p.y()==height)return Blocks.SNOW.getDefaultState();
if(scenario==8&&p.y()==height+4&&dx<=2&&dz<=2)return Blocks.PACKED_ICE.getDefaultState();
if(p.y()>height)'''))

write('IceSpikeOracle.java', '''
import java.util.Random;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import rtg.api.world.gen.feature.tree.rtg.IceSpikeRTG;

public class IceSpikeOracle {
    public static void main(String[] args) throws Exception {
        for (long seed : new long[]{0,1,-1,123456789L})
        for (int crown : new int[]{5,8,11,13,18})
        for (int scenario : new int[]{0,1,2,3,4,5,7,8})
        for (int x : new int[]{-16,15}) {
            int z = -1 - x;
            var world = new World(scenario,64,x,z);
            var random = new Random(seed);
            var spike = new IceSpikeRTG();
            spike.setCrownSize(crown);
            boolean placed = spike.generate(world,random,new BlockPos(x,65,z));
            System.out.println(seed+"\t"+crown+"\t"+scenario+"\t"+x+"\t"+placed+"\t"
                +world.changed.size()+"\t"+world.digest()+"\t"+random.nextLong());
        }
    }
}
''')
classes.mkdir(parents=True, exist_ok=True)
subprocess.run(['javac', '-encoding', 'UTF-8', '-d', str(classes),
                *(str(path) for path in sorted(source.rglob('*.java')))], check=True)
result = subprocess.run(['java', '-cp', str(classes), 'IceSpikeOracle'],
                        text=True, capture_output=True, check=True)
resources = ROOT / 'src/test/resources'
(resources / 'rtgc-ice-spike-golden.tsv').write_text(
    '# Unmodified RTGC IceSpikeRTG and skylight tracker. Ground follows DecoCollectionIceTrees.\n'
    + result.stdout, encoding='utf-8')
paths = [shape, base_path, tree_path + 'SkylightTracker.java',
         'rtg/api/world/deco/collection/DecoCollectionIceTrees.java']
(resources / 'rtgc-ice-spike-source-sha256.json').write_text(json.dumps({
    path: hashlib.sha256((upstream / path).read_bytes()).hexdigest() for path in paths
}, indent=2) + '\n', encoding='utf-8')
print('IceSpikeRTG:', len(result.stdout.splitlines()), 'independent samples.')
