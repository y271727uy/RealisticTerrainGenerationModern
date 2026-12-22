"""Compile the unmodified coconut palm and source skylight tracker."""
from pathlib import Path
import runpy, shutil, subprocess, hashlib, json
ROOT=Path(__file__).resolve().parents[1]
g=runpy.run_path(str(ROOT/'tools/generate_tree_fixture.py'))
UP=g['UP']; SRC=ROOT/'build/rtgc-palm-oracle/src'; OUT=ROOT/'build/rtgc-palm-oracle/classes'
for old in g['SRC'].rglob('*.java'):
    p=SRC/old.relative_to(g['SRC']);p.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(old,p)
def write(name,text):
    p=SRC/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text,encoding='utf-8')
name='rtg/api/world/gen/feature/tree/rtg/TreeRTGCocosNucifera.java'
write(name,(UP/name).read_text(encoding='utf-8'))
p=SRC/'net/minecraft/block/BlockLeaves.java';p.write_text(p.read_text().replace('CHECK_DECAY="check"','DECAYABLE="decay",CHECK_DECAY="check"'))
p=SRC/'net/minecraft/block/BlockPlanks.java';p.write_text(p.read_text().replace('{SPRUCE}','{SPRUCE,JUNGLE}'))
p=SRC/'net/minecraft/init/Blocks.java';s=p.read_text().replace('public class Blocks {','''public class Blocks {
public static final Block JUNGLE_LOG=new Block("jungle_log",Material.OTHER),JUNGLE_LEAVES=new Block("jungle_leaves",Material.OTHER),COCOA=new Block("cocoa",Material.PLANTS);''');p.write_text(s)
p=SRC/'rtg/api/util/BlockUtil.java';s=p.read_text().replace('return Blocks.LOG.getDefaultState();','return (t==EnumType.JUNGLE?Blocks.JUNGLE_LOG:Blocks.LOG).getDefaultState();').replace('return Blocks.LEAVES.getDefaultState();','return (t==EnumType.JUNGLE?Blocks.JUNGLE_LEAVES:Blocks.LEAVES).getDefaultState();');p.write_text(s)
p=SRC/'rtg/api/world/gen/feature/tree/rtg/TreeRTG.java';s=p.read_text()
s=s.replace('protected boolean noLeaves;', 'protected boolean noLeaves;protected boolean allowBarkCoveredLogs=true;')
s=s.replace('Blocks.DIRT.getDefaultState());','Blocks.DIRT.getDefaultState(),Blocks.SAND.getDefaultState());')
helpers='\n'.join(g['method'](signature) for signature in [
    '    public IBlockState getTrunkLog(IBlockState defaultLog) {',
    '    protected boolean placeLogBlock(World world, BlockPos pos, IBlockState alternateLogBlock, int generateFlag, SkylightTracker tracker) {'])
s=s[:-1]+'''\npublic void setNoLeaves(boolean value){noLeaves=value;}
public boolean isReplaceable(World world,BlockPos pos){
IBlockState state=world.getBlockState(pos);String name=state.getBlock().name;
return state.getMaterial()!=net.minecraft.block.material.Material.SAND&&!name.equals("stone");}
'''+helpers+'\n}'
s=s.replace('import java.util.*;', 'import java.util.*;import net.minecraft.block.BlockLog;')
p.write_text(s,encoding='utf-8')
write('PalmOracle.java','''import java.util.*;import net.minecraft.world.World;import net.minecraft.util.math.BlockPos;import rtg.api.world.gen.feature.tree.rtg.TreeRTGCocosNucifera;
public class PalmOracle {public static void main(String[] args)throws Exception{
for(long seed:new long[]{0,1,2,-1,123456789L,Long.MIN_VALUE})for(int trunk:new int[]{7,8,9})for(int crown:new int[]{6,7,8})
for(boolean bare:new boolean[]{false,true})for(int scenario=0;scenario<6;scenario++)for(int[] pos:new int[][]{{0,0},{-16,15},{15,-16}})for(int y:new int[]{64,200}) {
World w=new World(scenario,y,pos[0],pos[1]);Random r=new Random(seed);rtg.RTGConfig.sand=true;
TreeRTGCocosNucifera t=new TreeRTGCocosNucifera();t.setTrunkSize(trunk);t.setCrownSize(crown);t.setNoLeaves(bare);
boolean result=t.generate(w,r,new BlockPos(pos[0],y,pos[1]));
System.out.println(seed+"\t"+trunk+"\t"+crown+"\t"+bare+"\t"+scenario+"\t"+pos[0]+"\t"+y+"\t"+pos[1]+"\t"+result+"\t"+w.changed.size()+"\t"+w.digest()+"\t"+r.nextLong());
}}}''')
OUT.mkdir(parents=True,exist_ok=True)
subprocess.run(['javac','-encoding','UTF-8','-d',str(OUT)]+[str(p) for p in SRC.rglob('*.java')],check=True)
r=subprocess.run(['java','-Xmx768m','-cp',str(OUT),'PalmOracle'],check=True,capture_output=True,text=True)
(ROOT/'src/test/resources/rtgc-palm-golden.tsv').write_text('# Unmodified coconut palm and skylight tracker; source base helpers.\n'+r.stdout,encoding='utf-8')
paths=[name,'rtg/api/world/gen/feature/tree/rtg/SkylightTracker.java','rtg/api/world/gen/feature/tree/rtg/TreeRTG.java','rtg/world/biome/realistic/vanilla/RealisticBiomeVanillaBeach.java']
(ROOT/'src/test/resources/rtgc-palm-source-sha256.json').write_text(json.dumps({p:hashlib.sha256((UP/p).read_bytes()).hexdigest() for p in paths},indent=2)+'\n',encoding='utf-8')
print('Generated',len(r.stdout.splitlines()),'independent coconut palm samples.')
