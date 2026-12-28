package io.github.wkeremtech.portalpair;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import org.junit.jupiter.api.Test;

class PortalTest {
    private static Portal overworld(int x, int y, int z) {
        return new Portal(Portal.OVERWORLD, x, y, z);
    }

    private static Portal nether(int x, int y, int z) {
        return new Portal(Portal.NETHER, x, y, z);
    }

    @Test
    void convertsLikeTheGameAlsoBelowZero() {
        assertEquals(new Portal.Spot(100, 64, -30), Portal.convert(Portal.OVERWORLD, new Portal.Spot(800, 64, -240)));
        assertEquals(new Portal.Spot(-1, 64, -1), Portal.convert(Portal.OVERWORLD, new Portal.Spot(-1, 64, -8)));
        assertEquals(new Portal.Spot(800, 64, -240), Portal.convert(Portal.NETHER, new Portal.Spot(100, 64, -30)));
    }

    @Test
    void searchesSixteenBlocksInTheNether() {
        Portal home = overworld(0, 64, 0);
        Portal inside = nether(16, 64, 0);
        Portal outside = nether(17, 64, 0);
        assertSame(inside, home.destination(List.of(inside)));
        assertNull(home.destination(List.of(outside)));
    }

    @Test
    void searchesFurtherInTheOverworld() {
        Portal hub = nether(0, 64, 0);
        assertSame(null, hub.destination(List.of(overworld(129, 64, 0))));
        Portal far = overworld(128, 64, -128);
        assertSame(far, hub.destination(List.of(far)));
    }

    @Test
    void heightDecidesBetweenClosePortals() {
        Portal home = overworld(0, 200, 0);
        Portal low = nether(0, 40, 0);
        Portal high = nether(8, 110, 0);
        assertSame(high, home.destination(List.of(low, high)));
    }

    @Test
    void findsCrossedPairs() {
        Portal first = overworld(0, 64, 0);
        Portal second = overworld(60, 64, 0);
        Portal hub = nether(5, 64, 0);
        List<Portal> all = List.of(first, second, hub);
        assertSame(hub, first.destination(all));
        assertSame(second, hub.destination(all), "40 is closer to 60 than to 0");
    }
}
