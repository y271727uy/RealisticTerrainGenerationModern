package rtgm.y271727uy.worldgen.feature;

/** Transient state owned by one chunk's decoration pass, never serialized or shared across worlds. */
public interface DecorationPassState {
    boolean rtgm$pondsPlaced();
    void rtgm$pondsPlaced(boolean value);
    boolean rtgm$decorationPlaced();
    void rtgm$decorationPlaced(boolean value);
}
