package net.minestom.server.map;

import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.map.framebuffers.Graphics2DFramebuffer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.awt.Color;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Guards the snippet from the README against API drift: the filled-map item and the
 * packet must be buildable together (sending the packet to a player is the only
 * part not exercised here).
 */
class UsageExampleTest {

    @BeforeAll
    static void initServer() {
        // ItemStack material prototypes come from the registries bound by init(),
        // exactly as in a running server (and in Minestom's own tests).
        MinecraftServer.init();
    }

    @Test
    void readmeExample() {
        int mapId = 0;
        Graphics2DFramebuffer framebuffer = new Graphics2DFramebuffer();
        var g = framebuffer.getRenderer();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 128, 128);
        g.setColor(Color.RED);
        g.fillOval(24, 24, 80, 80);

        var packet = framebuffer.preparePacket(mapId);
        assertEquals(mapId, packet.mapId());

        ItemStack item = ItemStack.builder(Material.FILLED_MAP)
                .set(DataComponents.MAP_ID, mapId)
                .build();
        assertEquals(Material.FILLED_MAP, item.material());
    }
}
