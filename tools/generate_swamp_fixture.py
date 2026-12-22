"""Run the original RTGC swamp willow and pochote against the shared tree test world."""
import hashlib
import json
from pathlib import Path
import runpy
import shutil
import subprocess

ROOT = Path(__file__).resolve().parents[1]
legacy = runpy.run_path(str(ROOT / 'tools/generate_dark_forest_tree_fixture.py'))
source = ROOT / 'build/rtgc-swamp-oracle/src'
classes = ROOT / 'build/rtgc-swamp-oracle/classes'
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

paths = [tree_path + name + '.java' for name in ('TreeRTGSalixMyrtilloides', 'TreeRTGCeibaRosea')]
for path in paths:
    write(path, (upstream / path).read_text(encoding='utf-8'))

base_path = tree_path + 'TreeRTG.java'
base = (source / base_path).read_text(encoding='utf-8')
base = base.replace('public void setLogBlock(IBlockState s){logBlock=s;branchBlock=s;}public void setLeavesBlock(IBlockState s){leavesBlock=s;}',
                    'public TreeRTG setLogBlock(IBlockState s){logBlock=s;return this;}public TreeRTG setLeavesBlock(IBlockState s){leavesBlock=s;return this;}')
base = base.replace('branchBlock=logBlock;', 'branchBlock=logBlock.withProperty(BlockLog.LOG_AXIS,BlockLog.EnumAxis.NONE);')
write(base_path, base)
write('SwampOracle.java', '''
import java.util.Random;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import rtg.api.world.gen.feature.tree.rtg.*;

public class SwampOracle {
    public static void main(String[] args)throws Exception {
        rtg.RTGConfig.sand=true;
        for(long seed:new long[]{0,1,-1,123456789L})
        for(boolean willow:new boolean[]{false,true}) for(boolean bare:new boolean[]{false,true})
        for(int top:new int[]{58,60,64}) for(int scenario=0;scenario<6;scenario++)
        for(int x:new int[]{-16,15}) {
            int z=-1-x;
            var world=new World(scenario,top,x,z);
            var random=new Random(seed);
            TreeRTG tree=willow?new TreeRTGSalixMyrtilloides():new TreeRTGCeibaRosea();
            tree.setTrunkSize(4);
            tree.setCrownSize(9);
            tree.setNoLeaves(bare);
            int y=top+(scenario==3?9:1);
            boolean placed=tree.generate(world,random,new BlockPos(x,y,z));
            System.out.println(seed+"\t"+willow+"\t"+bare+"\t"+top+"\t"+scenario+"\t"+x+"\t"+
                y+"\t"+placed+"\t"+world.changed.size()+"\t"+world.digest()+"\t"+random.nextLong());
        }
    }
}
''')
classes.mkdir(parents=True, exist_ok=True)
subprocess.run(['javac', '-encoding', 'UTF-8', '-d', str(classes),
                *(str(path) for path in sorted(source.rglob('*.java')))], check=True)
result = subprocess.run(['java', '-Xmx768m', '-cp', str(classes), 'SwampOracle'],
                        text=True, capture_output=True, check=True)
resources = ROOT / 'src/test/resources'
(resources / 'rtgc-swamp-golden.tsv').write_text(
    '# Unmodified RTGC swamp willow, pochote and skylight tracker.\n' + result.stdout, encoding='utf-8')
paths += [base_path, tree_path + 'SkylightTracker.java']
(resources / 'rtgc-swamp-source-sha256.json').write_text(json.dumps({
    path: hashlib.sha256((upstream / path).read_bytes()).hexdigest() for path in paths
}, indent=2) + '\n', encoding='utf-8')
print('Swamp trees:', len(result.stdout.splitlines()), 'independent samples.')
