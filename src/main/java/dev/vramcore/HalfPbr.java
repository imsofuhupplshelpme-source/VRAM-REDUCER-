package dev.vramcore;

/** Estado mientras Iris construye los atlas de relieve (_n) y brillo (_s). */
public final class HalfPbr {
    public static boolean active;
    public static String summary = "sin aplicar";

    private HalfPbr() {}

    public static void begin(int width, int height, int mipLevel) {
        // Con mipmaps las posiciones a la mitad no estan garantizadas: no se toca.
        active = Config.HALF_PBR && mipLevel == 0 && Math.max(width, height) >= Config.MIN_ATLAS;
        summary = active
                ? width + "x" + height + " -> " + width / 2 + "x" + height / 2
                : "sin aplicar (" + width + "x" + height + ", mipmaps " + mipLevel + ")";
        System.out.println("[VRAM Core] Relieve y brillo: " + summary);
    }

    public static int size(int value) {
        return active ? Math.max(1, value / 2) : value;
    }

    /** Posicion del hueco tal que posicion + margen quede exactamente a la mitad. */
    public static int position(int value, int padding) {
        return active ? (value + padding) / 2 - padding / 2 : value;
    }

    public static int padding(int value) {
        return active ? value / 2 : value;
    }
}
