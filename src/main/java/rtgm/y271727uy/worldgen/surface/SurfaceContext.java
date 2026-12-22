package rtgm.y271727uy.worldgen.surface;

import java.util.Random;
import rtgm.y271727uy.worldgen.TerrainNoise;
import rtgm.y271727uy.worldgen.noise.SimplexNoise;

/** Random state is local to a surface pass, never shared by generation workers. */
public record SurfaceContext(TerrainNoise noise, Random rand) {
    public SimplexNoise simplexInstance(int index) { return noise.simplexInstance(index); }
}
