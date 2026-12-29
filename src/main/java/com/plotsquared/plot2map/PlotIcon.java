package com.plotsquared.plot2map;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * An icon shown in the center of a plot.
 *
 * @param id ID the icon is registered with on the web maps
 */
record PlotIcon(String id, BufferedImage image) {

    /**
     * Size of the icon on the web map in pixels.
     */
    static final int SIZE = 16;

    /**
     * Dynmap displays images in their original size, so they have to be scaled.
     */
    BufferedImage scaledImage() {
        final BufferedImage scaled = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D graphics = scaled.createGraphics();
        graphics.drawImage(this.image.getScaledInstance(SIZE, SIZE, Image.SCALE_AREA_AVERAGING), 0, 0, null);
        graphics.dispose();
        return scaled;
    }

    static PlotIcon load(final Path folder, final String fileName) throws IOException {
        final Path file = folder.resolve(fileName);
        if (!Files.isRegularFile(file)) {
            throw new IOException("The file does not exist: " + file);
        }
        final BufferedImage image = ImageIO.read(file.toFile());
        if (image == null) {
            throw new IOException("The file is not a supported image: " + file);
        }
        return new PlotIcon("plot2map_" + fileName.replaceAll("[^A-Za-z0-9_-]", "_"), image);
    }

}
