"""Execute extracted, unchanged variable-tree decision methods against original RTG trees.
The old vanilla small-tree delegate is a recorded boundary, tested separately in modern MC.
"""
from pathlib import Path
import runpy,shutil,subprocess,json,hashlib
ROOT=Path(__file__).resolve().parents[1];g=runpy.run_path(str(ROOT/'tools/generate_conifer_fixture.py'))
UP=g['UP'];SRC=ROOT/'build/rtgc-variable-oracle/src';OUT=ROOT/'build/rtgc-variable-oracle/classes'
for old in g['SRC'].rglob('*.java'):
    p=SRC/old.relative_to(g['SRC']);p.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(old,p)
def write(name,text):
    p=SRC/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text,encoding='utf-8')
source=(UP/'rtg/api/world/deco/DecoVariableTree.java').read_text(encoding='utf-8')
def method(sig):
    a=source.index(sig);b=source.index('{',a);n=1;e=b+1
    while n:
        if source[e]=='{':n+=1
        if source[e]=='}':n-=1
        e+=1
    return source[a:e]
signatures=['\tpublic void doVariableGenerate(', '\tpublic boolean doGenerate(World world,',
 '\tprivate boolean generateTallTree(', '\tprivate boolean generateMediumTree(', '\tprivate boolean generateSmallTree(']
methods='\n'.join(method(sig) for sig in signatures)
write('rtg/api/world/gen/feature/tree/rtg/TreeMaterials.java','''package rtg.api.world.gen.feature.tree.rtg;import net.minecraft.init.Blocks;import net.minecraft.block.state.IBlockState;
public class TreeMaterials {public final IBlockState log,leaves,branches;
public TreeMaterials(IBlockState l,IBlockState f){log=l;leaves=f;branches=l.withProperty(net.minecraft.block.BlockLog.LOG_AXIS,net.minecraft.block.BlockLog.EnumAxis.NONE);}
public static class Picker {public TreeMaterials spruce=new TreeMaterials(Blocks.LOG.getDefaultState(),Blocks.LEAVES.getDefaultState());}}''')
p=SRC/'net/minecraft/init/Blocks.java';s=p.read_text().replace('public class Blocks {','''public class Blocks {public static final Block SPRUCE_LOG=new Block("spruce_log",Material.OTHER),SPRUCE_LEAVES=new Block("spruce_leaves",Material.OTHER);''');p.write_text(s)
p=SRC/'net/minecraft/world/World.java';s=p.read_text().replace('public final TreeMap<String,IBlockState> changed', 'public String nativeCall="none";public final TreeMap<String,IBlockState> changed');p.write_text(s)
write('rtg/api/util/ChunkInfo.java','''package rtg.api.util;import net.minecraft.world.World;public record ChunkInfo(World world,float treeHeightNoiseValue){public ChunkInfo(int h){this(null,0f);}public int getHeight(int x,int z){return 64;}}''')
write('net/minecraft/world/gen/feature/WorldGenTrees.java','''package net.minecraft.world.gen.feature;import net.minecraft.world.World;import net.minecraft.util.math.BlockPos;import net.minecraft.block.state.IBlockState;
public class WorldGenTrees extends WorldGenerator {final IBlockState log;
public WorldGenTrees(boolean n,int h,IBlockState l,IBlockState f,boolean v){log=l;}
public boolean generate(World w,java.util.Random r,BlockPos p){w.nativeCall=p.key()+":"+log.getBlock().name;return true;}}''')
write('VariableOld.java','''import java.util.*;import net.minecraft.world.World;import net.minecraft.util.math.BlockPos;import net.minecraft.world.gen.feature.WorldGenTrees;
import rtg.api.util.ChunkInfo;import rtg.api.world.gen.feature.WorldGenShrubRTG;import rtg.api.world.gen.feature.tree.rtg.*;
public class VariableOld {
TreeRTG tallTree=new TreeRTGPinusPonderosa(),mediumTree=new TreeRTGPiceaSitchensis(),smallTree=new TreeRTGCupressusSempervirens();TreeMaterials materials;
int tallTreeMinimumHeight=12,tallTreeMinimumVariability=9,mediumTreeMinimumHeight=9,mediumTreeMinimumVariability=6,smallTreeMinimumHeight=6,smallTreeMinimumVariability=3,vanillaTreeMinimumHeight=2,vanillaTreeMinimumVariability=2;
float heightNoiseVariability=2f,averageHeightSqrt=4.4f,localHeightSqrtVariability=1f,saplingChance=.1f;
VariableOld(TreeMaterials m){materials=m;}WorldGenTrees vanillaTree(){return new WorldGenTrees(false,4,materials.log,materials.leaves,false);}
'''+methods+'\n}')
write('VariableOracle.java','''import java.util.*;import net.minecraft.world.World;import net.minecraft.init.Blocks;import net.minecraft.util.math.BlockPos;import rtg.api.world.gen.feature.tree.rtg.*;
public class VariableOracle {public static void main(String[] args)throws Exception {
for(boolean cold:new boolean[]{false,true})for(long seed:new long[]{0,1,2,-1,123456789L,Long.MIN_VALUE})for(float noise:new float[]{-3,-1,-.5f,0,.5f,1})for(int y:new int[]{64,90,120})for(float budget:new float[]{.2f,2,5})for(boolean spruce:new boolean[]{false,true}){
World w=new World(0,y,-16,15);Random r=new Random(seed);TreeDensityLimiter b=new TreeDensityLimiter(budget);rtg.RTGConfig.sand=true;rtg.RTGConfig.below=true;
VariableOld tree=new VariableOld(new TreeMaterials((spruce?Blocks.SPRUCE_LOG:Blocks.LOG).getDefaultState(),(spruce?Blocks.SPRUCE_LEAVES:Blocks.LEAVES).getDefaultState()));
if(cold){tree.averageHeightSqrt+=-1f;tree.heightNoiseVariability+=-0.5f;}
tree.doVariableGenerate(r,new rtg.api.util.ChunkInfo(w,noise),new BlockPos(-16,0,15),y,b);
System.out.println(seed+"\t"+noise+"\t"+y+"\t"+budget+"\t"+spruce+"\t"+Integer.toHexString(Float.floatToIntBits(b.remaining()))+"\t"+b.treesSoFar+"\t"+w.nativeCall+"\t"+w.changed.size()+"\t"+w.digest()+"\t"+r.nextLong()+"\t"+cold);
}}}''')
OUT.mkdir(parents=True,exist_ok=True)
subprocess.run(['javac','-encoding','UTF-8','-d',str(OUT)]+[str(p) for p in SRC.rglob('*.java')],check=True)
r=subprocess.run(['java','-Xmx768m','-cp',str(OUT),'VariableOracle'],check=True,capture_output=True,text=True)
(ROOT/'src/test/resources/rtgc-variable-conifer-golden.tsv').write_text('# Source selection/tree geometry with native fallback recorded at its boundary.\n'+r.stdout,encoding='utf-8')
paths=['rtg/api/world/deco/DecoVariableTree.java','rtg/api/world/deco/DecoVariableTaigaTree.java','rtg/api/world/deco/DecoVariableSpruce.java','rtg/api/world/gen/feature/tree/rtg/TreeMaterials.java','rtg/api/util/ChunkInfo.java']
paths+=['rtg/world/biome/realistic/vanilla/RealisticBiomeVanillaColdTaiga.java','rtg/api/world/deco/collection/trees/DecoCollectionTaigaTrees.java']
(ROOT/'src/test/resources/rtgc-variable-conifer-source-sha256.json').write_text(json.dumps({p:hashlib.sha256((UP/p).read_bytes()).hexdigest() for p in paths},indent=2)+'\n',encoding='utf-8')
print('Variable conifer oracle:',len(r.stdout.splitlines()),'independent samples.')
