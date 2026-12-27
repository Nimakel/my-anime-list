package com.animelist.lib;

import com.animelist.exception.ImageException;
import net.coobird.thumbnailator.Thumbnails;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/**
 * Turns an uploaded file into a picture of a reasonable size. The file is drawn anew, so nothing
 * else from it (place of shooting, hidden scripts) gets to the site.
 */
public final class PictureReader {
    private static final int MAX_SIDE = 1000;
    private static final long MAX_PIXELS = 50_000_000;
    private static final double QUALITY = 0.85;

    private PictureReader() {
    }

    public record Picture(String contentType, byte[] data) {
    }

    public static Picture read(byte[] file) {
        try {
            int side = Math.min(MAX_SIDE, longestSide(file));
            BufferedImage image = Thumbnails.of(new ByteArrayInputStream(file))
                    .size(side, side).asBufferedImage();
            boolean transparent = image.getColorModel().hasAlpha();
            ByteArrayOutputStream result = new ByteArrayOutputStream();
            Thumbnails.of(image).scale(1).outputQuality(QUALITY)
                    .outputFormat(transparent ? "png" : "jpg").toOutputStream(result);
            return new Picture(transparent ? "image/png" : "image/jpeg", result.toByteArray());
        } catch (IOException | RuntimeException e) {
            if (e instanceof ImageException known) {
                throw known;
            }
            throw unreadable();
        }
    }

    /** Reads only the header: a small file can unpack into a picture that fills all memory. */
    private static int longestSide(byte[] file) throws IOException {
        try (ImageInputStream input =
                     ImageIO.createImageInputStream(new ByteArrayInputStream(file))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw unreadable();
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if ((long) width * height > MAX_PIXELS) {
                    throw new ImageException("Изображение слишком большое: "
                            + width + " на " + height + " точек.");
                }
                return Math.max(width, height);
            } finally {
                reader.dispose();
            }
        }
    }

    private static ImageException unreadable() {
        return new ImageException("Не удалось прочитать файл. Подойдут JPEG, PNG, WebP и GIF.");
    }
}
