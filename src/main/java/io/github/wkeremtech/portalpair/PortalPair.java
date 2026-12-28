package io.github.wkeremtech.portalpair;

import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.lwjgl.glfw.GLFW;

public final class PortalPair implements ClientModInitializer {
    public static final String ID = "portal-pair";
    /** Chunks around the player that are looked through. */
    private static final int REACH = 2;
    private static final Type TYPE = new TypeToken<Map<String, List<Portal>>>() { }.getType();

    public static KeyMapping open;
    private static Map<String, List<Portal>> all = new HashMap<>();
    private static List<Component> panel = List.of();
    private static boolean warn;
    private static int ticks;
    private static int lastSaved;

    @Override
    public void onInitializeClient() {
        all = Store.load(Places.config("portals.json"), TYPE, HashMap::new);
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
        open = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.portal-pair.open", GLFW.GLFW_KEY_O, category));
        ClientTickEvents.END_CLIENT_TICK.register(PortalPair::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(ID, "panel"), PortalPair::draw);
    }

    public static List<Portal> here() {
        return all.computeIfAbsent(Places.world(), k -> new ArrayList<>());
    }

    public static void save() {
        all.values().removeIf(List::isEmpty);
        Store.save(Places.config("portals.json"), all);
    }

    public static List<Component> panel() {
        return panel;
    }

    static Component name(String dimension) {
        return Component.translatable(dimension.equals(Portal.NETHER) ? "portal-pair.nether" : "portal-pair.overworld");
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            panel = List.of();
            return;
        }
        while (open.consumeClick()) mc.setScreen(new PortalScreen(mc.screen));
        if (++ticks % 20 != 0) return;
        String dimension = Places.dimension();
        if (!dimension.equals(Portal.OVERWORLD) && !dimension.equals(Portal.NETHER)) {
            panel = List.of();
            return;
        }
        look(mc, dimension);
        panel = describe(mc, dimension);
    }

    private static void look(Minecraft mc, String dimension) {
        ChunkPos center = mc.player.chunkPosition();
        List<Portal> seen = new ArrayList<>();
        for (int cx = center.x - REACH; cx <= center.x + REACH; cx++) {
            for (int cz = center.z - REACH; cz <= center.z + REACH; cz++) {
                if (mc.level.hasChunk(cx, cz)) look(mc.level.getChunk(cx, cz), dimension, seen);
            }
        }
        List<Portal> known = here();
        // Everything in view is replaced by what is there now, so broken portals disappear.
        known.removeIf(old -> old.dimension.equals(dimension) && inView(mc, center, old));
        // Half a portal can lie outside the chunks that were looked at.
        for (Portal portal : seen) if (known.stream().noneMatch(portal::same)) known.add(portal);
        if (changed(known)) save();
    }

    private static boolean changed(List<Portal> known) {
        int sum = known.size();
        for (Portal p : known) sum = sum * 31 + p.dimension.hashCode() + p.minX * 7 + p.minY * 11 + p.minZ * 13 + p.maxX * 17 + p.maxY * 19 + p.maxZ * 23;
        boolean different = sum != lastSaved;
        lastSaved = sum;
        return different;
    }

    private static boolean inView(Minecraft mc, ChunkPos center, Portal portal) {
        for (int[] corner : new int[][] {{portal.minX >> 4, portal.minZ >> 4}, {portal.maxX >> 4, portal.maxZ >> 4}}) {
            if (Math.abs(corner[0] - center.x) > REACH || Math.abs(corner[1] - center.z) > REACH) return false;
            if (!mc.level.hasChunk(corner[0], corner[1])) return false;
        }
        return true;
    }

    private static void look(LevelChunk chunk, String dimension, List<Portal> seen) {
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            // The section's palette answers this without going through its blocks.
            if (sections[i].hasOnlyAir() || !sections[i].maybeHas(state -> state.is(Blocks.NETHER_PORTAL))) continue;
            int baseX = chunk.getPos().getMinBlockX();
            int baseY = chunk.getSectionYFromSectionIndex(i) << 4;
            int baseZ = chunk.getPos().getMinBlockZ();
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (sections[i].getBlockState(x, y, z).is(Blocks.NETHER_PORTAL)) add(seen, dimension, baseX + x, baseY + y, baseZ + z);
                    }
                }
            }
        }
    }

    private static void add(List<Portal> seen, String dimension, int x, int y, int z) {
        Portal home = null;
        for (Portal portal : new ArrayList<>(seen)) {
            if (!portal.touches(x, y, z)) continue;
            if (home == null) {
                home = portal;
                home.include(x, y, z);
            } else {
                // This block joins two parts that were found separately.
                home.include(portal.minX, portal.minY, portal.minZ);
                home.include(portal.maxX, portal.maxY, portal.maxZ);
                seen.remove(portal);
            }
        }
        if (home == null) seen.add(new Portal(dimension, x, y, z));
    }

    /** What to say about the nearest portal, if the player is next to one. */
    private static List<Component> describe(Minecraft mc, String dimension) {
        Portal near = null;
        double best = 8 * 8;
        BlockPos me = mc.player.blockPosition();
        for (Portal portal : here()) {
            if (!portal.dimension.equals(dimension)) continue;
            Portal.Spot spot = portal.spot();
            double distance = me.distToCenterSqr(spot.x(), spot.y(), spot.z());
            if (distance < best) {
                best = distance;
                near = portal;
            }
        }
        warn = false;
        if (near == null) return List.of();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("portal-pair.partner", name(Portal.other(dimension)), Portal.convert(dimension, near.spot())));
        lines.addAll(route(near));
        return lines;
    }

    static List<Component> route(Portal portal) {
        Portal there = portal.destination(here());
        if (there == null) return List.of(Component.translatable("portal-pair.new"));
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("portal-pair.links", there.spot()));
        Portal back = there.destination(here());
        if (back != null && back != portal) {
            warn = true;
            lines.add(Component.translatable("portal-pair.crossed", back.spot()).withColor(0xFF7A6B));
        } else {
            lines.add(Component.translatable("portal-pair.back").withColor(0x7CE06A));
        }
        return lines;
    }

    private static void draw(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        List<Component> lines = panel;
        if (lines.isEmpty() || mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
        int width = 0;
        for (Component line : lines) width = Math.max(width, mc.font.width(line));
        // Below the first line of the corner, where clocks and coordinates of other mods like to be.
        g.fill(4, 26, 18 + width, 32 + lines.size() * 11, 0x90101418);
        g.fill(4, 26, 6, 32 + lines.size() * 11, warn ? 0xFFFF7A6B : 0xFF9B5CF0);
        for (int i = 0; i < lines.size(); i++) g.drawString(mc.font, lines.get(i), 11, 30 + i * 11, i == 0 ? 0xFFD9B8FF : 0xFFFFFFFF);
    }
}
