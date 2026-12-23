package dev.vramcore;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL45C;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Cada 30 segundos escribe config/vramcore-informe.txt. Solo consulta OpenGL. */
public final class VramMeter implements ClientModInitializer {
    private static final int INTERVAL_TICKS = 600;
    private static final int MAX_ID = 200_000;
    private static final int MAX_GAP = 20_000;
    private static final int TEXTURE_TARGET = 0x1006;
    private static final int CUBE_MAP = 0x8513;
    private static final int ATI_TEXTURE_FREE_MEMORY = 0x87FC;

    private int ticks;
    private long peak;
    private boolean disabled;

    private record Tex(int id, int width, int height, int depth, int levels, int format, long bytes) {}

    @Override
    public void onInitializeClient() {
        selfTest();
        if (!Config.METER) return;
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (disabled || ++ticks < INTERVAL_TICKS) return;
            ticks = 0;
            try {
                report();
            } catch (Exception e) {
                disabled = true;
                System.err.println("[VRAM Core] Medidor desactivado: " + e);
            }
        });
    }

    /** Solo para GitHub: carga las clases modificadas para comprobar que el cambio se aplica. */
    private static void selfTest() {
        if (!Boolean.getBoolean("vramcore.autoprueba")) return;
        try {
            ClassLoader loader = VramMeter.class.getClassLoader();
            expectInjected(Class.forName("net.irisshaders.iris.pbr.loader.AtlasPBRLoader", false, loader), 7);
            expectInjected(Class.forName("net.irisshaders.iris.pbr.loader.AtlasPBRLoader$PBRTextureAtlasSprite", false, loader), 1);
            System.out.println("[VRAM Core] AUTOPRUEBA CORRECTA "
                    + net.minecraft.client.renderer.texture.TextureAtlasSprite.class.getName()
                    + " " + net.minecraft.client.renderer.texture.TextureAtlas.class.getName());
            System.exit(0);
        } catch (Throwable t) {
            t.printStackTrace();
            System.exit(1);
        }
    }

    private static void expectInjected(Class<?> type, int expected) {
        long found = java.util.Arrays.stream(type.getDeclaredMethods())
                .filter(m -> m.getName().contains("vramcore$")).count();
        System.out.println("[VRAM Core] " + type.getSimpleName() + ": " + found + " cambios insertados");
        if (found != expected) throw new IllegalStateException("se esperaban " + expected);
    }

    private void report() throws IOException {
        if (!GL.getCapabilities().OpenGL45) {
            throw new IllegalStateException("se necesita OpenGL 4.5");
        }
        List<Tex> textures = new ArrayList<>();
        long textureBytes = 0;
        for (int id = 1, gap = 0; id < MAX_ID && gap < MAX_GAP; id++) {
            if (!GL11C.glIsTexture(id)) { gap++; continue; }
            gap = 0;
            Tex t = measure(id);
            if (t != null) { textures.add(t); textureBytes += t.bytes; }
        }
        long bufferBytes = 0;
        int buffers = 0;
        for (int id = 1, gap = 0; id < MAX_ID && gap < MAX_GAP; id++) {
            if (!GL15C.glIsBuffer(id)) { gap++; continue; }
            gap = 0;
            buffers++;
            bufferBytes += GL45C.glGetNamedBufferParameteri64(id, GL15C.GL_BUFFER_SIZE);
        }
        long renderBytes = 0;
        for (int id = 1, gap = 0; id < MAX_ID && gap < MAX_GAP; id++) {
            if (!GL30C.glIsRenderbuffer(id)) { gap++; continue; }
            gap = 0;
            renderBytes += measureRenderbuffer(id);
        }

        long total = textureBytes + bufferBytes + renderBytes;
        peak = Math.max(peak, total);
        textures.sort(Comparator.comparingLong(Tex::bytes).reversed());

        StringBuilder out = new StringBuilder("VRAM Core - 0.2.0\n");
        out.append("Relieve y brillo a la mitad: ").append(HalfPbr.summary).append('\n');
        out.append("GPU: ").append(GL11C.glGetString(GL11C.GL_RENDERER)).append('\n');
        out.append("Texturas: ").append(textures.size()).append(" = ").append(mib(textureBytes)).append('\n');
        out.append("Buffers: ").append(buffers).append(" = ").append(mib(bufferBytes)).append('\n');
        out.append("Renderbuffers: ").append(mib(renderBytes)).append('\n');
        out.append("Total contado: ").append(mib(total)).append(" (pico ").append(mib(peak)).append(")\n");
        if (GL.getCapabilities().GL_ATI_meminfo) {
            int[] free = new int[4];
            GL11C.glGetIntegerv(ATI_TEXTURE_FREE_MEMORY, free);
            out.append("Libre para texturas segun el controlador: ").append(mib(free[0] * 1024L)).append('\n');
        }
        out.append("\n40 texturas mayores (id | ancho x alto x capas | niveles | formato | MiB)\n");
        for (Tex t : textures.subList(0, Math.min(40, textures.size()))) {
            out.append(t.id).append(" | ").append(t.width).append('x').append(t.height).append('x').append(t.depth)
               .append(" | ").append(t.levels).append(" | 0x").append(Integer.toHexString(t.format))
               .append(" | ").append(mib(t.bytes)).append('\n');
        }
        Files.writeString(Path.of(FabricLoader.getInstance().getConfigDir().toString(), "vramcore-informe.txt"), out);
        drainErrors();
    }

    private static Tex measure(int id) {
        int target = GL45C.glGetTextureParameteri(id, TEXTURE_TARGET);
        long bytes = 0;
        int width = 0, height = 0, depth = 0, format = 0, levels = 0;
        for (int level = 0; level < 15; level++) {
            int w = GL45C.glGetTextureLevelParameteri(id, level, GL11C.GL_TEXTURE_WIDTH);
            if (w <= 0) break;
            int h = Math.max(1, GL45C.glGetTextureLevelParameteri(id, level, GL11C.GL_TEXTURE_HEIGHT));
            int d = Math.max(1, GL45C.glGetTextureLevelParameteri(id, level, 0x8071));
            long size;
            if (GL45C.glGetTextureLevelParameteri(id, level, 0x86A1) != 0) {
                size = GL45C.glGetTextureLevelParameteri(id, level, 0x86A0);
            } else {
                int bits = 0;
                // rojo, verde, azul, alfa, profundidad, stencil, exponente compartido
                for (int p : new int[] {0x805C, 0x805D, 0x805E, 0x805F, 0x884A, 0x88F1, 0x8C3F}) {
                    bits += GL45C.glGetTextureLevelParameteri(id, level, p);
                }
                size = (long) w * h * d * bits / 8;
            }
            int samples = Math.max(1, GL45C.glGetTextureLevelParameteri(id, level, 0x9106));
            bytes += size * samples * (target == CUBE_MAP ? 6 : 1);
            if (level == 0) {
                width = w; height = h; depth = d;
                format = GL45C.glGetTextureLevelParameteri(id, level, 0x1003);
            }
            levels++;
            if (w == 1 && h == 1) break;
        }
        return levels == 0 ? null : new Tex(id, width, height, depth, levels, format, bytes);
    }

    private static long measureRenderbuffer(int id) {
        long bits = 0;
        for (int p = 0x8D50; p <= 0x8D55; p++) {
            bits += GL45C.glGetNamedRenderbufferParameteri(id, p);
        }
        long w = GL45C.glGetNamedRenderbufferParameteri(id, 0x8D42);
        long h = GL45C.glGetNamedRenderbufferParameteri(id, 0x8D43);
        long samples = Math.max(1, GL45C.glGetNamedRenderbufferParameteri(id, 0x8CAB));
        return w * h * samples * bits / 8;
    }

    private static void drainErrors() {
        for (int i = 0; i < 32 && GL11C.glGetError() != GL11C.GL_NO_ERROR; i++) {
            // descarta errores provocados por las consultas
        }
    }

    private static String mib(long bytes) {
        return String.format(Locale.ROOT, "%.1f MiB", bytes / 1048576.0);
    }
}
