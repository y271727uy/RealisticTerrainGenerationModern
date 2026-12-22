package rtgm.y271727uy.worldgen.surface;

/** RTGC cliff metric at sea level 63. */
public final class SurfaceCliff {
    public static float calcCliff(int x, int z, float[] noise, float river) {
        float cliff = 0f;

        // this is to solve a chronic problem where the edges of rivers are "cliffs"
        // Algorithm - in both x and z directions look for the *lowest* number in both x and z directions
        // Then return the higher of those two.
        int index = x * 16 + z;
        float currentNoise = noise[index];
        if (currentNoise < 64.5f && currentNoise > 61.5f) {
            // near water level
            if (river > 0.85f) {
                //near river center — avoid cliff generation on river banks
                float xUp = 0f;
                float xDown = 0f;
                float zUp = 0f;
                float zDown = 0f;
                if (x > 0) {
                    xDown = Math.abs(currentNoise - noise[(x - 1) * 16 + z]);
                }
                if (z > 0) {
                    zDown = Math.abs(currentNoise - noise[x * 16 + z - 1]);
                }
                if (x < 15) {
                    xUp = Math.abs(currentNoise - noise[(x + 1) * 16 + z]);
                }
                if (z < 15) {
                    zUp = Math.abs(currentNoise - noise[x * 16 + z + 1]);
                }
                float xCliff = Math.min(xUp, xDown);// Again, *minimum* because we are trying to ignore the river edge drop
                float zCliff = Math.min(zDown, zUp);

                return Math.max(xCliff, zCliff);
            }
        }
        if (x > 0) {
            cliff = Math.max(cliff, Math.abs(currentNoise - noise[(x - 1) * 16 + z]));
        }
        if (z > 0) {
            cliff = Math.max(cliff, Math.abs(currentNoise - noise[x * 16 + z - 1]));
        }
        if (x < 15) {
            cliff = Math.max(cliff, Math.abs(currentNoise - noise[(x + 1) * 16 + z]));
        }
        if (z < 15) {
            cliff = Math.max(cliff, Math.abs(currentNoise - noise[x * 16 + z + 1]));
        }
        return cliff;
    }

}
