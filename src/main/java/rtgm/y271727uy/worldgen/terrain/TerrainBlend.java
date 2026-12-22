package rtgm.y271727uy.worldgen.terrain;

import rtgm.y271727uy.worldgen.biome.RealisticBiome;
import rtgm.y271727uy.worldgen.biome.RealisticBiomes;
import java.util.Arrays;
import java.util.BitSet;
import rtgm.y271727uy.worldgen.TerrainNoise;

/** RTGC's four-level HUGE -> SMALL parabolic blending, with chunk-local scratch arrays. */
public final class TerrainBlend {
    private static final int sampleSize=8, sampleArraySize=21, parabolicSize=8, parabolicArraySize=17;
    private static final float[] parabolicField = new float[17*17];
    private static final float parabolicFieldTotalInv;
    static {
        float total=0;
        for(int j=-8;j<=8;j++) for(int k=-8;k<=8;k++) {
            float f=0.445f/(float)Math.sqrt(j*j+k*k+0.3F);
            parabolicField[(j+8)+(k+8)*17]=f;
            total+=f;
        }
        parabolicFieldTotalInv=1.0f/total;
    }

    public static Columns build(TerrainNoise noise, RtgTerrainLayout layout, int chunkX, int chunkZ) {
        final int chunkWorldX=chunkX*16, chunkWorldZ=chunkZ*16;
        final int hugeWidth=9, smallWidth=25;
        final int profileCount=RealisticBiomes.all().size();
        final float[][] hugeRender=new float[81][profileCount];
        final float[][] smallRender=new float[625][profileCount];
        final int[] biomeData=new int[441];
        final boolean[] present=new boolean[profileCount];
        RealisticBiome[] profiles = RealisticBiomes.all().toArray(RealisticBiome[]::new);
        int[] chainSamples = new int[biomeData.length];
        int chainSampleCount = 0;
        for(int i=0;i<21;i++) for(int j=0;j<21;j++) {
            int x=chunkWorldX-8+((i-8)*8)-8;
            int z=chunkWorldZ-8+((j-8)*8)-8;
            int id=layout.profileAt(x,z).index();
            biomeData[i*21+j]=id;
            present[id]=true;
            if (profiles[id].mountainChain()) chainSamples[chainSampleCount++] = i * sampleArraySize + j;
        }
        int[] active=new int[profileCount];
        int count=0;
        for(int i=0;i<profileCount;i++) if(present[i]) active[count++]=i;
        for (int i = -1; i < 4; i++) {
            int iBase = (i * 2 + 2) * hugeWidth;
            int iSample = i + sampleSize + 1;
            for (int j = -1; j < 4; j++) {
                int idx = iBase + (j * 2 + 2);
                float[] target = hugeRender[idx];
                clear(active, count, target);
                int jSample = j + sampleSize + 1;
                for (int k = -parabolicSize; k <= parabolicSize; k++) {
                    int rowBiome = (iSample + k) * sampleArraySize;
                    int rowWeight = (k + parabolicSize) * parabolicArraySize;
                    for (int l = -parabolicSize; l <= parabolicSize; l++) {
                        int biomeId = biomeData[rowBiome + (jSample + l)];
                        float weight = parabolicField[rowWeight + (l + parabolicSize)] * parabolicFieldTotalInv;
                        target[biomeId] += weight;
                    }
                }
            }
        }

        for (int i = 0; i < 4; i++) {
            int i2 = i * 2, i2p2 = i2 + 2, rowCenter = i2 + 1;
            int rowTop = i2 * hugeWidth, rowBottom = i2p2 * hugeWidth;
            for (int j = 0; j < 4; j++) {
                int j2 = j * 2, j2p2 = j2 + 2, colCenter = j2 + 1;
                int idx = rowCenter * hugeWidth + colCenter;
                clear(active, count, hugeRender[idx]);
                mix4(active, count, hugeRender[rowTop + j2], hugeRender[rowBottom + j2],
                        hugeRender[rowTop + j2p2], hugeRender[rowBottom + j2p2],
                        hugeRender[idx]);
            }
        }

        for (int i = 0; i < 7; i++) {
            for (int j = 0; j < 7; j++) {
                int i4 = i * 4, j4 = j * 4, smallIdx = i4 * smallWidth + j4;
                clear(active, count, smallRender[smallIdx]);
                if (((i ^ j) & 1) != 0) {
                    mix4(active, count, hugeRender[i * hugeWidth + (j + 1)], hugeRender[(i + 1) * hugeWidth + j],
                            hugeRender[(i + 1) * hugeWidth + (j + 2)], hugeRender[(i + 2) * hugeWidth + (j + 1)],
                            smallRender[smallIdx]);
                } else {
                    copy(active, count, hugeRender[(i + 1) * hugeWidth + (j + 1)], smallRender[smallIdx]);
                }
            }
        }

        for (int i = 0; i < 6; i++) {
            for (int j = 0; j < 6; j++) {
                int i4 = i * 4, j4 = j * 4;
                int targetIdx = (i4 + 2) * smallWidth + (j4 + 2);
                clear(active, count, smallRender[targetIdx]);
                mix4(active, count, smallRender[i4 * smallWidth + j4], smallRender[(i4 + 4) * smallWidth + j4],
                        smallRender[i4 * smallWidth + (j4 + 4)], smallRender[(i4 + 4) * smallWidth + (j4 + 4)],
                        smallRender[targetIdx]);
            }
        }

        for (int i = 0; i < 11; i++) {
            int i2 = i * 2, i2p2 = i2 + 2, i2p4 = i2 + 4;
            for (int j = 0; j < 11; j++) {
                if (((i ^ j) & 1) != 0) {
                    int j2 = j * 2, j2p2 = j2 + 2, j2p4 = j2 + 4;
                    int targetIdx = i2p2 * smallWidth + j2p2;
                    clear(active, count, smallRender[targetIdx]);
                    mix4(active, count, smallRender[i2 * smallWidth + j2p2], smallRender[i2p2 * smallWidth + j2],
                            smallRender[i2p2 * smallWidth + j2p4], smallRender[i2p4 * smallWidth + j2p2],
                            smallRender[targetIdx]);
                }
            }
        }

        for (int i = 0; i < 9; i++) {
            for (int j = 0; j < 9; j++) {
                int i2 = i * 2, i2p2 = i2 + 2, i2p4 = i2 + 4;
                int j2 = j * 2, j2p2 = j2 + 2, j2p4 = j2 + 4;
                int targetIdx = (i2 + 3) * smallWidth + (j2 + 3);
                clear(active, count, smallRender[targetIdx]);
                mix4(active, count, smallRender[i2p2 * smallWidth + j2p2], smallRender[i2p4 * smallWidth + j2p2],
                        smallRender[i2p2 * smallWidth + j2p4], smallRender[i2p4 * smallWidth + j2p4],
                        smallRender[targetIdx]);
            }
        }

        for (int i = 0; i < 16; i++) {
            int i3 = i + 3, i4 = i + 4, i5 = i + 5;
            for (int j = 0; j < 16; j++) {
                if (((i ^ j) & 1) != 0) {
                    int j4 = j + 4, targetIdx = i4 * smallWidth + j4;
                    clear(active, count, smallRender[targetIdx]);
                    mix4(active, count, smallRender[i3 * smallWidth + j4], smallRender[i4 * smallWidth + (j4 - 1)],
                            smallRender[i4 * smallWidth + (j4 + 1)], smallRender[i5 * smallWidth + j4],
                            smallRender[targetIdx]);
                }
            }
        }


        float[] heights=new float[256];
        float[] dryHeights=new float[256];
        float[] chainWeights=new float[256];
        VolcanoLandmark.Column[] volcanoColumns = null;
        LavaCaveLandmark.Column[] lavaCaveColumns = null;
        RealisticBiome[] surfaces=new RealisticBiome[256];
        RealisticBiome[] quartBiomes = new RealisticBiome[16];
        BitSet riverBeds = new BitSet(256);
        for(int i=0;i<16;i++) for(int j=0;j<16;j++) {
            int x=chunkWorldX+i,z=chunkWorldZ+j;
            float strength=noise.rivers().strength(x,z);
            float river=strength+1f;
            float ocean=RtgTerrainLayout.getTerrainOceanValue(layout.getContinentValue(x,z));
            float[] weights=smallRender[(i+4)*25+j+4];
            float random=Math.max(0f,Math.min(0.99999f,0.5f+noise.simplexInstance(0).noise2f(x/15f,z/15f)));
            float cumulative=0f,totalHeight=0f,chain=0f;
            int first=-1;
            RealisticBiome surface=null;
            for(int ai=0;ai<count;ai++) {
                int id=active[ai];
                float weight=weights[id];
                if(weight<=0f) continue;
                if(first<0) first=id;
                if(cumulative<=1f) {
                    cumulative+=weight;
                    if(cumulative>random) { surface=profiles[id];cumulative=2f; }
                }
                totalHeight+=profiles[id].height(noise,x,z,weight,river,ocean)*weight;
                if(profiles[id].mountainChain()) chain+=weight;
            }
            var volcano = noise.volcanoes().sample(x, z, totalHeight);
            if (volcano != null) {
                if (volcanoColumns == null) volcanoColumns = new VolcanoLandmark.Column[256];
                volcanoColumns[i * 16 + j] = volcano;
                totalHeight = volcano.height();
            } else {
                var cave = noise.lavaCaves().sample(x, z);
                if (cave != null) {
                    if (lavaCaveColumns == null) lavaCaveColumns = new LavaCaveLandmark.Column[256];
                    lavaCaveColumns[i * 16 + j] = cave;
                    totalHeight = cave.surfaceHeight(totalHeight);
                }
            }
            dryHeights[i*16+j]=totalHeight;
            chainWeights[i*16+j]=chain;
            float carved=noise.rivers().carve(x,z,strength,totalHeight);
            heights[i*16+j]=blendRiverCarving(totalHeight,carved,chain);
            surfaces[i*16+j]=surface!=null?surface:profiles[first];
            // BiomeAnalyzer repairs the provider biome after carving, before painting the bed.
            boolean quartOrigin = (i & 3) == 0 && (j & 3) == 0;
            boolean submergedRiver = heights[i*16+j] <= 61.5f && strength < -0.7f;
            if (quartOrigin || submergedRiver) {
                RealisticBiome host = layout.profileAt(x, z);
                if (quartOrigin) quartBiomes[(i >> 2) * 4 + (j >> 2)] = host;
                if (submergedRiver && host.hostsRiverBiome()) {
                    riverBeds.set(i * 16 + j);
                }
            }
        }
        return new Columns(heights,surfaces,dryHeights,chainWeights,Arrays.copyOf(chainSamples, chainSampleCount),
                volcanoColumns, lavaCaveColumns, quartBiomes, riverBeds);
    }

    /** RTGC mountain-chain river fade, in the original branch and float-operation order. */
    public static float blendRiverCarving(float uncarved,float carved,float chainWeight) {
        float fade=(chainWeight-0.35f)/0.65f;
        if(fade<=0f) return carved;
        if(fade>=1f) return uncarved;
        fade=fade*fade*(3f-2f*fade);
        return carved+(uncarved-carved)*fade;
    }

    private static void mix4(int[] active,int count,float[] a,float[] b,float[] c,float[] d,float[] out) {
        for(int i=0;i<count;i++) {int id=active[i];out[id]=(a[id]+b[id]+c[id]+d[id])*0.25f;}
    }
    private static void clear(int[] active,int count,float[] out) {
        for(int i=0;i<count;i++) out[active[i]]=0f;
    }
    private static void copy(int[] active,int count,float[] source,float[] out) {
        for(int i=0;i<count;i++) out[active[i]]=source[active[i]];
    }

    public static final class Columns {
        private final float[] heights;
        private final RealisticBiome[] surfaces;
        private final float[] dryHeights;
        private final float[] chainWeights;
        private final int[] chainSamples;
        private final VolcanoLandmark.Column[] volcanoColumns;
        private final LavaCaveLandmark.Column[] lavaCaveColumns;
        private final RealisticBiome[] quartBiomes;
        private final BitSet riverBeds;
        private Columns(float[] heights,RealisticBiome[] surfaces,float[] dryHeights,float[] chainWeights,
                        int[] chainSamples, VolcanoLandmark.Column[] volcanoColumns,
                        LavaCaveLandmark.Column[] lavaCaveColumns, RealisticBiome[] quartBiomes, BitSet riverBeds) {
            this.heights=heights;this.surfaces=surfaces;this.dryHeights=dryHeights;this.chainWeights=chainWeights;
            this.chainSamples = chainSamples;
            this.volcanoColumns = volcanoColumns;
            this.lavaCaveColumns = lavaCaveColumns;
            this.quartBiomes = quartBiomes;
            this.riverBeds = riverBeds;
        }
        public float height(int x,int z) {return heights[(x&15)*16+(z&15)];}
        public RealisticBiome surface(int x,int z) {return surfaces[(x&15)*16+(z&15)];}
        public RealisticBiome quartBiome(int blockX, int blockZ) {
            return quartBiomes[((blockX & 15) >> 2) * 4 + ((blockZ & 15) >> 2)];
        }
        public boolean riverBed(int x, int z) {
            return riverBeds.get((x & 15) * 16 + (z & 15));
        }
        public float dryHeight(int x,int z) {return dryHeights[(x&15)*16+(z&15)];}
        public float chainWeight(int x,int z) {return chainWeights[(x&15)*16+(z&15)];}

        public VolcanoLandmark.Column volcano(int x, int z) {
            return volcanoColumns == null ? null : volcanoColumns[(x & 15) * 16 + (z & 15)];
        }

        public LavaCaveLandmark.Column lavaCave(int x, int z) {
            return lavaCaveColumns == null ? null : lavaCaveColumns[(x & 15) * 16 + (z & 15)];
        }

        public float chainHost(int x, int z) {
            final int radius = 32;
            int nearestSquared = radius * radius;
            int localX = x & 15, localZ = z & 15;
            for (int sample : chainSamples) {
                // RTGC measures the distance on its local sample grid.
                int dx = (sample / sampleArraySize - sampleSize) * 8 - 8 - localX;
                int dz = (sample % sampleArraySize - sampleSize) * 8 - 8 - localZ;
                nearestSquared = Math.min(nearestSquared, dx * dx + dz * dz);
            }
            return Math.max(chainWeight(x, z), 1f - (float) Math.sqrt(nearestSquared) / radius);
        }
    }
}
