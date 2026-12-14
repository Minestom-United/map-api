package net.minestom.server.map;

import net.minestom.server.map.framebuffers.DirectFramebuffer;
import net.minestom.server.map.framebuffers.Graphics2DFramebuffer;
import net.minestom.server.network.packet.server.play.MapDataPacket;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FramebufferTest {

    @Test
    void indexMath() {
        assertEquals(0, Framebuffer.index(0, 0));
        assertEquals(1, Framebuffer.index(1, 0));
        assertEquals(128, Framebuffer.index(0, 1));
        assertEquals(Framebuffer.WIDTH * Framebuffer.HEIGHT - 1,
                Framebuffer.index(127, 127));
        assertEquals(2 * 10 + 3, Framebuffer.index(3, 2, 10));
    }

    private DirectFramebuffer filledFramebuffer() {
        DirectFramebuffer framebuffer = new DirectFramebuffer();
        for (int y = 0; y < Framebuffer.HEIGHT; y++) {
            for (int x = 0; x < Framebuffer.WIDTH; x++) {
                framebuffer.set(x, y, (byte) (x + y));
            }
        }
        return framebuffer;
    }

    @Test
    void directFramebufferGetSet() {
        DirectFramebuffer framebuffer = new DirectFramebuffer();
        byte color = MapColors.GRASS.baseColor();
        framebuffer.set(10, 20, color);
        assertEquals(color, framebuffer.get(10, 20));
        assertEquals(color, framebuffer.toMapColors()[Framebuffer.index(10, 20)]);
    }

    @Test
    void fullPacket() {
        DirectFramebuffer framebuffer = filledFramebuffer();
        MapDataPacket packet = framebuffer.preparePacket(42);

        assertEquals(42, packet.mapId());
        assertEquals(0, packet.scale());
        MapDataPacket.ColorContent content = packet.colorContent();
        // columns/rows are signed bytes on the record but unsigned on the wire: 128 == (byte) -128
        assertEquals((byte) Framebuffer.WIDTH, content.columns());
        assertEquals((byte) Framebuffer.HEIGHT, content.rows());
        assertEquals(0, content.x());
        assertEquals(0, content.z());
        assertArrayEquals(framebuffer.toMapColors(), content.data());
    }

    @Test
    void partialPacket() {
        DirectFramebuffer framebuffer = filledFramebuffer();
        MapDataPacket packet = framebuffer.preparePacket(7, 10, 20, 5, 3);

        MapDataPacket.ColorContent content = packet.colorContent();
        assertEquals(5, content.columns());
        assertEquals(3, content.rows());
        assertEquals(10, content.x());
        assertEquals(20, content.z());

        byte[] expected = new byte[5 * 3];
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 5; x++) {
                expected[y * 5 + x] = (byte) ((10 + x) + (20 + y));
            }
        }
        assertArrayEquals(expected, content.data());
    }

    @Test
    void packetRejectsNegativeArguments() {
        DirectFramebuffer framebuffer = new DirectFramebuffer();
        assertThrows(IllegalArgumentException.class,
                () -> framebuffer.preparePacket(1, -1, 0, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> framebuffer.preparePacket(1, 0, 0, -1, 1));
    }

    @Test
    void graphics2DFramebufferMapsRgbToClosestColor() {
        Graphics2DFramebuffer framebuffer = new Graphics2DFramebuffer();
        framebuffer.set(3, 4, 0xFF0000); // pure red == FIRE base color
        framebuffer.set(5, 6, 0x7FB238); // GRASS base color (127, 178, 56)

        byte[] colors = framebuffer.toMapColors();
        assertEquals(MapColors.FIRE.baseColor(), colors[Framebuffer.index(3, 4)]);
        assertEquals(MapColors.GRASS.baseColor(), colors[Framebuffer.index(5, 6)]);
        assertTrue(framebuffer.getRenderer() != null);
        assertTrue(framebuffer.getBackingImage() != null);
    }
}
