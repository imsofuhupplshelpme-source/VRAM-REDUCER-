package dev.vramcore;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Limita la memoria de video que Voxy reserva para geometria.
 * Se ejecuta una sola vez al arrancar: no tiene coste durante el juego.
 */
public final class VramCore implements PreLaunchEntrypoint {
    private static final String VOXY_PROPERTY = "voxy.geometryBufferSizeOverrideMB";
    private static final String KEY = "voxy_buffer_mb";
    private static final int DEFAULT_MB = 1024;

    @Override
    public void onPreLaunch() {
        // Un argumento de JVM puesto por el usuario tiene prioridad.
        String manual = System.getProperty(VOXY_PROPERTY);
        if (manual != null) {
            log("Voxy ya limitado por argumento de JVM: " + manual + " MB");
            return;
        }
        int mb = readLimit(FabricLoader.getInstance().getConfigDir().resolve("vramcore.properties"));
        if (mb == 0) {
            log("limite de Voxy desactivado");
            return;
        }
        System.setProperty(VOXY_PROPERTY, Integer.toString(mb));
        log("Voxy limitado a " + mb + " MB");
    }

    private static int readLimit(Path file) {
        Properties p = new Properties();
        try {
            if (Files.exists(file)) {
                try (Reader reader = Files.newBufferedReader(file)) {
                    p.load(reader);
                }
            }
            // Crea el archivo, o sustituye el de las versiones de prueba.
            if (!p.containsKey(KEY)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, "# Memoria de Voxy en MB (1024, 1536, 2048...). 0 = no limitar.\n"
                        + KEY + "=" + DEFAULT_MB + "\n");
                return DEFAULT_MB;
            }
            int mb = Integer.parseInt(p.getProperty(KEY).trim());
            if (mb == 0 || mb >= 256 && mb <= 4095) return mb;
        } catch (IOException | IllegalArgumentException e) {
            log("configuracion no valida: " + e);
            return DEFAULT_MB;
        }
        log("valor fuera de rango (256-4095), se usa " + DEFAULT_MB);
        return DEFAULT_MB;
    }

    private static void log(String message) {
        System.out.println("[VRAM Core] " + message);
    }
}
