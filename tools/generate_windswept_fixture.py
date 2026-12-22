"""Run the original RTGC Austrian pine against the shared legacy test world."""
import hashlib
import json
from pathlib import Path
import runpy
import shutil
import subprocess

ROOT = Path(__file__).resolve().parents[1]
legacy = runpy.run_path(str(ROOT / 'tools/generate_dark_forest_tree_fixture.py'))
source = ROOT / 'build/rtgc-windswept-oracle/src'
classes = ROOT / 'build/rtgc-windswept-oracle/classes'
upstream = legacy['upstream']
tree_path = 'rtg/api/world/gen/feature/tree/rtg/'

def write(path, content):
    target = source / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(content, encoding='utf-8')

for path in legacy['source'].rglob('*.java'):
    target = source / path.relative_to(legacy['source'])
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(path, target)

pine = tree_path + 'TreeRTGPinusNigra.java'
write(pine, (upstream / pine).read_text(encoding='utf-8'))
base_path = tree_path + 'TreeRTG.java'
base = (source / base_path).read_text(encoding='utf-8')
write(base_path, base.rstrip()[:-1] + '''
public void buildTrunk(World world,Random rand,int x,int y,int z,SkylightTracker tracker){}
public void buildLeaves(World world,Random rand,int x,int y,int z,int size,SkylightTracker tracker){}
}
''')
block_path = 'net/minecraft/init/Blocks.java'
blocks = (source / block_path).read_text(encoding='utf-8')
write(block_path, blocks.replace('dark_oak_log', 'spruce_log').replace('dark_oak_leaves', 'spruce_leaves'))
write('WindsweptOracle.java', '''
import java.util.Random;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import rtg.api.world.gen.feature.tree.rtg.TreeRTGPinusNigra;

public class WindsweptOracle {
    public static void main(String[] args)throws Exception {
        rtg.RTGConfig.sand=true;
        for (long seed : new long[]{0,1,-1,123456789L})
        for (boolean spruce : new boolean[]{false,true})
        for (boolean bare : new boolean[]{false,true})
        for (int[] size : new int[][]{{10,18},{12,10},{16,12},{20,14}})
        for (int scenario=0; scenario<6; scenario++)
        for (int x : new int[]{-16,15}) {
            int z=-1-x;
            var world=new World(scenario,64,x,z);
            var random=new Random(seed);
            var pine=new TreeRTGPinusNigra();
            pine.setLogBlock((spruce?Blocks.LOG2:Blocks.LOG).getDefaultState());
            pine.setLeavesBlock((spruce?Blocks.LEAVES2:Blocks.LEAVES).getDefaultState());
            pine.setTrunkSize(size[0]);
            pine.setCrownSize(size[1]);
            pine.setNoLeaves(bare);
            boolean placed=pine.generate(world,random,new BlockPos(x,65,z));
            System.out.println(seed+"\t"+spruce+"\t"+bare+"\t"+size[0]+"\t"+size[1]+"\t"+scenario+"\t"+x+"\t"+
                placed+"\t"+world.changed.size()+"\t"+world.digest()+"\t"+random.nextLong());
        }
    }
}
''')
classes.mkdir(parents=True, exist_ok=True)
subprocess.run(['javac', '-encoding', 'UTF-8', '-d', str(classes),
                *(str(path) for path in sorted(source.rglob('*.java')))], check=True)
result = subprocess.run(['java', '-Xmx768m', '-cp', str(classes), 'WindsweptOracle'],
                        text=True, capture_output=True, check=True)
resources = ROOT / 'src/test/resources'
(resources / 'rtgc-windswept-golden.tsv').write_text(
    '# Unmodified RTGC Austrian pine and skylight tracker.\n' + result.stdout, encoding='utf-8')
paths = [pine, base_path, tree_path + 'SkylightTracker.java']
(resources / 'rtgc-windswept-source-sha256.json').write_text(json.dumps({
    path: hashlib.sha256((upstream / path).read_bytes()).hexdigest() for path in paths
}, indent=2) + '\n', encoding='utf-8')
print('Austrian pine:', len(result.stdout.splitlines()), 'independent samples.')
