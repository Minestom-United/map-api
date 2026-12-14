package net.minestom.server.map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MapColorsTest {

    @Test
    void multiplierIndices() {
        // NONE is ordinal 0, GRASS is ordinal 1 (see https://minecraft.wiki/w/Map_item_format)
        assertEquals(2, MapColors.NONE.baseColor());
        assertEquals(3, MapColors.NONE.multiply53());
        assertEquals(0, MapColors.NONE.multiply71());
        assertEquals(1, MapColors.NONE.multiply86());

        assertEquals((byte) ((1 << 2) + 2), MapColors.GRASS.baseColor());
        assertEquals((byte) ((1 << 2) + 3), MapColors.GRASS.multiply53());
        assertEquals((byte) (1 << 2), MapColors.GRASS.multiply71());
        assertEquals((byte) ((1 << 2) + 1), MapColors.GRASS.multiply86());
    }

    @Test
    void baseComponents() {
        assertEquals(127, MapColors.GRASS.red());
        assertEquals(178, MapColors.GRASS.green());
        assertEquals(56, MapColors.GRASS.blue());
    }

    @Test
    void closestColorMatchesExactBaseColors() {
        assertExact(MapColors.FIRE, 0xFF0000);
        assertExact(MapColors.GRASS, 0x7FB238);
        assertExact(MapColors.SNOW, 0xFFFFFF);
        assertExact(MapColors.WATER, 0x4040FF);
    }

    private void assertExact(MapColors base, int rgb) {
        MapColors.PreciseMapColor precise = MapColors.closestColor(rgb);
        assertEquals(base, precise.getBaseColor(), "rgb=0x" + Integer.toHexString(rgb));
        assertEquals(MapColors.Multiplier.x1_00, precise.getMultiplier());
        assertEquals(base.baseColor(), precise.getIndex());
        assertEquals(rgb, precise.toRGB());
    }

    @Test
    void closestColorIgnoresAlpha() {
        assertEquals(MapColors.closestColor(0xFF0000).getIndex(),
                MapColors.closestColor(0x00FF0000).getIndex());
    }

    @Test
    void closestColorNeverReturnsNone() {
        MapColors.PreciseMapColor black = MapColors.closestColor(0x000000);
        assertNotNull(black);
        // NONE is skipped when searching, so even black maps to a real color.
        org.junit.jupiter.api.Assertions.assertNotEquals(MapColors.NONE, black.getBaseColor());
    }

    @Test
    void defaultStrategyIsLazy() {
        // No -Dminestom.map.rgbmapping is set for tests.
        assertEquals(MapColors.ColorMappingStrategy.LAZY, MapColors.mappingStrategy());
        assertEquals(10, MapColors.colorReduction());
    }

    @Test
    void preciseMapColorRgbRoundTrip() {
        int rgb = MapColors.PreciseMapColor.toRGB(MapColors.SNOW, MapColors.Multiplier.x1_00);
        assertEquals(0xFFFFFF, rgb);
        int darkened = MapColors.PreciseMapColor.toRGB(MapColors.SNOW, MapColors.Multiplier.x0_53);
        assertEquals((int) (255 * 0.53), (darkened >> 16) & 0xFF);
    }
}
