package net.minestom.server.map;

import net.minestom.server.network.packet.server.play.MapDataPacket;

import java.util.List;

/**
 * Framebuffer that is meant to be split in sub-framebuffers.
 * Contrary to {@link Framebuffer}, LargeFramebuffer supports sizes over 128x128 pixels.
 */
public interface LargeFramebuffer {

    int width();

    int height();

    /**
     * Returns a new {@link Framebuffer} that represent a 128x128 sub-view of this framebuffer.
     * Implementations are free (but not guaranteed) to throw exceptions if left &amp; top produces out-of-bounds coordinates.
     *
     * @param left the left coordinate of the sub view, in pixels
     * @param top  the top coordinate of the sub view, in pixels
     * @return the sub-view {@link Framebuffer}
     */
    Framebuffer createSubView(int left, int top);

    byte getMapColor(int x, int y);

    /**
     * Prepares the packet to render a 128x128 sub view of this framebuffer
     *
     * @throws IllegalArgumentException if {@code left} or {@code top} is negative
     */
    default MapDataPacket preparePacket(int mapId, int left, int top) {
        if (left < 0 || top < 0) {
            throw new IllegalArgumentException("left and top must be >= 0, got " + left + ";" + top);
        }
        final int width = Math.max(0, Math.min(width(), left + Framebuffer.WIDTH) - left);
        final int height = Math.max(0, Math.min(height(), top + Framebuffer.HEIGHT) - top);
        // Unlike upstream Minestom, which always allocated 128x128, the payload is sized
        // to the actual (possibly partial, at the right/bottom edge) tile: the packet
        // declares columns=width and rows=height, so it must carry width*height colors
        // packed with a stride of width, not 128.
        byte[] colors = new byte[width * height];
        for (int y = top; y < top + height; y++) {
            for (int x = left; x < left + width; x++) {
                final byte color = getMapColor(x, y);
                colors[Framebuffer.index(x - left, y - top, width)] = color;
            }
        }
        return new MapDataPacket(mapId, (byte) 0, false,
                false, List.of(),
                new MapDataPacket.ColorContent((byte) width, (byte) height,
                        (byte) 0, (byte) 0,
                        colors));
    }
}
