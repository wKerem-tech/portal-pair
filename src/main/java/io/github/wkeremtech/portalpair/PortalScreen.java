package io.github.wkeremtech.portalpair;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class PortalScreen extends ListScreen {
    /** "x z" or "x y z", with spaces or commas. */
    private static final Pattern NUMBERS = Pattern.compile("(-?\\d{1,8})[ ,/]+(-?\\d{1,8})(?:[ ,/]+(-?\\d{1,8}))?");

    public PortalScreen(Screen parent) {
        super(Component.translatable("portal-pair.title"), parent, true);
    }

    @Override
    protected Component emptyText() {
        return Component.translatable("portal-pair.empty");
    }

    @Override
    protected List<Row> rows(String query) {
        List<Row> rows = new ArrayList<>();
        Matcher numbers = NUMBERS.matcher(query);
        if (numbers.matches()) {
            int x = Integer.parseInt(numbers.group(1));
            boolean height = numbers.group(3) != null;
            int y = height ? Integer.parseInt(numbers.group(2)) : 64;
            int z = Integer.parseInt(numbers.group(height ? 3 : 2));
            for (String from : List.of(Portal.OVERWORLD, Portal.NETHER)) rows.add(converted(from, new Portal.Spot(x, y, z)));
            return rows;
        }
        if (!query.isEmpty()) return rows;
        for (Portal portal : PortalPair.here()) {
            Component title = Component.translatable("portal-pair.to", PortalPair.name(portal.dimension), portal.spot());
            var detail = Component.empty();
            for (Component line : PortalPair.route(portal)) {
                if (!detail.getSiblings().isEmpty()) detail.append("  ·  ");
                detail.append(line);
            }
            rows.add(new Row(icon(portal.dimension), title, detail, () -> search(portal.spot().toString()), () -> {
                PortalPair.here().remove(portal);
                PortalPair.save();
            }));
        }
        return rows;
    }

    private Row converted(String from, Portal.Spot spot) {
        String to = Portal.other(from);
        Component title = Component.translatable("portal-pair.partner", PortalPair.name(to), Portal.convert(from, spot));
        Portal there = Portal.destination(from, spot, PortalPair.here());
        Component route = there == null ? Component.translatable("portal-pair.new") : Component.translatable("portal-pair.links", there.spot());
        return new Row(icon(to), title, Component.translatable("portal-pair.from", PortalPair.name(from)).append("  ·  ").append(route), null, null);
    }

    private static ItemStack icon(String dimension) {
        return new ItemStack(dimension.equals(Portal.NETHER) ? Items.NETHERRACK : Items.GRASS_BLOCK);
    }
}
