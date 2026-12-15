package dev.localcapes;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * Normalises any supported cape PNG into the vanilla 64x32 layout (scaled by an integer factor).
 * Pure JDK code, no Minecraft classes. Runs once per cape selection, never per frame.
 *
 * Supported inputs:
 *  - Vanilla / OptiFine / SkinMC.net: 64x32 (or 128x64, 256x128 ...). Cape in the top-left 22x17,
 *    elytra wing in x22..46, y0..22. If the elytra area is empty one is generated from the cape.
 *  - Legacy 46x22 (and multiples): cape + elytra, no padding. Padded to 64x32.
 *  - LabyMod / laby.net: 22x17 (and multiples, e.g. 352x272): cape only. Elytra generated from the cape.
 */
public final class CapeConverter {
    private static final int MAX_WIDTH = 4096;

    public record Result(byte[] png, byte[] preview, String note) { }

    public static final int PREVIEW_W = 146, PREVIEW_H = 108;

    private CapeConverter() { }

    public static Result convert(byte[] data) throws IOException {
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(data));
        if (src == null) throw new IOException("not a valid PNG image");
        int w = src.getWidth(), h = src.getHeight();
        if (w > MAX_WIDTH) throw new IOException("image too large (max width " + MAX_WIDTH + ")");

        int s;
        String format;
        if (w % 22 == 0 && h == (w / 22) * 17) {
            s = w / 22; format = "LabyMod (22x17 cape only)";
        } else if (w % 46 == 0 && h == (w / 46) * 22) {
            s = w / 46; format = "cape+elytra (46x22)";
        } else if (w % 64 == 0 && h == w / 2) {
            s = w / 64; format = "vanilla/SkinMC (64x32)";
        } else {
            throw new IOException("unsupported size " + w + "x" + h
                    + " (use 22x17, 46x22 or 64x32, or multiples of them)");
        }

        BufferedImage out = new BufferedImage(64 * s, 32 * s, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                out.setRGB(x, y, src.getRGB(x, y));

        boolean generated = false;
        if (!hasElytra(out, s)) {
            makeElytra(out, s);
            generated = true;
        }

        return new Result(toPng(out), toPng(makePreview(out, s)),
                format + (generated ? ", elytra auto-generated" : ", elytra kept"));
    }

    /** Any visible pixel in the elytra wing area x22..46, y0..22 (scaled). */
    private static boolean hasElytra(BufferedImage img, int s) {
        for (int y = 0; y < 22 * s; y++)
            for (int x = 22 * s; x < 46 * s; x++)
                if ((img.getRGB(x, y) >>> 24) != 0) return true;
        return false;
    }

    /**
     * Paints the elytra wing (box 10x20x2 at u22,v0) from the cape's outer face (x1..11, y1..17):
     * front/back = cape face stretched 16 -> 20 tall, sides/top/bottom = cape edge pixels.
     */
    private static void makeElytra(BufferedImage img, int s) {
        int fw = 10 * s, fh = 16 * s;
        int[] face = new int[fw * fh];
        for (int y = 0; y < fh; y++)
            for (int x = 0; x < fw; x++)
                face[y * fw + x] = img.getRGB(s + x, s + y);

        for (int dy = 0; dy < 20 * s; dy++) {
            int sy = dy * 4 / 5;                              // 20 -> 16 rows, nearest neighbour
            for (int dx = 0; dx < fw; dx++) {
                int c = face[sy * fw + dx];
                img.setRGB(24 * s + dx, 2 * s + dy, c);       // front (inner) face
                img.setRGB(36 * s + dx, 2 * s + dy, c);       // back (outer) face
            }
            for (int dx = 0; dx < 2 * s; dx++) {
                img.setRGB(22 * s + dx, 2 * s + dy, face[sy * fw]);            // west side
                img.setRGB(34 * s + dx, 2 * s + dy, face[sy * fw + fw - 1]);   // east side
            }
        }
        for (int dy = 0; dy < 2 * s; dy++)
            for (int dx = 0; dx < fw; dx++) {
                img.setRGB(24 * s + dx, dy, face[dx]);                         // top
                img.setRGB(34 * s + dx, dy, face[(fh - 1) * fw + dx]);         // bottom
            }
    }

    // ---------------- preview picture for the SCape screen ----------------

    /** Back view of the cape (left) and the two elytra wings (right), nearest-neighbour upscaled. */
    private static BufferedImage makePreview(BufferedImage t, int s) {
        BufferedImage p = new BufferedImage(PREVIEW_W, PREVIEW_H, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < PREVIEW_H; y++)
            for (int x = 0; x < PREVIEW_W; x++) p.setRGB(x, y, 0x78000000);
        // cape outside face (10x16 texels) -> 60x96 at (6,6)
        for (int py = 0; py < 96; py++)
            for (int px = 0; px < 60; px++)
                blend(p, 6 + px, 6 + py, t.getRGB(s + px * s / 6, s + py * s / 6));
        // elytra wing outer face (10x20 texels) -> 30x60, left wing at (76,24), right wing mirrored at (108,24)
        for (int py = 0; py < 60; py++)
            for (int px = 0; px < 30; px++) {
                int c = t.getRGB(36 * s + px * s / 3, 2 * s + py * s / 3);
                blend(p, 76 + px, 24 + py, c);
                blend(p, 108 + (29 - px), 24 + py, c);
            }
        return p;
    }

    public static byte[] blankPreview() {
        try {
            BufferedImage p = new BufferedImage(PREVIEW_W, PREVIEW_H, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < PREVIEW_H; y++)
                for (int x = 0; x < PREVIEW_W; x++) p.setRGB(x, y, 0x78000000);
            return toPng(p);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void blend(BufferedImage dst, int x, int y, int src) {
        int a = src >>> 24;
        if (a == 0) return;
        if (a == 255) { dst.setRGB(x, y, src); return; }
        int d = dst.getRGB(x, y);
        int r = ((src >> 16 & 255) * a + (d >> 16 & 255) * (255 - a)) / 255;
        int g = ((src >> 8 & 255) * a + (d >> 8 & 255) * (255 - a)) / 255;
        int b = ((src & 255) * a + (d & 255) * (255 - a)) / 255;
        dst.setRGB(x, y, 0xFF000000 | r << 16 | g << 8 | b);
    }

    private static byte[] toPng(BufferedImage img) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", bos);
        return bos.toByteArray();
    }
}
