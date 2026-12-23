package dev.vramcore;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** config/vramcore.properties */
public final class Config {
    public static final boolean HALF_PBR;
    public static final boolean METER;
    public static final int MIN_ATLAS;

    static {
        Properties p = new Properties();
        Path file = FabricLoader.getInstance().getConfigDir().resolve("vramcore.properties");
        try {
            if (Files.exists(file)) {
                try (Reader r = Files.newBufferedReader(file)) { p.load(r); }
            } else {
                p.setProperty("relieve_brillo_mitad", "true");
                p.setProperty("atlas_minimo", "8192");
                p.setProperty("medidor", "true");
                try (Writer out = Files.newBufferedWriter(file)) { p.store(out, "VRAM Core"); }
            }
        } catch (IOException e) {
            System.err.println("[VRAM Core] No se pudo leer la configuracion: " + e);
        }
        HALF_PBR = Boolean.parseBoolean(p.getProperty("relieve_brillo_mitad", "true").trim());
        METER = Boolean.parseBoolean(p.getProperty("medidor", "true").trim());
        int min = 8192;
        try {
            min = Integer.parseInt(p.getProperty("atlas_minimo", "8192").trim());
        } catch (NumberFormatException e) {
            System.err.println("[VRAM Core] atlas_minimo no valido, se usa 8192");
        }
        MIN_ATLAS = min;
    }

    private Config() {}
}
