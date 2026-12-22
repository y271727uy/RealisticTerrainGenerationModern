"""Unmodified conifer generators, source sizing helpers and budget traces."""
from pathlib import Path
import runpy,shutil,subprocess,json,hashlib
ROOT=Path(__file__).resolve().parents[1];g=runpy.run_path(str(ROOT/'tools/generate_palm_fixture.py'))
UP=g['UP'];SRC=ROOT/'build/rtgc-conifer-oracle/src';OUT=ROOT/'build/rtgc-conifer-oracle/classes'
for old in g['SRC'].rglob('*.java'):
    p=SRC/old.relative_to(g['SRC']);p.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(old,p)
def write(name,text):
    p=SRC/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text,encoding='utf-8')
names=['TreeRTGCupressusSempervirens','TreeRTGPiceaSitchensis','TreeRTGPinusPonderosa','TreeRTGPiceaPungens','TreeDensityLimiter']
paths=['rtg/api/world/gen/feature/tree/rtg/'+n+'.java' for n in names]
for name in paths:write(name,(UP/name).read_text(encoding='utf-8'))
p=SRC/'net/minecraft/block/Block.java';s=p.read_text();s=s.replace('public boolean isWood(World w,BlockPos p){return name.endsWith("log");}', 'public boolean isWood(World w,BlockPos p){return name.endsWith("log");}')
p.write_text(s)
write('rtg/api/world/gen/feature/tree/rtg/TreeMaterials.java','''package rtg.api.world.gen.feature.tree.rtg;import net.minecraft.init.Blocks;import net.minecraft.block.state.IBlockState;
public class TreeMaterials {public final IBlockState branches=Blocks.LOG.getDefaultState().withProperty(net.minecraft.block.BlockLog.LOG_AXIS,net.minecraft.block.BlockLog.EnumAxis.NONE);public static class Picker {public TreeMaterials spruce=new TreeMaterials();}}''')
base=(UP/'rtg/api/world/gen/feature/tree/rtg/TreeRTG.java').read_text(encoding='utf-8')
def method(sig):
    a=base.index(sig);b=base.index('{',a);n=1;e=b+1
    while n:
        if base[e]=='{':n+=1
        if base[e]=='}':n-=1
        e+=1
    return base[a:e]
signatures=['    protected boolean isGroundValid(World world, ArrayList<BlockPos> trunkPos) {',
 '    protected boolean placeTrunkBlock(World world, BlockPos pos, int generateFlag, SkylightTracker tracker) {',
 '    public void buildTrunk(World world, Random rand, int x, int y, int z, SkylightTracker lightTracker) {',
 '    public void buildBranch(World world, Random rand, int x, int y, int z, int dX, int dZ, int logLength, int leaveSize, SkylightTracker lightTracker) {',
 '    public void buildLeaves(World world, int x, int y, int z, SkylightTracker lightTracker) {',
 '    public void setTreeSize(int actualHeight, Random random) {']
p=SRC/'rtg/api/world/gen/feature/tree/rtg/TreeRTG.java';s=p.read_text(encoding='utf-8')
s=s.replace('Blocks.DIRT.getDefaultState(),Blocks.SAND.getDefaultState()', 'Blocks.DIRT.getDefaultState()')
s=s.rstrip()[:-1]+'''
protected float lowestVariableTrunkProportion=.25f,trunkProportionVariability=.25f;
protected int trunkReserve=0,absoluteMinimumTrunk=4,crownLimit=256,crownLimitVariability=0;
public int getTrunkSize(){return trunkSize;}public int getCrownSize(){return crownSize;}public float estimatedSize(){return 1;}
public void setBranchBlock(IBlockState s){branchBlock=s;}
public float getLowestVariableTrunkProportion(){return lowestVariableTrunkProportion;}
public float getTrunkProportionVariability(){return trunkProportionVariability;}public int getTrunkReserve(){return trunkReserve;}
'''+ '\n'.join(method(sig) for sig in signatures)+'\n}';p.write_text(s,encoding='utf-8')
write('ConiferOracle.java','''import java.util.*;import net.minecraft.world.World;import net.minecraft.init.Blocks;import net.minecraft.util.math.BlockPos;import rtg.api.world.gen.feature.tree.rtg.*;
public class ConiferOracle {public static void main(String[] args)throws Exception {
for(long seed:new long[]{0,1,-1,123456789L})for(String kind:new String[]{"small","medium","tall","colorado"})for(int height:new int[]{6,9,13,20,35})
for(boolean bare:new boolean[]{false,true})for(int scenario=0;scenario<6;scenario++)for(int[] loc:new int[][]{{0,0},{-16,15},{15,-16}}){
World w=new World(scenario,64,loc[0],loc[1]);Random r=new Random(seed);TreeRTG t=switch(kind){case "small"->new TreeRTGCupressusSempervirens();case "medium"->new TreeRTGPiceaSitchensis();case "colorado"->new TreeRTGPiceaPungens();default->new TreeRTGPinusPonderosa();};
t.setLogBlock(Blocks.LOG.getDefaultState());t.setLeavesBlock(Blocks.LEAVES.getDefaultState());t.setBranchBlock(Blocks.LOG.getDefaultState().withProperty(net.minecraft.block.BlockLog.LOG_AXIS,net.minecraft.block.BlockLog.EnumAxis.NONE));t.setTreeSize(height,r);t.setNoLeaves(bare);
boolean result=t.generate(w,r,new BlockPos(loc[0],64,loc[1]));
System.out.println(seed+"\t"+kind+"\t"+height+"\t"+bare+"\t"+scenario+"\t"+loc[0]+"\t"+loc[1]+"\t"+t.getTrunkSize()+"\t"+t.getCrownSize()+"\t"+Integer.toHexString(Float.floatToIntBits(t.estimatedSize()))+"\t"+result+"\t"+w.changed.size()+"\t"+w.digest()+"\t"+r.nextLong());}
}}''')
write('BudgetOracle.java','''import java.util.*;import rtg.api.world.gen.feature.tree.rtg.TreeDensityLimiter;
public class BudgetOracle {public static void main(String[] args){for(long seed:new long[]{0,1,-1,123456789L})for(float budget:new float[]{-.5f,0,.1f,.4f,1,2,5}){
Random r=new Random(seed);TreeDensityLimiter l=new TreeDensityLimiter(budget);for(int i=0;i<12;i++){float cost=new float[]{.3f,.7f,1,2}[i%4];String op=i%3==0?"test":i%3==1?"allowed":"occupy";boolean ok=true;if(op.equals("test"))ok=l.test(cost,r);else if(op.equals("allowed"))ok=l.allowed(cost,r);else l.occupy(cost);
System.out.println(seed+"\t"+budget+"\t"+i+"\t"+op+"\t"+cost+"\t"+ok+"\t"+Integer.toHexString(Float.floatToIntBits(l.remaining()))+"\t"+l.treesSoFar+"\t"+l.notDone()+"\t"+r.nextLong());}}}}''')
OUT.mkdir(parents=True,exist_ok=True)
subprocess.run(['javac','-encoding','UTF-8','-d',str(OUT)]+[str(p) for p in SRC.rglob('*.java')],check=True)
for cls,stem in [('ConiferOracle','conifer'),('BudgetOracle','tree-budget')]:
    r=subprocess.run(['java','-Xmx768m','-cp',str(OUT),cls],check=True,capture_output=True,text=True)
    (ROOT/f'src/test/resources/rtgc-{stem}-golden.tsv').write_text('# Unmodified conifer/budget source trace.\n'+r.stdout,encoding='utf-8')
    print(stem,len(r.stdout.splitlines()),'independent rows')
paths+=['rtg/api/world/gen/feature/tree/rtg/TreeRTG.java','rtg/api/world/gen/feature/tree/rtg/SkylightTracker.java']
(ROOT/'src/test/resources/rtgc-conifer-source-sha256.json').write_text(json.dumps({p:hashlib.sha256((UP/p).read_bytes()).hexdigest() for p in paths},indent=2)+'\n',encoding='utf-8')
