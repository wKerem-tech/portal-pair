package io.github.wkeremtech.portalpair;

import java.util.Collection;

/** The purple blocks of one portal, and the game's rules for where it leads. */
public final class Portal {
    public static final String OVERWORLD = "minecraft:overworld";
    public static final String NETHER = "minecraft:the_nether";

    public record Spot(int x, int y, int z) {
        @Override
        public String toString() {
            return x + " " + y + " " + z;
        }
    }

    public String dimension = "";
    public int minX;
    public int minY;
    public int minZ;
    public int maxX;
    public int maxY;
    public int maxZ;

    public Portal() {
    }

    public Portal(String dimension, int x, int y, int z) {
        this.dimension = dimension;
        minX = maxX = x;
        minY = maxY = y;
        minZ = maxZ = z;
    }

    public void include(int x, int y, int z) {
        minX = Math.min(minX, x);
        minY = Math.min(minY, y);
        minZ = Math.min(minZ, z);
        maxX = Math.max(maxX, x);
        maxY = Math.max(maxY, y);
        maxZ = Math.max(maxZ, z);
    }

    public boolean touches(int x, int y, int z) {
        return x >= minX - 1 && x <= maxX + 1 && y >= minY - 1 && y <= maxY + 1 && z >= minZ - 1 && z <= maxZ + 1;
    }

    public boolean same(Portal other) {
        return dimension.equals(other.dimension) && minX <= other.maxX && other.minX <= maxX && minY <= other.maxY
                && other.minY <= maxY && minZ <= other.maxZ && other.minZ <= maxZ;
    }

    /** Where somebody standing in the middle of the portal is. */
    public Spot spot() {
        return new Spot(Math.floorDiv(minX + maxX + 1, 2), minY, Math.floorDiv(minZ + maxZ + 1, 2));
    }

    public static String other(String dimension) {
        return dimension.equals(NETHER) ? OVERWORLD : NETHER;
    }

    /** The same place in the other dimension; the height does not change. */
    public static Spot convert(String from, Spot spot) {
        if (from.equals(NETHER)) return new Spot(spot.x * 8, spot.y, spot.z * 8);
        return new Spot(Math.floorDiv(spot.x, 8), spot.y, Math.floorDiv(spot.z, 8));
    }

    /** The portal the game would pick for somebody arriving from {@code from}, or null when it would build one. */
    public static Portal destination(String from, Spot spot, Collection<Portal> known) {
        String to = other(from);
        Spot target = convert(from, spot);
        int radius = to.equals(NETHER) ? 16 : 128;
        Portal best = null;
        long bestDistance = Long.MAX_VALUE;
        for (Portal portal : known) {
            if (!portal.dimension.equals(to)) continue;
            // The game measures to the nearest purple block.
            long dx = gap(target.x, portal.minX, portal.maxX);
            long dy = gap(target.y, portal.minY, portal.maxY);
            long dz = gap(target.z, portal.minZ, portal.maxZ);
            if (dx > radius || dz > radius) continue;
            long distance = dx * dx + dy * dy + dz * dz;
            if (distance < bestDistance || distance == bestDistance && portal.minY < best.minY) {
                best = portal;
                bestDistance = distance;
            }
        }
        return best;
    }

    public Portal destination(Collection<Portal> known) {
        return destination(dimension, spot(), known);
    }

    private static int gap(int value, int min, int max) {
        return value < min ? min - value : Math.max(0, value - max);
    }
}
