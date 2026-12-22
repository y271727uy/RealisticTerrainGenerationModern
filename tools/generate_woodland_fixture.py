"""Execute the old woodland tree subclasses and selection rules against legacy world adapters."""
from pathlib import Path
import hashlib
import json
import runpy
import shutil
import subprocess

ROOT = Path(__file__).resolve().parents[1]
oracle = runpy.run_path(str(ROOT / 'tools/generate_variable_conifer_fixture.py'))
UP = oracle['UP']
SRC = ROOT / 'build/rtgc-woodland-oracle/src'
OUT = ROOT / 'build/rtgc-woodland-oracle/classes'
shutil.copytree(oracle['SRC'], SRC, dirs_exist_ok=True)


def write(name, text):
    file = SRC / name
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(text, encoding='utf-8')


def replace(name, old, new):
    text = (SRC / name).read_text(encoding='utf-8')
    assert old in text, name
    write(name, text.replace(old, new))


tree_package = 'rtg/api/world/gen/feature/tree/rtg/'
sources = [tree_package + name + '.java' for name in (
    'TreeRTGQuercusNigra', 'TreeRTGQuercusFalcata', 'TreeRTGBetulaNigra', 'TreeRTGBetulaPendula',
    'RTGTreeBranch', 'RTGBranch', 'BranchVector')]
sources += ['rtg/api/util/FractionalBlockPos.java']
sources += ['rtg/api/world/deco/' + name + '.java' for name in (
    'DecoVariableOak', 'DecoVariableBirch', 'DecoVariableSpruce')]
for name in sources:
    write(name, (UP / name).read_text(encoding='utf-8'))

write('rtg/api/util/Logger.java', '''package rtg.api.util;
public class Logger {public static void info(String f,Object... args){}}''')
write('net/minecraft/util/math/Vec3d.java', '''package net.minecraft.util.math;
public class Vec3d {public final double x,y,z;public Vec3d(double a,double b,double c){x=a;y=b;z=c;}}''')
pos = 'net/minecraft/util/math/BlockPos.java'
replace(pos, 'public int getX()', 'public BlockPos west(){return add(-1,0,0);} public BlockPos north(){return add(0,0,-1);} public int getX()')
replace(tree_package + 'TreeRTG.java', 'public void setCrownSize(int n){crownSize=n;}',
        'public TreeRTG setCrownSize(int n){crownSize=n;return this;}')
replace(tree_package + 'TreeRTG.java', 'public abstract int furthestLikelyExtension();', '''
public TreeRTG(){} public TreeRTG(TreeRTG t){}
protected boolean placeLeavesBlock(World w,BlockPos p,Random r,SkylightTracker t){return placeLeavesBlock(w,p,getLeaves(r),19,t);}
public abstract int furthestLikelyExtension();
''')
materials = tree_package + 'TreeMaterials.java'
replace(materials, 'public TreeMaterials spruce=new TreeMaterials(Blocks.LOG.getDefaultState(),Blocks.LEAVES.getDefaultState());',
        '''public TreeMaterials spruce=new TreeMaterials(Blocks.SPRUCE_LOG.getDefaultState(),Blocks.SPRUCE_LEAVES.getDefaultState());
public TreeMaterials oak=new TreeMaterials(Blocks.LOG.getDefaultState(),Blocks.LEAVES.getDefaultState());
public TreeMaterials birch=new TreeMaterials(Blocks.LOG2.getDefaultState(),Blocks.BIRCH_LEAVES.getDefaultState());''')
old_materials = (UP / materials).read_text(encoding='utf-8')
picker_start = old_materials.index('public final TreeMaterials forNoise(float noise)')
picker_end = old_materials.index('}', picker_start) + 1
replace(materials, 'public static class Picker {',
        'public static class Picker {\n' + old_materials[picker_start:picker_end])

write('rtg/api/world/deco/DecoVariableTree.java', '''package rtg.api.world.deco;
import java.util.Random;import net.minecraft.world.World;import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.feature.WorldGenTrees;import rtg.api.util.ChunkInfo;
import rtg.api.world.gen.feature.WorldGenShrubRTG;import rtg.api.world.gen.feature.tree.rtg.*;
public class DecoVariableTree {
protected TreeRTG tallTree,mediumTree,smallTree;
protected final TreeMaterials.Picker materialsPicker=new TreeMaterials.Picker();
protected TreeMaterials materials;
protected int tallTreeMinimumHeight=12,tallTreeMinimumVariability=9,mediumTreeMinimumHeight=9,
mediumTreeMinimumVariability=6,smallTreeMinimumHeight=6,smallTreeMinimumVariability=3,
vanillaTreeMinimumHeight=2,vanillaTreeMinimumVariability=2;
protected float heightNoiseVariability=2f,averageHeightSqrt=4.4f,localHeightSqrtVariability=.25f,saplingChance=.1f;
public void changeAverageHeightSqrt(float value){averageHeightSqrt+=value;}
public void changeHeightNoiseVariability(float value){heightNoiseVariability+=value;}
protected WorldGenTrees vanillaTree(){return new WorldGenTrees(false,4,materials.log,materials.leaves,false);}
''' + oracle['methods'] + '\n}')
write('WoodlandOracle.java', '''import java.util.Random;
import net.minecraft.world.World;import net.minecraft.util.math.BlockPos;
import rtg.api.util.ChunkInfo;import rtg.api.world.deco.*;import rtg.api.world.gen.feature.tree.rtg.TreeDensityLimiter;
public class WoodlandOracle {
public static void main(String[] args)throws Exception {
rtg.RTGConfig.sand=true;rtg.RTGConfig.below=true;
for(String kind:new String[]{"OAK","BIRCH","SPRUCE"})for(boolean oldGrowth:new boolean[]{false,true})
for(long seed:new long[]{0,1,2,-1,123456789L,Long.MIN_VALUE})for(float noise:new float[]{-1,-.5f,0,.5f,1})
for(int y:new int[]{64,90,120,160})for(float area:new float[]{.2f,2,5}) {
    World world=new World(0,y,-16,15);Random random=new Random(seed);
    TreeDensityLimiter budget=new TreeDensityLimiter(area);
    DecoVariableTree tree=switch(kind){case "OAK"->new DecoVariableOak();case "BIRCH"->new DecoVariableBirch();default->new DecoVariableSpruce();};
    if(oldGrowth){tree.changeAverageHeightSqrt(2f);tree.changeHeightNoiseVariability(-1f);}
    tree.doVariableGenerate(random,new ChunkInfo(world,noise),new BlockPos(-16,0,15),y,budget);
    System.out.println(String.join("\t",kind,Boolean.toString(oldGrowth),Long.toString(seed),Float.toString(noise),
        Integer.toString(y),Float.toString(area),Integer.toHexString(Float.floatToIntBits(budget.remaining())),
        Integer.toString(budget.treesSoFar),world.nativeCall,Integer.toString(world.changed.size()),world.digest(),Long.toString(random.nextLong())));
}
}}''')
oak_start = old_materials.index('return this.picker.forNoise(', old_materials.index('Chooser inOakForest'))
birch_start = old_materials.index('return this.picker.forNoise(', old_materials.index('Chooser inBirchForest'))
oak_return = old_materials[oak_start:old_materials.index(';', oak_start) + 1].replace('this.picker', 'picker')
birch_return = old_materials[birch_start:old_materials.index(';', birch_start) + 1].replace('this.picker', 'picker')
write('WoodlandChooserOracle.java', '''import java.util.Random;
import rtg.api.world.gen.feature.tree.rtg.TreeMaterials;
public class WoodlandChooserOracle {
static TreeMaterials choose(TreeMaterials.Picker picker,float rawNoise,Random rand,boolean birch){
  if(birch){''' + birch_return + '''}
  ''' + oak_return + '''
}
public static void main(String[] args){
var picker=new TreeMaterials.Picker();
for(int seed=0;seed<24;seed++)for(float raw:new float[]{-1,-.8f,-.25f,0,.25f,.8f,1})for(boolean birch:new boolean[]{false,true}){
  var rand=new Random(seed);
  TreeMaterials materials=choose(picker,raw,rand,birch);
  if(materials==picker.oak)materials=choose(picker,raw,rand,birch);
  String kind=materials==picker.oak?"OAK":materials==picker.birch?"BIRCH":"SPRUCE";
  System.out.println(seed+"\t"+raw+"\t"+birch+"\t"+kind+"\t"+rand.nextLong());
}
}}''')
OUT.mkdir(parents=True, exist_ok=True)
subprocess.run(['javac', '-encoding', 'UTF-8', '-d', str(OUT)] + [str(p) for p in SRC.rglob('*.java')], check=True)
result = subprocess.run(['java', '-Xmx768m', '-cp', str(OUT), 'WoodlandOracle'], capture_output=True, text=True, check=True)
(ROOT / 'src/test/resources/rtgc-woodland-golden.tsv').write_text(
    '# Original woodland subclasses and extracted variable tree methods.\n' + result.stdout, encoding='utf-8')
choice = subprocess.run(['java', '-cp', str(OUT), 'WoodlandChooserOracle'], capture_output=True, text=True, check=True)
(ROOT / 'src/test/resources/rtgc-woodland-materials-golden.tsv').write_text(
    '# Original woodland material noise formulas and oak redraw.\n' + choice.stdout, encoding='utf-8')
sources += ['rtg/api/world/deco/DecoVariableTree.java', 'rtg/api/world/deco/DecoVariableMaterialTree.java',
            tree_package + 'TreeRTG.java', tree_package + 'TreeMaterials.java']
(ROOT / 'src/test/resources/rtgc-woodland-source-sha256.json').write_text(
    json.dumps({p: hashlib.sha256((UP / p).read_bytes()).hexdigest() for p in sources}, indent=2) + '\n', encoding='utf-8')
print('Woodland:', len(result.stdout.splitlines()), 'geometry rows,', len(choice.stdout.splitlines()), 'material choices.')
