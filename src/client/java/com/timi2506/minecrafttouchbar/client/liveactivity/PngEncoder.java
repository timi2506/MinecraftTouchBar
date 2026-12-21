package com.timi2506.minecrafttouchbar.client.liveactivity;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/**
 * Minimal pure-Java PNG encoder for ARGB pixel buffers.
 * Avoids java.awt / javax.imageio so macOS -XstartOnFirstThread GLFW never deadlocks.
 */
public final class PngEncoder {
    private static final byte[] PNG_SIGNATURE = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    private PngEncoder() {
    }

    public static byte[] encodeArgb(int width, int height, int[] argbPixels) {
        if (width <= 0 || height <= 0 || argbPixels == null || argbPixels.length < width * height) {
            return null;
        }
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream(height * (1 + width * 4));
            for (int y = 0; y < height; y++) {
                raw.write(0); // Filter type 0 (None)
                int rowOffset = y * width;
                for (int x = 0; x < width; x++) {
                    int argb = argbPixels[rowOffset + x];
                    raw.write((argb >>> 16) & 0xFF); // R
                    raw.write((argb >>> 8) & 0xFF);  // G
                    raw.write(argb & 0xFF);          // B
                    raw.write((argb >>> 24) & 0xFF); // A
                }
            }

            byte[] compressed = deflate(raw.toByteArray());

            ByteArrayOutputStream out = new ByteArrayOutputStream(compressed.length + 64);
            out.write(PNG_SIGNATURE);

            ByteArrayOutputStream ihdr = new ByteArrayOutputStream(13);
            DataOutputStream ihdrData = new DataOutputStream(ihdr);
            ihdrData.writeInt(width);
            ihdrData.writeInt(height);
            ihdrData.writeByte(8); // Bit depth
            ihdrData.writeByte(6); // Color type: RGBA
            ihdrData.writeByte(0); // Compression method
            ihdrData.writeByte(0); // Filter method
            ihdrData.writeByte(0); // Interlace method
            ihdrData.flush();
            writeChunk(out, new byte[]{'I', 'H', 'D', 'R'}, ihdr.toByteArray());

            writeChunk(out, new byte[]{'I', 'D', 'A', 'T'}, compressed);
            writeChunk(out, new byte[]{'I', 'E', 'N', 'D'}, new byte[0]);
            return out.toByteArray();
        } catch (IOException e) {
            return null;
        }
    }

    public static byte[] scaleAndEncodeArgb(int srcW, int srcH, int[] srcArgb, int scale) {
        if (scale <= 1) {
            return encodeArgb(srcW, srcH, srcArgb);
        }
        if (srcW <= 0 || srcH <= 0 || srcArgb == null || srcArgb.length < srcW * srcH) {
            return null;
        }
        int dstW = srcW * scale;
        int dstH = srcH * scale;
        int[] dst = new int[dstW * dstH];
        for (int y = 0; y < dstH; y++) {
            int sy = y / scale;
            int srcRow = sy * srcW;
            int dstRow = y * dstW;
            for (int x = 0; x < dstW; x++) {
                dst[dstRow + x] = srcArgb[srcRow + (x / scale)];
            }
        }
        return encodeArgb(dstW, dstH, dst);
    }

    private static byte[] deflate(byte[] input) throws IOException {
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        try {
            deflater.setInput(input);
            deflater.finish();
            ByteArrayOutputStream baos = new ByteArrayOutputStream(input.length);
            byte[] buf = new byte[4096];
            while (!deflater.finished()) {
                int count = deflater.deflate(buf);
                if (count == 0 && !deflater.finished()) {
                    break;
                }
                baos.write(buf, 0, count);
            }
            return baos.toByteArray();
        } finally {
            deflater.end();
        }
    }

    private static void writeChunk(ByteArrayOutputStream out, byte[] type, byte[] data) throws IOException {
        DataOutputStream dos = new DataOutputStream(out);
        dos.writeInt(data.length);
        dos.write(type);
        dos.write(data);

        CRC32 crc = new CRC32();
        crc.update(type);
        crc.update(data);
        dos.writeInt((int) crc.getValue());
        dos.flush();
    }
}
