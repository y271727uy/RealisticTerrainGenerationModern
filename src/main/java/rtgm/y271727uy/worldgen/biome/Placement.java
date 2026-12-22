package rtgm.y271727uy.worldgen.biome;

/**
 * Where a biome enters the layout of its {@link Climate}. Registration order inside one pool is its selection order,
 * so adding a member shifts the share of every other member.
 */
public enum Placement {
    CORE, BORDER, COLD_BORDER, HOT_BORDER, VERY_COLD_BORDER, VERY_HOT_BORDER,
    LITTORAL, SMALL, ISLAND, SMALL_ISLAND, LARGE_ISLAND,
    /** Seas and beaches. Written landscapes replace the built-in one of their climate, automatic ones share with it. */
    OCEAN, DEEP_OCEAN, COAST
}
