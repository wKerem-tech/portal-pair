package io.github.wkeremtech.portalpair.test;

import io.github.wkeremtech.portalpair.Portal;
import io.github.wkeremtech.portalpair.PortalPair;
import io.github.wkeremtech.portalpair.PortalScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;

public final class PlayTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        // The test machine has no graphics card: draw little until the world is there, or nothing is left to make it.
        context.runOnClient(mc -> {
            mc.options.menuBackgroundBlurriness().set(0);
            mc.options.framerateLimit().set(10);
            mc.options.renderDistance().set(5);
            mc.options.simulationDistance().set(5);
        });
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.runOnClient(mc -> {
                mc.options.menuBackgroundBlurriness().set(5);
                mc.options.framerateLimit().set(60);
            });
            world.getClientWorld().waitForChunksRender();
            var server = world.getServer();
            BlockPos p = context.computeOnClient(mc -> mc.player.blockPosition());
            int x = p.getX();
            int y = p.getY();
            int z = p.getZ() + 5;
            server.runCommand("tp @p " + (x + 0.5) + " " + y + " " + (p.getZ() + 0.5) + " 0 0");
            server.runCommand("fill " + (x - 1) + " " + (y - 1) + " " + z + " " + (x + 2) + " " + (y + 3) + " " + z + " obsidian");
            server.runCommand("fill " + x + " " + y + " " + z + " " + (x + 1) + " " + (y + 2) + " " + z + " nether_portal[axis=x]");
            context.waitTicks(45);
            check(portals(context) == 1, "six portal blocks are one portal");
            Portal portal = context.computeOnClient(mc -> PortalPair.here().getFirst());
            check(portal.maxX - portal.minX == 1 && portal.maxY - portal.minY == 2, "with the right size");
            check(context.computeOnClient(mc -> PortalPair.panel().size()) == 2, "the other side is shown");
            context.takeScreenshot("panel");

            // Go through it for real and compare with what the game does.
            server.runCommand("gamemode creative @p");
            server.runCommand("tp @p " + (x + 1) + " " + y + " " + (z + 0.5));
            context.waitFor(mc -> mc.level != null && Portal.NETHER.equals(mc.level.dimension().identifier().toString()), 1200);
            world.getClientWorld().waitForChunksDownload();
            context.waitTicks(60);
            check(portals(context) == 2, "the portal on the other side is found");
            check(context.computeOnClient(mc -> {
                Portal.Spot target = Portal.convert(Portal.OVERWORLD, portal.spot());
                Portal there = portal.destination(PortalPair.here());
                return there != null && Math.abs(there.spot().x() - target.x()) <= 16 && Math.abs(there.spot().z() - target.z()) <= 16
                        && there.destination(PortalPair.here()) == PortalPair.here().stream().filter(q -> q.dimension.equals(Portal.OVERWORLD)).findFirst().get();
            }), "both directions agree with the game");
            context.takeScreenshot("nether");
            context.getInput().pressKey(PortalPair.open);
            context.waitForScreen(PortalScreen.class);
            context.waitTicks(3);
            context.takeScreenshot("list");
            context.getInput().typeChars("800 64 -240");
            context.waitTicks(3);
            context.takeScreenshot("convert");
            context.setScreen(() -> null);
        }
    }

    private static int portals(ClientGameTestContext context) {
        return context.computeOnClient(mc -> PortalPair.here().size());
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError("Failed: " + what);
        System.out.println("PLAYTEST ok: " + what);
    }
}
