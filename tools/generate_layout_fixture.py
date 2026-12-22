"""Independent RTGC continent/climate/layout oracle for the explicit modern vanilla palette.
Numerical methods come from reference sources, not RTGM. Requires cached fastutil and a JDK.
"""
from pathlib import Path
import subprocess
import os
import hashlib
import json

ROOT = Path(__file__).resolve().parents[1]
UP = ROOT / 'refar/Realistic-Terrain-Generation-Community-master/Realistic-Terrain-Generation-Community-master/src/main/java/rtg'
WORK = ROOT / 'build/rtgc-layout-oracle'
SRC = WORK / 'src'
OUT = WORK / 'classes'


def write(name, text):
    path = SRC / name
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding='utf-8')


names = ['PerlinNoise', 'SimplexNoise', 'ISimplexData2D', 'RwgNoiseGenerator', 'RwgCellNoise',
         'ContinentalNoise', 'RwgLayoutConfig', 'PoissonPointNoise', 'IslandPointNoise', 'ContinentLandmarkNoise']
for name in names:
    write(f'rtg/api/util/noise/{name}.java', (UP / f'api/util/noise/{name}.java').read_text(encoding='utf-8'))
source = (UP / 'world/biome/RtgBiomeLayout.java').read_text(encoding='utf-8')


def method(signature):
    start = source.index(signature)
    brace = source.index('{', start)
    level, end = 1, brace + 1
    while level:
        if source[end] == '{':
            level += 1
        if source[end] == '}':
            level -= 1
        end += 1
    return source[start:end]


signatures = [
    '    private static List<IRealisticBiome>[] newListArray(',
    '    private static IRealisticBiome firstNonNull(',
    '    static int landmassX(', '    static int landmassZ(', '    static int biomeX(', '    static int biomeZ(',
    '    public int getClimateAt(', '    public int getClimateFromValue(', '    public float getClimateValue(',
    '    private void warpClimateCoordinates(', '    private IRealisticBiome selectBiome(',
    '    private float sampleBiomeSelector(', '    private IRealisticBiome selectCombinedBiome(',
    '    public IRealisticBiome getLandBiomeAt(final int x, final int z)',
    '    public IRealisticBiome getLandBiomeAt(final int par1In', '    public IRealisticBiome selectIslandBiome(',
    '    public IRealisticBiome getOceanBiome(', '    public float getContinentValue(',
    '    private IRealisticBiome computeBiomeDataAt('
]
methods = '\n'.join(method(signature) for signature in signatures).replace('IRealisticBiome', 'OracleBiome')
methods = methods.replace('out.baseBiome().getDefaultTemperature()', 'out.temp()')
const_names = ['SHALLOW_OCEAN_WIDTH', 'CLIMATE_WARP_SCALE_MULTIPLIER', 'CLIMATE_WARP_STRENGTH_MULTIPLIER',
               'BIOME_WARP_SCALE_MULTIPLIER', 'BIOME_WARP_STRENGTH_MULTIPLIER', 'SNOW_CLIMATE_LIMIT',
               'COLD_CLIMATE_LIMIT', 'HOT_CLIMATE_LIMIT', 'CLIMATE_BORDER_DISTANCE_DIFFERENCE',
               'LITTORAL_WIDTH', 'SMALL_BIOME_RADIUS', 'COAST_WIDTH', 'CLIMATE_SHIFT']
constants = '\n'.join(line for line in source.splitlines() if line.startswith('    private static final ')
                      and any(' ' + name + ' ' in line for name in const_names))
fields = '\n'.join(f'final List<OracleBiome>[] {name}=newListArray();' for name in
                   ['core', 'border', 'coldBorder', 'hotBorder', 'veryColdBorder', 'veryHotBorder',
                    'littoral', 'small', 'island', 'smallIsland', 'largeIsland'])
header = '''import java.util.*;
import rtg.api.util.noise.*;
public class LayoutOracle {
record OracleBiome(String name,float temp) {}
static OracleBiome b(String name,float temp) {return new OracleBiome(name,temp);}
final float climateWidth=1400f,biomeWidth=500f;
final PerlinNoise perlin,climateWarp;
final RwgCellNoise biomecell;
final PoissonPointNoise smallBiomePoints;
final ContinentalNoise continents;
final OracleBiome[] oceanDeep={b("DEEP_FROZEN_OCEAN",0),b("DEEP_COLD_OCEAN",.5f),b("DEEP_OCEAN",.8f),b("DEEP_LUKEWARM_OCEAN",.9f)};
final OracleBiome[] oceanShallow={b("FROZEN_OCEAN",0),b("COLD_OCEAN",.5f),b("LUKEWARM_OCEAN",.8f),b("WARM_OCEAN",.9f)};
final OracleBiome oceanShallowKelp=oceanShallow[1],oceanShallowCoral=oceanShallow[3];
final OracleBiome coastIce=b("SNOWY_BEACH",.05f),coastDunes=b("BEACH",.8f);
LayoutOracle(long seed) {
perlin=new PerlinNoise(seed);climateWarp=new PerlinNoise(seed^0xBB67AE8584CAA73BL);
biomecell=new RwgCellNoise(seed,(short)0);
smallBiomePoints=new PoissonPointNoise(seed^0x510E527FADE682D1L,1020D,4);
continents=new ContinentalNoise(seed^0x6A09E667F3BCC909L);
core[0].addAll(List.of(b("SNOWY_PLAINS",0),b("SNOWY_TAIGA",-.5f)));
core[1].addAll(List.of(b("PLAINS",.8f),b("FOREST",.7f),b("BIRCH_FOREST",.6f),b("DARK_FOREST",.7f),b("TAIGA",.25f),b("WINDSWEPT_HILLS",.2f)));
core[2].addAll(List.of(b("DESERT",2),b("SAVANNA",1.2f),b("BADLANDS",2)));
core[3].addAll(List.of(b("JUNGLE",.95f),b("SWAMP",.8f)));
core[0].add(b("SNOWY_SLOPES",-.3f));
core[1].addAll(List.of(b("FLOWER_FOREST",.7f),b("OLD_GROWTH_BIRCH_FOREST",.6f),b("OLD_GROWTH_PINE_TAIGA",.3f),b("OLD_GROWTH_SPRUCE_TAIGA",.25f),b("WINDSWEPT_FOREST",.2f),b("WINDSWEPT_GRAVELLY_HILLS",.2f),b("TAIGA_MOUNTAINS",.25f),b("DARK_FOREST_MOUNTAINS",.7f)));
core[2].addAll(List.of(b("WINDSWEPT_SAVANNA",1.1f),b("SAVANNA_PLATEAU",1),b("WOODED_BADLANDS",2),b("ERODED_BADLANDS",2)));
core[3].addAll(List.of(b("SPARSE_JUNGLE",.95f),b("JUNGLE_MOUNTAINS",.95f)));
hotBorder[0].add(b("BOREAL_BORDER",.25f));coldBorder[1].add(b("MEADOW_BORDER",.5f));
coldBorder[2].add(b("CHAPARRAL_BORDER",1.2f));
coldBorder[3].addAll(List.of(b("RAINFOREST_BORDER",.95f),b("TROPICAL_RAINFOREST_BORDER",.95f)));
veryHotBorder[0].add(b("BOREAL_CHAIN",.25f));veryColdBorder[2].add(b("CHAPARRAL_CHAIN",1.2f));
veryColdBorder[3].addAll(List.of(b("RAINFOREST_CHAIN",.95f),b("TROPICAL_RAINFOREST_CHAIN",.95f)));
small[0].add(b("ICE_SPIKES",0));small[1].add(b("SUNFLOWER_PLAINS",.8f));
smallIsland[3].add(b("MUSHROOM_FIELDS",.9f));littoral[3].add(b("MANGROVE_SWAMP",.8f));
}
'''
main = '''
public static void main(String[] args) {
for(long seed:new long[]{0,1,123456789L,-987654321L}) {
LayoutOracle l=new LayoutOracle(seed);
for(int x=-8192;x<=8192;x+=1024) for(int z=-8192;z<=8192;z+=1024) {
float shore=l.getContinentValue(x,z);float climate=l.getClimateValue(x,z);
System.out.println(seed+"\\t"+x+"\\t"+z+"\\t"+Integer.toHexString(Float.floatToIntBits(shore))+"\\t"+Integer.toHexString(Float.floatToIntBits(climate))+"\\t"+l.getClimateAt(x,z)+"\\t"+l.computeBiomeDataAt(x,z).name()+"\\t"+l.continents.getIslandSizeTier(x,z));
}
}
}
}
'''
write('LayoutOracle.java', header + constants + '\n' + fields + '\n' + methods + main)
fastutil = next((Path(os.environ.get('GRADLE_USER_HOME', r'D:/document/dev/gradle/.gradle'))
                 / 'caches/modules-2/files-2.1/it.unimi.dsi/fastutil/8.5.9').rglob('fastutil-8.5.9.jar'))
OUT.mkdir(parents=True, exist_ok=True)
subprocess.run(['javac', '-encoding', 'UTF-8', '-cp', str(fastutil), '-d', str(OUT)]
               + [str(path) for path in SRC.rglob('*.java')], check=True)
result = subprocess.run(['java', '-Xmx768m', '-cp', str(OUT) + os.pathsep + str(fastutil), 'LayoutOracle'],
                        capture_output=True, text=True, check=True)
(ROOT / 'src/test/resources/rtgc-layout-golden.tsv').write_text(
    '# Upstream ContinentalNoise + RtgBiomeLayout; explicit modern vanilla palette.\n' + result.stdout, encoding='utf-8')
paths = [UP / 'world/biome/RtgBiomeLayout.java'] + [UP / f'api/util/noise/{name}.java' for name in names]
(ROOT / 'src/test/resources/rtgc-layout-source-sha256.json').write_text(json.dumps({
    str(path.relative_to(UP)).replace('\\', '/'): hashlib.sha256(path.read_bytes()).hexdigest()
    for path in paths
}, indent=2) + '\n', encoding='utf-8')
print('Generated', len(result.stdout.splitlines()), 'independent mainland/climate/layout samples.')
