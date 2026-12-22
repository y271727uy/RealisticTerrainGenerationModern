"""Run independent old-source layout/terrain adapters through RTGC's original blend loops."""
from pathlib import Path
import runpy
import subprocess
import os
import hashlib
import json

ROOT = Path(__file__).resolve().parents[1]
terrain = runpy.run_path(str(ROOT / 'tools/generate_terrain_fixture.py'))
layout = runpy.run_path(str(ROOT / 'tools/generate_layout_fixture.py'))
UP = layout['UP']
SRC = ROOT / 'build/rtgc-blend-oracle/src'
OUT = ROOT / 'build/rtgc-blend-oracle/classes'
OUT.mkdir(parents=True, exist_ok=True)


def write(name, text):
    path = SRC / name
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding='utf-8')


for path in layout['SRC'].rglob('*.java'):
    write(str(path.relative_to(layout['SRC'])), path.read_text(encoding='utf-8'))
write('RiverOracle.java', (terrain['SRC'] / 'RiverOracle.java').read_text(encoding='utf-8'))
for path in terrain['SRC'].rglob('*.java'):
    # Keep just the old numeric kernels and adapters, not standalone diagnostic programs.
    if path.relative_to(terrain['SRC']).parts[0] == 'rtg':
        write(str(path.relative_to(terrain['SRC'])), path.read_text(encoding='utf-8'))
write('rtg/world/biome/RtgBiomeLayout.java', '''package rtg.world.biome;
public class RtgBiomeLayout {
public static float shore;
public static float getTerrainOceanValue(float c) { return Math.max(0f,Math.min(2f,1f+c/100f)); }
public float getContinentValue(int x,int z) {return shore;}
}''')
write('rtg/world/biome/RtgLayoutAccess.java', '''package rtg.world.biome;
public class RtgLayoutAccess {
static final RtgBiomeLayout layout=new RtgBiomeLayout();
public static RtgBiomeLayout current() {return layout;}
}''')
source = (UP / 'world/gen/ChunkGeneratorRTG.java').read_text(encoding='utf-8')
start = source.index('        for (int i = -1; i < 4; i++)', source.index('final int totalSampleSize = 2 * sampleSize + 5;'))
end = source.index('        final RtgBiomeLayout layout = RtgLayoutAccess.current();', start)
loops = source[start:end]


def method(signature):
    start = source.index(signature)
    brace = source.index('{', start)
    depth, end = 1, brace + 1
    while depth:
        if source[end] == '{':
            depth += 1
        if source[end] == '}':
            depth -= 1
        end += 1
    return source[start:end]


names = ('SNOWY_PLAINS ICE_SPIKES SNOWY_TAIGA PLAINS SUNFLOWER_PLAINS FOREST BIRCH_FOREST DARK_FOREST '
         'TAIGA WINDSWEPT_HILLS DESERT SAVANNA BADLANDS JUNGLE SWAMP MANGROVE_SWAMP MUSHROOM_FIELDS '
         'FROZEN_OCEAN COLD_OCEAN LUKEWARM_OCEAN WARM_OCEAN DEEP_FROZEN_OCEAN DEEP_COLD_OCEAN DEEP_OCEAN '
         'DEEP_LUKEWARM_OCEAN BEACH SNOWY_BEACH FLOWER_FOREST OLD_GROWTH_BIRCH_FOREST OLD_GROWTH_PINE_TAIGA '
         'OLD_GROWTH_SPRUCE_TAIGA WINDSWEPT_FOREST WINDSWEPT_GRAVELLY_HILLS SPARSE_JUNGLE WINDSWEPT_SAVANNA '
         'SAVANNA_PLATEAU WOODED_BADLANDS ERODED_BADLANDS SNOWY_SLOPES TAIGA_MOUNTAINS JUNGLE_MOUNTAINS '
         'DARK_FOREST_MOUNTAINS BOREAL_BORDER CHAPARRAL_BORDER MEADOW_BORDER RAINFOREST_BORDER '
         'TROPICAL_RAINFOREST_BORDER BOREAL_CHAIN CHAPARRAL_CHAIN RAINFOREST_CHAIN TROPICAL_RAINFOREST_CHAIN').split()
header = '''import java.util.*;
import rtg.api.world.RTGWorld;
import rtg.api.world.terrain.TerrainBase;
public class BlendOracle {
static final String[] names={NAMES};
static final int sampleSize=8,sampleArraySize=21,parabolicSize=8,parabolicArraySize=17;
final int[] activeBiomeIds=new int[names.length];int activeBiomeCount;
final float[] parabolicField=new float[289];final float parabolicFieldTotalInv;
final RTGWorld world;final LayoutOracle layout;final RiverOracle rivers;
BlendOracle(long seed) {
world=new RTGWorld(seed);layout=new LayoutOracle(seed);rivers=new RiverOracle(seed);
float total=0;
for(int j=-8;j<=8;j++) for(int k=-8;k<=8;k++) {
float f=0.445f/(float)Math.sqrt(j*j+k*k+0.3F);parabolicField[(j+8)+(k+8)*17]=f;total+=f;
}
parabolicFieldTotalInv=1f/total;
}
void sample(long seed,int chunkX,int chunkZ) {
int chunkWorldX=chunkX*16,chunkWorldZ=chunkZ*16,hugeWidth=9,smallWidth=25;
float[][] hugeRender=new float[81][names.length],smallRender=new float[625][names.length];
int[] biomeData=new int[441];boolean[] active=new boolean[names.length];
for(int i=0;i<21;i++) for(int j=0;j<21;j++) {
int x=chunkWorldX-8+((i-8)*8)-8,z=chunkWorldZ-8+((j-8)*8)-8;
String profile=layout.computeBiomeDataAt(x,z).name();int id=Arrays.asList(names).indexOf(profile);
biomeData[i*21+j]=id;active[id]=true;
}
activeBiomeCount=0;for(int i=0;i<names.length;i++) if(active[i]) activeBiomeIds[activeBiomeCount++]=i;
'''.replace('NAMES', ','.join('"' + name + '"' for name in names))
tail = '''
for(int i=0;i<16;i++) for(int j=0;j<16;j++) {
int x=chunkWorldX+i,z=chunkWorldZ+j;
float strength=rivers.getRiverStrength(x,z);
float river=strength+1f,total=0,cumulative=0,chain=0;
float random=Math.max(0f,Math.min(.99999f,.5f+world.simplexInstance(0).noise2f(x/15f,z/15f)));
float[] weights=smallRender[(i+4)*25+j+4];String surface=null;int first=-1;
rtg.world.biome.RtgBiomeLayout.shore=layout.getContinentValue(x,z);
for(int ai=0;ai<activeBiomeCount;ai++) {
int id=activeBiomeIds[ai];float weight=weights[id];if(weight<=0) continue;if(first<0) first=id;
if(cumulative<=1f) {cumulative+=weight;if(cumulative>random) {surface=names[id];cumulative=2f;}}
total+=height(names[id],x,z,weight,river)*weight;
if(names[id].endsWith("_CHAIN")) chain+=weight;
}
float uncarved=total;
float carved=rivers.calculateRiver(x,z,strength,total);
float fade=(chain-0.35f)/0.65f;
if(fade<=0f) total=carved;
else if(fade>=1f) total=uncarved;
else {fade=fade*fade*(3f-2f*fade);total=carved+(uncarved-carved)*fade;}
System.out.println(seed+"\\t"+x+"\\t"+z+"\\t"+Integer.toHexString(Float.floatToIntBits(total))+"\\t"+(surface==null?names[first]:surface));
}
}
float height(String profile,int x,int z,float border,float river) {
// RealisticBiomeBase.rNoise applies the biome adapter's default ALLOW_RIVERS.
// Synthetic mountain-chain adapters bypass this base wrapper.
if (Set.of("WINDSWEPT_HILLS","WINDSWEPT_GRAVELLY_HILLS","WINDSWEPT_FOREST",
        "SNOWY_SLOPES","JUNGLE_MOUNTAINS","TROPICAL_RAINFOREST_BORDER").contains(profile)
        || profile.contains("OCEAN")) river=1f;
return switch(profile) {
case "PLAINS","SAVANNA" -> TerrainBase.terrainGrasslandFlats(x,z,world,river);
case "SNOWY_PLAINS" -> TerrainBase.terrainFlatLakes(x,z,world,river);
case "FOREST","BIRCH_FOREST","DARK_FOREST","FLOWER_FOREST","OLD_GROWTH_BIRCH_FOREST" -> TerrainBase.terrainHilly(x,z,world,river,230f,120f,0f,260f,68f);
case "WINDSWEPT_HILLS","WINDSWEPT_GRAVELLY_HILLS" -> TerrainBase.terrainMountain(x,z,world,river);
case "SNOWY_TAIGA","TAIGA","OLD_GROWTH_PINE_TAIGA","OLD_GROWTH_SPRUCE_TAIGA" -> TerrainBase.terrainMountainRiver(x,z,world,river);
case "SWAMP","SUNFLOWER_PLAINS" -> TerrainBase.terrainMarsh(x,z,world,62f,river);
case "MANGROVE_SWAMP" -> TerrainBase.terrainSwampRiver(x,z,world,river);
case "ICE_SPIKES","JUNGLE","TROPICAL_RAINFOREST_BORDER" -> TerrainBase.terrainHighland(x,z,world,river,0f,140f,68f,200f);
case "BADLANDS","WINDSWEPT_SAVANNA","SAVANNA_PLATEAU","WOODED_BADLANDS","ERODED_BADLANDS" -> TerrainBase.terrainMesa(x,z,world,border,river);
case "BOREAL_CHAIN","CHAPARRAL_CHAIN","RAINFOREST_CHAIN","TROPICAL_RAINFOREST_CHAIN" -> TerrainBase.terrainHilly(x,z,world,river,230f,120f,0f,260f,120f);
case "WINDSWEPT_FOREST","SPARSE_JUNGLE" -> TerrainBase.terrainHilly(x,z,world,river,230f,120f,50f,260f,68f);
case "SNOWY_SLOPES","BOREAL_BORDER","MEADOW_BORDER" -> TerrainBase.terrainMountainSpikes(x,z,world,river);
case "TAIGA_MOUNTAINS" -> TerrainBase.terrainGrasslandHills(x,z,world,river,70f,180f,7f,100f,38f,160f,68f);
case "JUNGLE_MOUNTAINS","DARK_FOREST_MOUNTAINS" -> TerrainBase.terrainGrasslandMountains(x,z,world,river);
case "CHAPARRAL_BORDER" -> TerrainBase.terrainGrasslandHills(x,z,world,river,90f,180f,13f,100f,38f,260f,71f);
case "RAINFOREST_BORDER" -> TerrainBase.terrainSwampMountain(x,z,world,river,120f,300f);
case "MUSHROOM_FIELDS" -> TerrainBase.terrainSmallIsland(x,z,world,river);
case "DESERT" -> {
float duneHeight=25f*(1f+world.simplexInstance(2).noise2f(x/330f,z/330f))/2f;
yield TerrainBase.terrainPolar(x,z,world,river,200f,duneHeight,70f,40f,64f)+TerrainBase.groundNoise(x,z,1f,world);
}
case "BEACH" -> TerrainBase.terrainCoastDunes(x,z,world,river);
case "SNOWY_BEACH" -> TerrainBase.terrainCoastIce(x,z,world,river);
default -> TerrainBase.terrainOcean(x,z,world,!profile.startsWith("DEEP_"));
};
}
public static void main(String[] args) {
for(long seed:new long[]{123456789L,-987654321L}) {
BlendOracle oracle=new BlendOracle(seed);
for(int[] c:new int[][]{{0,0},{-1,-1},{128,-256},{-512,512},{256,256},{-256,-256}}) oracle.sample(seed,c[0],c[1]);
}
}
}
'''
# Permit the isolated oracle programs to call each other's copied source methods.
path = SRC / 'LayoutOracle.java'
path.write_text(path.read_text(encoding='utf-8').replace('private OracleBiome computeBiomeDataAt', 'public OracleBiome computeBiomeDataAt'), encoding='utf-8')
helpers = '\n'.join(method(signature) for signature in ['    private void mix4(', '    private void clearActiveBiomes(', '    private void copyActiveBiomes('])
write('BlendOracle.java', header + loops + tail.replace('public static void main', helpers + '\npublic static void main'))
fastutil = layout['fastutil']
subprocess.run(['javac', '-encoding', 'UTF-8', '-cp', str(fastutil), '-d', str(OUT)]
               + [str(path) for path in SRC.rglob('*.java')], check=True)
result = subprocess.run(['java', '-Xmx768m', '-cp', str(OUT) + os.pathsep + str(fastutil), 'BlendOracle'],
                        check=True, capture_output=True, text=True)
(ROOT / 'src/test/resources/rtgc-blend-golden.tsv').write_text(
    '# RTGC four-level blend loops + old numeric terrain adapters; modern profile order.\n' + result.stdout, encoding='utf-8')
print('Generated', len(result.stdout.splitlines()), 'upstream blended columns.')
paths = [UP / 'world/gen/ChunkGeneratorRTG.java', UP / 'api/world/terrain/TerrainBase.java',
         UP / 'api/world/biome/RealisticBiomeBase.java']
paths += [UP / f'world/biome/realistic/vanilla/RealisticBiomeVanilla{name}.java' for name in
          ['Plains', 'SunflowerPlains', 'IcePlains', 'IcePlainsSpikes', 'ColdTaiga', 'Taiga',
           'Forest', 'BirchForest', 'RoofedForest', 'ExtremeHills', 'Desert', 'Savanna',
           'Mesa', 'Jungle', 'Swampland', 'MushroomIsland']]
paths.append(UP / 'world/biome/realistic/biomesoplenty/RealisticBiomeBOPMangrove.java')
paths += [UP / f'world/biome/realistic/vanilla/RealisticBiomeVanilla{name}.java' for name in
          ['FlowerForest', 'BirchForestM', 'MegaTaiga', 'MegaSpruceTaiga', 'ExtremeHillsPlus',
           'ExtremeHillsM', 'JungleEdge', 'JungleM', 'TaigaM', 'RoofedForestM', 'SavannaM',
           'SavannaPlateau', 'MesaBryce', 'IceMountains']]
paths += [UP / f'world/biome/realistic/biomesoplenty/RealisticBiomeBOP{name}.java' for name in
          ['BorealForest', 'Chaparral', 'Meadow', 'Rainforest', 'TropicalRainforest']]
paths.append(UP / 'world/biome/realistic/land/RealisticBiomeMountainChain.java')
(ROOT / 'src/test/resources/rtgc-blend-source-sha256.json').write_text(json.dumps({
    str(path.relative_to(UP)).replace('\\', '/'): hashlib.sha256(path.read_bytes()).hexdigest()
    for path in paths
}, indent=2) + '\n', encoding='utf-8')
