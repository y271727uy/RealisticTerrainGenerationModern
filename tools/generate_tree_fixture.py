"""Compile unmodified Robur and SkylightTracker with legacy block/world adapters."""
from pathlib import Path
import runpy,subprocess,shutil,hashlib,json
ROOT=Path(__file__).resolve().parents[1]
g=runpy.run_path(str(ROOT/'tools/generate_shrub_fixture.py'))
UP=g['UP'];SRC=ROOT/'build/rtgc-tree-oracle/src';OUT=ROOT/'build/rtgc-tree-oracle/classes'
for old in g['SRC'].rglob('*.java'):
 target=SRC/old.relative_to(g['SRC']);target.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(old,target)
def write(name,text):
 p=SRC/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text,encoding='utf-8')
paths=['rtg/api/world/gen/feature/tree/rtg/'+n+'.java' for n in ['TreeRTGQuercusRobur','SkylightTracker']]
for name in paths:write(name,(UP/name).read_text(encoding='utf-8'))
write('net/minecraft/util/math/BlockPos.java','''package net.minecraft.util.math;
public class BlockPos {final int x,y,z;public static final BlockPos ORIGIN=new BlockPos(0,0,0);
public BlockPos(int x,int y,int z){this.x=x;this.y=y;this.z=z;}public BlockPos(double x,double y,double z){this((int)Math.floor(x),(int)Math.floor(y),(int)Math.floor(z));}
public int getX(){return x;}public int getY(){return y;}public int getZ(){return z;}public int x(){return x;}public int y(){return y;}public int z(){return z;}
public BlockPos add(int a,int b,int c){return new BlockPos(x+a,y+b,z+c);}public BlockPos add(double a,double b,double c){return new BlockPos(x+a,y+b,z+c);}
public BlockPos up(){return up(1);}public BlockPos up(int n){return add(0,n,0);}public BlockPos down(){return add(0,-1,0);}public BlockPos east(){return add(1,0,0);}public BlockPos south(){return add(0,0,1);}
public String key(){return x+","+y+","+z;}public boolean equals(Object o){return o instanceof BlockPos p&&p.x==x&&p.y==y&&p.z==z;}public int hashCode(){return key().hashCode();}}
''')
write('net/minecraft/util/math/MathHelper.java','package net.minecraft.util.math;public class MathHelper {public static float sqrt(float x){return (float)Math.sqrt(x);}public static int abs(int x){return Math.abs(x);}}')
write('net/minecraft/util/EnumFacing.java','package net.minecraft.util;public enum EnumFacing {UP}')
write('net/minecraft/block/BlockLog.java','package net.minecraft.block;public class BlockLog {public enum EnumAxis {X,Y,Z,NONE}public static final String LOG_AXIS="axis";}')
write('net/minecraft/block/BlockLeaves.java','package net.minecraft.block;public class BlockLeaves {public static final String CHECK_DECAY="check";}')
write('net/minecraft/block/BlockSapling.java','package net.minecraft.block;public class BlockSapling extends Block {public BlockSapling(){super("oak_sapling",net.minecraft.block.material.Material.PLANTS);}}')
write('com/google/common/collect/Lists.java','package com.google.common.collect;public class Lists {public static <T> java.util.ArrayList<T> newArrayList(){return new java.util.ArrayList<>();}}')
write('net/minecraft/block/state/IBlockState.java','''package net.minecraft.block.state;
import net.minecraft.block.*;import net.minecraft.block.material.Material;
public interface IBlockState {Block getBlock();Material getMaterial();boolean isOpaqueCube();int getLightOpacity();IBlockState withProperty(String key,Object value);}''')
write('net/minecraft/block/Block.java','''package net.minecraft.block;
import net.minecraft.block.material.Material;import net.minecraft.block.state.IBlockState;import net.minecraft.util.math.BlockPos;import net.minecraft.world.World;
public class Block {public final String name;public final Material material;final IBlockState state;final java.util.Map<String,IBlockState> axes=new java.util.HashMap<>();
public Block(String n,Material m){name=n;material=m;state=new State(this,"y");}public IBlockState getDefaultState(){return state;}
public boolean isAir(IBlockState s,World w,BlockPos p){return material==Material.AIR;}public boolean isLeaves(IBlockState s,World w,BlockPos p){return name.endsWith("leaves");}
public boolean isWood(World w,BlockPos p){return name.endsWith("log");}public boolean canSustainPlant(IBlockState s,World w,BlockPos p,net.minecraft.util.EnumFacing f,BlockSapling sapling){return material==Material.GRASS||material==Material.GROUND;}
public record State(Block b,String axis) implements IBlockState {public Block getBlock(){return b;}public Material getMaterial(){return b.material;}
public boolean isOpaqueCube(){return b.material==Material.GRASS||b.material==Material.GROUND||b.material==Material.SAND||b.name.endsWith("log")||b.name.equals("stone");}
public int getLightOpacity(){return isOpaqueCube()?255:b.name.endsWith("leaves")?1:b.name.equals("water")?3:0;}
public IBlockState withProperty(String key,Object value){if(!key.equals("axis"))return this;return b.axes.computeIfAbsent(value.toString(),v->new State(b,v.toLowerCase(java.util.Locale.ROOT)));}
public String toString(){return b.name+(b.name.endsWith("log")?":"+axis:"");}}
}''')
p=SRC/'net/minecraft/init/Blocks.java';s=p.read_text(encoding='utf-8').replace('public class Blocks {','public class Blocks {public static final net.minecraft.block.BlockSapling SAPLING=new net.minecraft.block.BlockSapling();')
s=s.replace('LOG=new Block("oak_log",Material.OTHER),','LOG=new Block("oak_log",Material.OTHER),LOG2=new Block("birch_log",Material.OTHER),BIRCH_LEAVES=new Block("birch_leaves",Material.OTHER),');p.write_text(s,encoding='utf-8')
write('rtg/api/world/gen/feature/tree/rtg/RTGSaplingManager.java','package rtg.api.world.gen.feature.tree.rtg;public class RTGSaplingManager {public static boolean isSapling(net.minecraft.block.state.IBlockState s){return s.getBlock()==net.minecraft.init.Blocks.SAPLING;}}')
write('rtg/api/world/WaterLevel.java','package rtg.api.world;public class WaterLevel {public static WaterLevel current(){return new WaterLevel();}public int waterSurfaceTop(){return 62;}}')
base=(UP/'rtg/api/world/gen/feature/tree/rtg/TreeRTG.java').read_text(encoding='utf-8')
def method(sig):
 a=base.index(sig);b=base.index('{',a);n=1;e=b+1
 while n:
  if base[e]=='{':n+=1
  if base[e]=='}':n-=1
  e+=1
 return base[a:e]
helpers='\n'.join(method(sig) for sig in ['    protected boolean isGroundValid(World world, BlockPos trunkPos) {','    protected boolean isGroundValid(World world, BlockPos trunkPos, boolean sandAllowed) {','    protected boolean placeLeavesBlock(World world, BlockPos pos, IBlockState leavesBlock, int generateFlag, SkylightTracker tracker) {','    protected IBlockState getLeaves(Random rand) {'])
write('rtg/api/world/gen/feature/tree/rtg/TreeRTG.java','''package rtg.api.world.gen.feature.tree.rtg;
import java.util.*;import net.minecraft.world.World;import net.minecraft.util.math.BlockPos;import net.minecraft.block.state.IBlockState;import net.minecraft.init.Blocks;import rtg.RTGConfig;
public abstract class TreeRTG extends net.minecraft.world.gen.feature.WorldGenerator {
protected IBlockState logBlock=Blocks.LOG.getDefaultState(),leavesBlock=Blocks.LEAVES.getDefaultState(),branchBlock=logBlock;
protected int trunkSize=2,crownSize=4,generateFlag=19,minTrunkSize,maxTrunkSize,minCrownSize,maxCrownSize;protected boolean noLeaves;
protected java.util.function.Function<Random,IBlockState> leafChoice=r->leavesBlock;
protected List<IBlockState> validGroundBlocks=List.of(Blocks.GRASS.getDefaultState(),Blocks.DIRT.getDefaultState());
public abstract int furthestLikelyExtension();public void setLogBlock(IBlockState s){logBlock=s;branchBlock=s;}public void setLeavesBlock(IBlockState s){leavesBlock=s;}
public void setTrunkSize(int n){trunkSize=n;}public void setCrownSize(int n){crownSize=n;}
protected void setBlockAndNotifyAdequately(World w,BlockPos p,IBlockState s){w.setBlockState(p,s,2);}
'''+helpers+'\n}')
# World scenarios: flat, low/high roof, existing tree canopy, invalid sand/stone soil.
write('net/minecraft/world/World.java','''package net.minecraft.world;
import java.util.*;import net.minecraft.init.Blocks;import net.minecraft.block.state.IBlockState;import net.minecraft.util.math.BlockPos;
public class World {
public final TreeMap<String,IBlockState> changed=new TreeMap<>();public final int scenario,height,x,z;
public World(int s,int h){this(s,h,0,0);}public World(int s,int h,int x,int z){scenario=s;height=h;this.x=x;this.z=z;}
public IBlockState getBlockState(BlockPos p){if(p.y()<0||p.y()>=256)return Blocks.AIR.getDefaultState();return changed.getOrDefault(p.key(),base(p));}
IBlockState base(BlockPos p){int dx=Math.abs(p.x()-x),dz=Math.abs(p.z()-z);
if(scenario==1&&p.y()==height+4&&dx<=2&&dz<=2)return Blocks.STONE.getDefaultState();
if(scenario==2&&p.y()==height+8&&dx<=2&&dz<=2)return Blocks.STONE.getDefaultState();
if(scenario==3){if(dx==0&&dz==0&&p.y()>height&&p.y()<=height+8)return Blocks.LOG.getDefaultState();if(p.y()==height+8&&dx<=4&&dz<=4)return Blocks.LEAVES.getDefaultState();}
if(p.y()>height)return Blocks.AIR.getDefaultState();return (scenario==4?Blocks.SAND:scenario==5?Blocks.STONE:p.y()==height?Blocks.GRASS:Blocks.DIRT).getDefaultState();}
public boolean setBlockState(BlockPos p,IBlockState s,int f){if(p.y()<0||p.y()>=256)return false;changed.put(p.key(),s);return true;}
public boolean isBlockLoaded(BlockPos p){return true;}public boolean isAirBlock(BlockPos p){return getBlockState(p).getBlock()==Blocks.AIR;}public void checkLight(BlockPos p){}
public String digest() throws Exception{StringBuilder s=new StringBuilder();changed.forEach((k,v)->s.append(k).append('=').append(v).append(';'));return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(s.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));}
}''')
write('TreeOracle.java','''import java.util.*;import net.minecraft.world.World;import net.minecraft.init.Blocks;import net.minecraft.util.math.BlockPos;import rtg.api.world.gen.feature.tree.rtg.TreeRTGQuercusRobur;
public class TreeOracle {public static void main(String[] args)throws Exception{
for(long seed:new long[]{0,1,-1,123456789L,Long.MIN_VALUE})for(int trunk:new int[]{3,4,5})for(int crown:new int[]{7,8,9})
for(boolean birch:new boolean[]{false,true})for(int scenario=0;scenario<6;scenario++)for(int[] pos:new int[][]{{0,0},{-16,15},{15,-16}})for(int y:new int[]{64,200}) {
World w=new World(scenario,y,pos[0],pos[1]);Random r=new Random(seed);rtg.RTGConfig.sand=true;
TreeRTGQuercusRobur t=new TreeRTGQuercusRobur();t.setLogBlock((birch?Blocks.LOG2:Blocks.LOG).getDefaultState());t.setLeavesBlock((birch?Blocks.BIRCH_LEAVES:Blocks.LEAVES).getDefaultState());t.setTrunkSize(trunk);t.setCrownSize(crown);
boolean success=t.generate(w,r,new BlockPos(pos[0],y,pos[1]));
System.out.println(seed+"\t"+trunk+"\t"+crown+"\t"+birch+"\t"+scenario+"\t"+pos[0]+"\t"+y+"\t"+pos[1]+"\t"+success+"\t"+w.changed.size()+"\t"+w.digest()+"\t"+r.nextLong());
}}}''')
OUT.mkdir(parents=True,exist_ok=True)
subprocess.run(['javac','-encoding','UTF-8','-d',str(OUT)]+[str(p) for p in SRC.rglob('*.java')],check=True)
r=subprocess.run(['java','-Xmx768m','-cp',str(OUT),'TreeOracle'],check=True,capture_output=True,text=True)
(ROOT/'src/test/resources/rtgc-tree-golden.tsv').write_text('# Unmodified Robur + SkylightTracker and extracted TreeRTG ground/leaf helpers.\n'+r.stdout,encoding='utf-8')
paths+=['rtg/api/world/gen/feature/tree/rtg/TreeRTG.java']
(ROOT/'src/test/resources/rtgc-tree-source-sha256.json').write_text(json.dumps({p:hashlib.sha256((UP/p).read_bytes()).hexdigest() for p in paths},indent=2)+'\n',encoding='utf-8')
print('Generated',len(r.stdout.splitlines()),'independent Robur tree samples.')
