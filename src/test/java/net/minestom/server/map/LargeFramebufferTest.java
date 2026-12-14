package net.minestom.server.map;

import net.minestom.server.map.framebuffers.LargeDirectFramebuffer;
import net.minestom.server.map.framebuffers.LargeGraphics2DFramebuffer;
import net.minestom.server.network.packet.server.play.MapDataPacket;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LargeFramebufferTest {

    private LargeDirectFramebuffer patterned(int width, int height) {
        LargeDirectFramebuffer framebuffer = new LargeDirectFramebuffer(width, height);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                framebuffer.setMapColor(x, y, (byte) (x * 31 + y));
            }
        }
        return framebuffer;
    }

    @Test
    void directAccessBoundsChecked() {
        LargeDirectFramebuffer framebuffer = new LargeDirectFramebuffer(10, 10);
        framebuffer.setMapColor(9, 9, MapColors.GRASS.baseColor());
        assertEquals(MapColors.GRASS.baseColor(), framebuffer.getMapColor(9, 9));
        assertThrows(IndexOutOfBoundsException.class, () -> framebuffer.getMapColor(10, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> framebuffer.setMapColor(0, -1, (byte) 0));
    }

    @Test
    void subViewIs128Tile() {
        LargeDirectFramebuffer framebuffer = patterned(256, 128);
        byte[] view = framebuffer.createSubView(128, 0).toMapColors();
        assertEquals(128 * 128, view.length);
        for (int y = 0; y < 128; y++) {
            for (int x = 0; x < 128; x++) {
                assertEquals(framebuffer.getMapColor(128 + x, y), view[Framebuffer.index(x, y)]);
            }
        }
    }

    @Test
    void subViewOutsideIsNone() {
        LargeDirectFramebuffer framebuffer = patterned(200, 50);
        byte[] view = framebuffer.createSubView(192, 0).toMapColors();
        // x=192..199 are inside, x=200.. are outside and must be NONE.
        assertEquals(framebuffer.getMapColor(192, 0), view[Framebuffer.index(0, 0)]);
        assertEquals(MapColors.NONE.baseColor(), view[Framebuffer.index(8, 0)]);
        // y=50.. is outside entirely.
        assertEquals(MapColors.NONE.baseColor(), view[Framebuffer.index(0, 50)]);
    }

    @Test
    void fullTilePacket() {
        LargeDirectFramebuffer framebuffer = patterned(256, 256);
        MapDataPacket packet = framebuffer.preparePacket(3, 128, 128);
        MapDataPacket.ColorContent content = packet.colorContent();
        // columns/rows are signed bytes on the record but unsigned on the wire: 128 == (byte) -128
        assertEquals((byte) 128, content.columns());
        assertEquals((byte) 128, content.rows());
        assertArrayEquals(framebuffer.createSubView(128, 128).toMapColors(), content.data());
    }

    @Test
    void partialEdgeTilePacketCarriesOnlyTileBytes() {
        LargeDirectFramebuffer framebuffer = patterned(200, 130);
        MapDataPacket packet = framebuffer.preparePacket(9, 128, 64);

        MapDataPacket.ColorContent content = packet.colorContent();
        assertEquals(72, content.columns());
        assertEquals(66, content.rows());
        assertEquals(0, content.x());
        assertEquals(0, content.z());
        assertEquals(72 * 66, content.data().length);

        for (int y = 0; y < 66; y++) {
            for (int x = 0; x < 72; x++) {
                assertEquals(framebuffer.getMapColor(128 + x, 64 + y),
                        content.data()[y * 72 + x]);
            }
        }
    }

    @Test
    void packetRejectsNegativeOrigin() {
        LargeDirectFramebuffer framebuffer = patterned(10, 10);
        assertThrows(IllegalArgumentException.class, () -> framebuffer.preparePacket(1, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> framebuffer.preparePacket(1, 0, -1));
    }

    @Test
    void graphics2DLargeFramebuffer() {
        LargeGraphics2DFramebuffer framebuffer = new LargeGraphics2DFramebuffer(300, 10);
        framebuffer.set(299, 9, 0xFF0000);
        assertEquals(MapColors.FIRE.baseColor(), framebuffer.getMapColor(299, 9));
        assertEquals(300, framebuffer.width());
        // Sub-view beyond the right edge pads with NONE.
        byte[] view = framebuffer.createSubView(256, 0).toMapColors();
        assertEquals(MapColors.FIRE.baseColor(), view[Framebuffer.index(43, 9)]);
        assertEquals(MapColors.NONE.baseColor(), view[Framebuffer.index(44, 9)]);
    }
}
