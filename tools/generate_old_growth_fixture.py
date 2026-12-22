"""Evaluate the original Mega Taiga collection and random split with the source tree geometry."""
import hashlib
import json
from pathlib import Path
import runpy
import shutil
import subprocess

ROOT = Path(__file__).resolve().parents[1]
conifer = runpy.run_path(str(ROOT / 'tools/generate_conifer_fixture.py'))
UP = conifer['UP']
SRC = ROOT / 'build/rtgc-old-growth-oracle/src'
OUT = ROOT / 'build/rtgc-old-growth-oracle/classes'
shutil.copytree(conifer['SRC'], SRC, dirs_exist_ok=True)


def write(name, text):
    file = SRC / name
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(text, encoding='utf-8')


def replace(name, old, new):
    file = SRC / name
    text = file.read_text(encoding='utf-8')
    assert old in text, (name, old)
    write(name, text.replace(old, new))


paths = [
    'rtg/api/world/deco/collection/DecoCollectionMegaTaiga.java',
    'rtg/api/world/deco/helper/DecoHelperRandomSplit.java',
    'rtg/api/world/deco/DecoTree.java',
    'rtg/world/biome/realistic/vanilla/RealisticBiomeVanillaMegaTaiga.java',
    'rtg/world/biome/realistic/vanilla/RealisticBiomeVanillaMegaSpruceTaiga.java',
]
for name in paths[:2]:
    write(name, (UP / name).read_text(encoding='utf-8'))

replace('net/minecraft/init/Blocks.java', 'public class Blocks {', '''public class Blocks {
public static final Block SPRUCE_LOG=new Block("spruce_log",Material.OTHER),SPRUCE_LEAVES=new Block("spruce_leaves",Material.OTHER);
''')
replace('rtg/api/util/BlockUtil.java', '?Blocks.JUNGLE_LOG:Blocks.LOG', '?Blocks.JUNGLE_LOG:Blocks.SPRUCE_LOG')
replace('rtg/api/util/BlockUtil.java', '?Blocks.JUNGLE_LEAVES:Blocks.LEAVES', '?Blocks.JUNGLE_LEAVES:Blocks.SPRUCE_LEAVES')
replace('rtg/api/world/gen/feature/tree/rtg/TreeMaterials.java', 'Blocks.LOG.getDefaultState()', 'Blocks.SPRUCE_LOG.getDefaultState()')
replace('rtg/api/world/gen/feature/tree/rtg/TreeRTG.java', 'branchBlock=logBlock;', 'branchBlock=Blocks.LOG.getDefaultState().withProperty(BlockLog.LOG_AXIS,BlockLog.EnumAxis.NONE);')
replace('rtg/api/world/gen/feature/tree/rtg/TreeRTG.java', 'logBlock=s;branchBlock=s;', 'logBlock=s;')
tree = 'rtg/api/world/gen/feature/tree/rtg/TreeRTG.java'
replace(tree, 'public abstract int furthestLikelyExtension();', '''public abstract int furthestLikelyExtension();
public IBlockState getLogBlock(){return logBlock;} public IBlockState getLeavesBlock(){return leavesBlock;}
public void setMinTrunkSize(int n){minTrunkSize=n;} public int getMinTrunkSize(){return minTrunkSize;}
public void setMaxTrunkSize(int n){maxTrunkSize=n;} public int getMaxTrunkSize(){return maxTrunkSize;}
public void setMinCrownSize(int n){minCrownSize=n;} public int getMinCrownSize(){return minCrownSize;}
public void setMaxCrownSize(int n){maxCrownSize=n;} public int getMaxCrownSize(){return maxCrownSize;}
public boolean getNoLeaves(){return noLeaves;}
''')
replace('rtg/api/world/deco/DecoBase.java', 'public static BlockPos getOffsetPos', '''
public boolean properlyDefined(){return true;}
public static int getRangedRandom(java.util.Random rand,int min,int max){return min+rand.nextInt(max-min+1);}
public static BlockPos getOffsetPos''')
write('rtg/api/config/BiomeConfig.java', 'package rtg.api.config;public class BiomeConfig {}')
write('rtg/api/world/deco/collection/DecoCollectionBase.java', '''package rtg.api.world.deco.collection;
import rtg.api.world.deco.DecoBase;import rtg.api.config.BiomeConfig;import rtg.api.world.gen.feature.tree.rtg.TreeRTG;
public class DecoCollectionBase {public DecoBase deco;public DecoCollectionBase(BiomeConfig c){}
public void addTree(TreeRTG tree){} public void addDeco(DecoBase d){deco=d;}}''')
write('rtg/api/world/RTGWorld.java', 'package rtg.api.world;public record RTGWorld(net.minecraft.world.World world,float distribution){public RTGWorld(net.minecraft.world.World w){this(w,0);}}')

# Run the actual candidate selection and sized generation block from DecoTree.
# Exact multiples of five loops avoid the authorized fractional-density deviation.
source = (UP / paths[2]).read_text(encoding='utf-8')
start = source.index('            final int minY = this.minY;')
end = source.index('\n        }\n        else', start)
candidates = source[start:end].replace('chunkPos.x *', 'chunkPos.x() *').replace('chunkPos.z *', 'chunkPos.z() *')
start = source.index('                this.tree.setLogBlock(this.logBlock);', source.index('    public float doGenerate('))
end = source.index('\n                break;', start)
tree_call = source[start:end]
write('rtg/api/world/deco/DecoTree.java', '''package rtg.api.world.deco;
import java.util.Random;import net.minecraft.util.math.*;import net.minecraft.block.state.IBlockState;
import rtg.api.util.ChunkInfo;import rtg.api.world.RTGWorld;import rtg.api.world.biome.IRealisticBiome;
import rtg.api.world.gen.feature.tree.rtg.TreeRTG;
public class DecoTree extends DecoBase {
public enum TreeType {RTG_TREE} public enum TreeCondition {ALWAYS_GENERATE}
private final TreeRTG tree;
private final IBlockState logBlock,leavesBlock;
private final int minTrunkSize,maxTrunkSize,minCrownSize,maxCrownSize;
private final boolean noLeaves;
private int minY=63,maxY=230;
private float factor;private boolean multiplyNoise;
private TreeCondition condition;
public DecoTree(TreeRTG t){tree=t;logBlock=t.getLogBlock();leavesBlock=t.getLeavesBlock();noLeaves=t.getNoLeaves();
minTrunkSize=t.getMinTrunkSize();maxTrunkSize=t.getMaxTrunkSize();minCrownSize=t.getMinCrownSize();maxCrownSize=t.getMaxCrownSize();}
public void setStrengthNoiseFactorXForLoops(boolean b){multiplyNoise=b;}
public void setStrengthFactorForLoops(float f){factor=f;}
public void setTreeType(TreeType type){} public void setTreeConditionChance(int n){}
public void setTreeCondition(TreeCondition c){condition=c;} public void setMaxY(int y){maxY=y;}
public boolean isValidTreeCondition(float noise,Random rand){return condition==TreeCondition.ALWAYS_GENERATE;}
public void generate(IRealisticBiome biome,RTGWorld rtgWorld,Random rand,ChunkPos chunkPos,float river,boolean hasVillage,ChunkInfo chunkInfo){
  if(!multiplyNoise)throw new IllegalStateException("Expected noise multiplier");
  float noise=rtgWorld.distribution();
  int loopCount=(int)(noise*factor);
  if(loopCount<1)return;
  loopCount=(int)(loopCount*0.4f);
  if(loopCount<1||hasVillage)return;
''' + candidates + '''
}
public void doGenerate(Random rand,RTGWorld rtgWorld,ChunkInfo chunkInfo,BlockPos pos,int y){
''' + tree_call + '\n}}')
write('OldGrowthOracle.java', '''import java.util.*;import net.minecraft.util.math.*;import net.minecraft.world.World;
import rtg.api.world.deco.collection.DecoCollectionMegaTaiga;import rtg.api.world.RTGWorld;
import rtg.api.util.ChunkInfo;import rtg.api.config.BiomeConfig;
public class OldGrowthOracle {
public static void main(String[] args)throws Exception{
for(long seed=0;seed<24;seed++)for(float noise:new float[]{-.5f,0,1.75f,3.5f})
for(int y:new int[]{62,64,100,101})for(boolean village:new boolean[]{false,true}) {
  World world=new World(0,y,-32,16);Random r=new Random(seed);
  rtg.RTGConfig.sand=true;
  new DecoCollectionMegaTaiga(new BiomeConfig()).deco.generate(null,new RTGWorld(world,noise),r,new ChunkPos(-2,1),0,village,new ChunkInfo(y));
  System.out.println(seed+"\\t"+noise+"\\t"+y+"\\t"+village+"\\t"+world.changed.size()+"\\t"+world.digest()+"\\t"+r.nextLong());
}
}}''')
OUT.mkdir(parents=True, exist_ok=True)
subprocess.run(['javac', '-encoding', 'UTF-8', '-d', str(OUT)] + [str(p) for p in SRC.rglob('*.java')], check=True)
result = subprocess.run(['java', '-Xmx768m', '-cp', str(OUT), 'OldGrowthOracle'], capture_output=True, text=True, check=True)
(ROOT / 'src/test/resources/rtgc-old-growth-golden.tsv').write_text('# Original collection, tree split and geometry with integer density budgets.\n' + result.stdout, encoding='utf-8')
(ROOT / 'src/test/resources/rtgc-old-growth-source-sha256.json').write_text(json.dumps({p: hashlib.sha256((UP / p).read_bytes()).hexdigest() for p in paths}, indent=2) + '\n', encoding='utf-8')
print('Old growth:', len(result.stdout.splitlines()), 'independent rows.')
