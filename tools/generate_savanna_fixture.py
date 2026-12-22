"""Execute RTGC acacia shapes and its variable-tree decision methods."""
import hashlib
import json
from pathlib import Path
import runpy
import shutil
import subprocess

ROOT = Path(__file__).resolve().parents[1]
legacy = runpy.run_path(str(ROOT / 'tools/generate_variable_conifer_fixture.py'))
upstream = legacy['UP']
source = ROOT / 'build/rtgc-savanna-oracle/src'
classes = ROOT / 'build/rtgc-savanna-oracle/classes'
tree_path = 'rtg/api/world/gen/feature/tree/rtg/'

def write(path, content):
    target = source / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(content, encoding='utf-8')

for path in legacy['SRC'].rglob('*.java'):
    target = source / path.relative_to(legacy['SRC'])
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(path, target)

names = ['TreeRTGAcaciaAbyssinica', 'TreeRTGAcaciaAbyssinicaMega', 'TreeRTGAcaciaBucheri']
paths = [tree_path + name + '.java' for name in names]
for path in paths:
    write(path, (upstream / path).read_text(encoding='utf-8'))

block_path = 'net/minecraft/init/Blocks.java'
blocks = (source / block_path).read_text(encoding='utf-8')
blocks = blocks.replace('birch_log', 'acacia_log').replace('birch_leaves', 'acacia_leaves')
write(block_path, blocks.rstrip()[:-1] + 'public static final Block LEAVES2=BIRCH_LEAVES;\n}')
base_path = tree_path + 'TreeRTG.java'
base = (source / base_path).read_text(encoding='utf-8')
write(base_path, base.replace('protected float lowestVariableTrunkProportion=', 'protected int maxAllowedObstruction=4;\nprotected float lowestVariableTrunkProportion='))

variable_path = 'rtg/api/world/deco/DecoVariableAcacia.java'
variable = (upstream / variable_path).read_text(encoding='utf-8')
constructor = variable.split('public DecoVariableAcacia() {', 1)[1].split('}', 1)[0]
constructor = constructor.replace('this.materialsPicker.acacia', 'acacia')
write('AcaciaOld.java', '''
import net.minecraft.init.Blocks;
import net.minecraft.world.gen.feature.WorldGenTrees;
import rtg.api.world.gen.feature.tree.rtg.*;

public class AcaciaOld extends VariableOld {
    private static final TreeMaterials acacia=new TreeMaterials(Blocks.LOG2.getDefaultState(),Blocks.LEAVES2.getDefaultState());
    AcaciaOld(){
        super(acacia);
''' + constructor + '''
    }
    @Override WorldGenTrees vanillaTree(){
        // The official savanna fallback has its own bytecode fixture.
        return new WorldGenTrees(false,4,materials.log,materials.leaves,false);
    }
}
''')
write('AcaciaOracle.java', '''
import java.util.Random;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import rtg.api.util.ChunkInfo;
import rtg.api.world.gen.feature.tree.rtg.*;

public class AcaciaOracle {
    public static void main(String[] args)throws Exception{
        rtg.RTGConfig.sand=true;
        rtg.RTGConfig.below=true;
        if(args.length>0){shapes();return;}
        for(long seed:new long[]{0,1,-1,123456789L,Long.MIN_VALUE})
        for(float noise:new float[]{-3.5f,-1,-.5f,0,.5f,1,2})
        for(int y:new int[]{64,90,120,190}) for(float area:new float[]{.2f,.4f,1f,4f}) {
            var world=new World(0,y-1,-16,15);
            var random=new Random(seed);
            var budget=new TreeDensityLimiter(area);
            new AcaciaOld().doVariableGenerate(random,new ChunkInfo(world,noise),new BlockPos(-16,0,15),y,budget);
            if(!world.nativeCall.equals("none"))continue;
            System.out.println(seed+"\t"+noise+"\t"+y+"\t"+area+"\t"+
                Integer.toHexString(Float.floatToIntBits(budget.remaining()))+"\t"+budget.treesSoFar+"\t"+
                world.changed.size()+"\t"+world.digest()+"\t"+random.nextLong());
        }
    }
    private static void shapes()throws Exception{
        for(long seed:new long[]{0,1,-1,123456789L}) for(boolean mega:new boolean[]{false,true})
        for(int height:new int[]{10,15,24}) for(boolean bare:new boolean[]{false,true})
        for(int scenario=0;scenario<6;scenario++) for(int x:new int[]{-16,15}) {
            int z=-1-x;
            var world=new World(scenario,64,x,z);
            var random=new Random(seed);
            TreeRTG tree=mega?new TreeRTGAcaciaAbyssinicaMega():new TreeRTGAcaciaAbyssinica();
            tree.setTreeSize(height,random);
            tree.setNoLeaves(bare);
            boolean placed=tree.generate(world,random,new BlockPos(x,65,z));
            System.out.println(seed+"\t"+mega+"\t"+height+"\t"+bare+"\t"+scenario+"\t"+x+"\t"+
                tree.getTrunkSize()+"\t"+tree.getCrownSize()+"\t"+placed+"\t"+world.changed.size()+"\t"+
                world.digest()+"\t"+random.nextLong());
        }
    }
}
''')
classes.mkdir(parents=True, exist_ok=True)
subprocess.run(['javac', '-encoding', 'UTF-8', '-d', str(classes),
                *(str(path) for path in sorted(source.rglob('*.java')))], check=True)
resources = ROOT / 'src/test/resources'
for name, args, header in [
    ('variable-acacia', [], 'Source variable acacia height, tree selection and budget after density scaling.'),
    ('abyssinica', ['shapes'], 'Unmodified RTGC flat-top acacias and skylight tracker.'),
]:
    result = subprocess.run(['java', '-Xmx768m', '-cp', str(classes), 'AcaciaOracle', *args],
                            text=True, capture_output=True, check=True)
    (resources / f'rtgc-{name}-golden.tsv').write_text('# ' + header + '\n' + result.stdout, encoding='utf-8')
    print(name + ':', len(result.stdout.splitlines()), 'independent samples.')
paths += [base_path, tree_path + 'SkylightTracker.java', tree_path + 'TreeDensityLimiter.java',
          'rtg/api/world/deco/DecoVariableTree.java', variable_path]
(resources / 'rtgc-savanna-source-sha256.json').write_text(json.dumps({
    path: hashlib.sha256((upstream / path).read_bytes()).hexdigest() for path in paths
}, indent=2) + '\n', encoding='utf-8')
