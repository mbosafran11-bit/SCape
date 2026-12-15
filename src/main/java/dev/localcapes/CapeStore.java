package dev.localcapes;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;

/**
 * Cape folder: config/localcapes/*.png. The selected cape is remembered in selected.txt.
 * Files are only touched on startup (lazily) and when you use / add / remove a cape.
 * Per-frame cost is one identity compare.
 */
public final class CapeStore {
    private static final Logger LOG = LoggerFactory.getLogger("scape");
    private static final Identifier TEX_ID = Identifier.fromNamespaceAndPath("localcapes", "cape");
    public static final Identifier PREVIEW_ID = Identifier.fromNamespaceAndPath("localcapes", "preview");

    private static boolean started;
    private static ClientAsset.Texture capeAsset;
    private static boolean textureRegistered, previewRegistered;
    private static String current = "";
    private static PlayerSkin lastIn, lastOut;

    private CapeStore() { }

    // ---------- hot path (called from the mixin every frame) ----------
    public static PlayerSkin apply(PlayerSkin in) {
        if (!started) startup();
        if (capeAsset == null || in == null) return in;
        if (in == lastIn) return lastOut;
        PlayerSkin out = new PlayerSkin(in.body(), capeAsset, capeAsset, in.model(), in.secure());
        lastIn = in;
        lastOut = out;
        return out;
    }

    // ---------- folder ----------
    public static Path dir() {
        Path d = FabricLoader.getInstance().getConfigDir().resolve("localcapes");
        try { Files.createDirectories(d); } catch (IOException ignored) { }
        return d;
    }

    public static List<String> list() {
        try (Stream<Path> s = Files.list(dir())) {
            return s.map(p -> p.getFileName().toString())
                    .filter(n -> n.toLowerCase().endsWith(".png"))
                    .map(n -> n.substring(0, n.length() - 4))
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    /** Name of the active cape, or "" when none. */
    public static String current() {
        if (!started) startup();
        return current;
    }

    // ---------- actions (return a chat/screen friendly message) ----------
    public static String use(String name) {
        Path file = dir().resolve(name + ".png");
        if (!Files.isRegularFile(file)) return "No cape named '" + name + "'";
        try {
            CapeConverter.Result r = CapeConverter.convert(Files.readAllBytes(file));
            Minecraft mc = Minecraft.getInstance();
            register(mc, TEX_ID, r.png(), textureRegistered);
            textureRegistered = true;
            register(mc, PREVIEW_ID, r.preview(), previewRegistered);
            previewRegistered = true;
            capeAsset = new ClientAsset.ResourceTexture(TEX_ID, TEX_ID);
            current = name;
            lastIn = lastOut = null;
            saveSelected(name);
            return "'" + name + "' active (" + r.note() + ")";
        } catch (Throwable t) {
            LOG.error("Failed to load cape {}", name, t);
            return "Could not load '" + name + "': " + t.getMessage();
        }
    }

    public static String off() {
        capeAsset = null;
        current = "";
        lastIn = lastOut = null;
        saveSelected("");
        Minecraft mc = Minecraft.getInstance();
        try {
            register(mc, PREVIEW_ID, CapeConverter.blankPreview(), previewRegistered);
            previewRegistered = true;
        } catch (IOException ignored) { }
        return "Cape disabled (your normal cape is back)";
    }

    /** Validates (any supported format) and copies a dropped PNG into the cape folder. */
    public static String add(Path source) {
        try {
            String fileName = source.getFileName().toString();
            if (!fileName.toLowerCase().endsWith(".png")) return "Only .png files: " + fileName;
            CapeConverter.Result r = CapeConverter.convert(Files.readAllBytes(source));   // validates
            Files.copy(source, dir().resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
            return "ADDED:" + fileName.substring(0, fileName.length() - 4) + ":" + r.note();
        } catch (Throwable t) {
            return "Rejected " + source.getFileName() + ": " + t.getMessage();
        }
    }

    public static String remove(String name) {
        try {
            Files.deleteIfExists(dir().resolve(name + ".png"));
            if (name.equals(current)) off();
            return "Removed '" + name + "'";
        } catch (IOException e) {
            return "Could not remove '" + name + "': " + e.getMessage();
        }
    }

    /** Makes sure the preview texture exists before a screen draws it. */
    public static void ensurePreview() {
        if (!started) startup();
        if (previewRegistered) return;
        try {
            register(Minecraft.getInstance(), PREVIEW_ID, CapeConverter.blankPreview(), false);
            previewRegistered = true;
        } catch (IOException ignored) { }
    }

    // ---------- internals ----------
    private static void register(Minecraft mc, Identifier id, byte[] png, boolean replace) throws IOException {
        NativeImage img = NativeImage.read(new ByteArrayInputStream(png));
        if (replace) mc.getTextureManager().release(id);
        mc.getTextureManager().register(id, new DynamicTexture(() -> "scape " + id.getPath(), img));
    }

    private static void startup() {
        started = true;
        try {
            Path sel = dir().resolve("selected.txt");
            String name = Files.isRegularFile(sel) ? Files.readString(sel).trim()
                    : (Files.isRegularFile(dir().resolve("cape.png")) ? "cape" : "");
            if (!name.isEmpty()) LOG.info(use(name));
        } catch (Throwable t) {
            LOG.error("SCape startup failed", t);
        }
    }

    private static void saveSelected(String name) {
        try { Files.writeString(dir().resolve("selected.txt"), name); } catch (IOException ignored) { }
    }
}
