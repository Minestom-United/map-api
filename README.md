# map-api

The Minestom Map API (`Framebuffer` and friends), restored as a standalone library.

Minestom deleted its map API in [Minestom#3341](https://github.com/Minestom/Minestom/pull/3341)
("can be entirely implemented without Minestom"), taking `net.minestom.server.map.*` with it.
This library brings those exact classes back — same packages, same class and method names — so
code written against the old in-tree API keeps compiling unchanged, just with one extra
dependency. Only the `MapDataPacket` it builds on remains in Minestom itself.

**Requires:** Java 25 and Minestom `2026.12.14a-26.4` (the version this is tested against;
`MapDataPacket`'s shape has not changed since the API was removed, so older 26.x releases
should work too).

## Installation

```kotlin
// build.gradle.kts
repositories {
    mavenCentral()
    maven("https://repo.minestom-united.dev/releases") // snapshots: .../snapshots
}

dependencies {
    implementation("dev.minestom-united:map-api:1.0.0")
}
```

```xml
<!-- pom.xml -->
<repository>
    <id>minestom-united</id>
    <url>https://repo.minestom-united.dev/snapshots</url>
</repository>
<dependency>
    <groupId>dev.minestom-united</groupId>
    <artifactId>map-api</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

Minestom itself is an `api` dependency of this library (its packet type appears in the
public signatures), so you also get Minestom transitively — pin your own version if you
want a specific one.

## Usage

A map in a Minecraft client is just an id plus a 128×128 grid of
[map color](https://minecraft.wiki/w/Map_item_format) indices. A `Framebuffer` holds that
grid and turns it into the `MapDataPacket` that updates the client's texture:

```java
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.map.MapColors;
import net.minestom.server.map.framebuffers.Graphics2DFramebuffer;

import java.awt.Color;

int mapId = 0; // you own id allocation; the filled-map item below must use the same id
Graphics2DFramebuffer framebuffer = new Graphics2DFramebuffer();
var g = framebuffer.getRenderer();
g.setColor(Color.WHITE);
g.fillRect(0, 0, 128, 128);
g.setColor(Color.RED);
g.fillOval(24, 24, 80, 80);

// Send the pixels to the client...
player.sendPacket(framebuffer.preparePacket(mapId));
// ...and give them a filled map item referencing the same map id.
player.getInventory().addItemStack(
        ItemStack.builder(Material.FILLED_MAP)
                .set(DataComponents.MAP_ID, mapId)
                .build());
```

Re-send `preparePacket(mapId)` whenever the image changes (changed pixels only, if you
like, via `preparePacket(mapId, x, y, width, height)`).

### The framebuffer implementations

| Class | What it is |
|---|---|
| `framebuffers.DirectFramebuffer` | Raw `byte[]` of map color indices. `set(x, z, color)` / `get(x, z)`. No AWT needed. |
| `framebuffers.Graphics2DFramebuffer` | A `BufferedImage` you can draw on with `getRenderer()` (`Graphics2D`) or pixel writes; RGB is converted to the closest map color by `toMapColors()`. Works headless. |
| `framebuffers.LargeDirectFramebuffer` | Arbitrary-size direct framebuffer, split into 128×128 map tiles with `createSubView(left, top)` / `preparePacket(mapId, left, top)`. |
| `framebuffers.LargeGraphics2DFramebuffer` | Same, backed by a `BufferedImage` for `Graphics2D` drawing. |

`MapColors` is the enum of the 61 base map colors, with the 0.53/0.71/0.86/1.00 brightness
multipliers (`baseColor()`, `multiply53()`, …) and `closestColor(argb)` for RGB → map-color
lookup. It is restored unchanged from Minestom, including the color table.

### Large images (multiple maps)

```java
LargeGraphics2DFramebuffer big = new LargeGraphics2DFramebuffer(256, 256);
big.getRenderer().drawImage(image, 0, 0, null);
// one filled-map item per 128x128 tile
for (int ty = 0; ty < 2; ty++) {
    for (int tx = 0; tx < 2; tx++) {
        int mapId = ty * 2 + tx;
        player.sendPacket(big.preparePacket(mapId, tx * 128, ty * 128));
    }
}
```

### Configuration

The old `ServerFlag.MAP_RGB_MAPPING` / `MAP_RGB_REDUCTION` were deleted from Minestom along
with the rest of the API. This library reads the **same system properties** directly, so
existing launch scripts keep working:

| Property | Default | Meaning |
|---|---|---|
| `minestom.map.rgbmapping` | `lazy` | RGB→map-color strategy: `lazy`, `precise` (precompute all 2²⁴ colors, ~64 MB), or `approximate` |
| `minestom.map.rgbreduction` | `10` | Component divisor for `approximate`; must be 0–255 |

## Differences from the removed upstream API

Deliberately almost none — this is a restoration, not a redesign:

* `MapColors` reads `minestom.map.rgbmapping` / `minestom.map.rgbreduction` itself instead
  of going through the deleted `ServerFlag` fields (which no longer exist). The resolved
  values are also exposed as `MapColors.mappingStrategy()` / `MapColors.colorReduction()`.
* `LargeFramebuffer.preparePacket` now sizes the packet payload to the actual tile
  (`width*height` bytes at a stride of `width`). Upstream always sent a padded 128×128
  buffer, which skews tiles at the right/bottom edge of a large framebuffer whose size is
  not a multiple of 128. Full 128×128 tiles are byte-identical to upstream.
* `Framebuffer.preparePacket` and `LargeFramebuffer.preparePacket` reject negative
  coordinates/sizes with `IllegalArgumentException` instead of `NegativeArraySizeException`
  or similar.

Everything else — packages (`net.minestom.server.map[.framebuffers]`), class and method
names, semantics — is the removed Minestom code, MIT-licensed like Minestom itself.

## Building

```sh
./gradlew test     # unit tests (framebuffers, packets, color mapping)
./gradlew build    # + sources/javadoc jars
./gradlew publishToMavenLocal
```

## License

MIT. See [LICENSE](LICENSE). Based on the Map API previously maintained in
[Minestom](https://github.com/Minestom/Minestom), removed in
[Minestom#3341](https://github.com/Minestom/Minestom/pull/3341); all credit for the
original implementation goes to its contributors.
