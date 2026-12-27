package nimmerland.clientboost.cobbledex;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/**
 * A picture with quick access to its pixels. Java's own class takes every single pixel through its colour
 * conversion, although in this format it stores the very same number. Coordinates have to be inside the picture.
 */
public final class DirectImage extends BufferedImage {
    private final int[] pixels = ((DataBufferInt) getRaster().getDataBuffer()).getData();

    public DirectImage(int width, int height) {
        super(width, height, TYPE_INT_ARGB);
    }

    @Override
    public int getRGB(int x, int y) {
        return pixels[y * getWidth() + x];
    }

    @Override
    public void setRGB(int x, int y, int argb) {
        pixels[y * getWidth() + x] = argb;
    }
}
