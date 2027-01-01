package nl.requios.effortlessbuilding.gametest;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import nl.requios.effortlessbuilding.buildmode.BuildModeEnum;
import nl.requios.effortlessbuilding.buildmode.BuildModes;
import nl.requios.effortlessbuilding.buildpipeline.BuildAnchor;
import nl.requios.effortlessbuilding.buildpipeline.BuildPipelineClient;
import nl.requios.effortlessbuilding.config.ServerConfig;
import nl.requios.effortlessbuilding.item.RandomizerToolData;
import nl.requios.effortlessbuilding.modifier.MirrorModifier;
import nl.requios.effortlessbuilding.modifier.ModifierServerStorage;
import nl.requios.effortlessbuilding.modifier.ModifierSystem;
import nl.requios.effortlessbuilding.modifier.RadialMirrorModifier;
import nl.requios.effortlessbuilding.screen.ClientConfigScreen;
import nl.requios.effortlessbuilding.screen.ModifiersScreen;
import nl.requios.effortlessbuilding.screen.RadialMenu;
import nl.requios.effortlessbuilding.screen.RandomizerScreen;
import nl.requios.effortlessbuilding.screen.ServerConfigScreen;
import nl.requios.effortlessbuilding.utilities.BlockSet;
import org.lwjgl.glfw.GLFWNativeWin32;
import org.lwjgl.system.windows.User32;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Plays through the mod in a real client: {@code gradlew :fabric:runClientTest} or {@code :forge:runClientTest}. Windows only, because keys and
 * mouse buttons are sent to the game window, so that they take the same way as those of a player.
 * Screenshots end up in build/clienttest/screenshots of the loader.
 */
public class ClientTest {
    private static final Logger LOG = LoggerFactory.getLogger("ClientTest");

    // Virtual key and scan code.
    private static final int[] Z = {0x5A, 0x2C}, Y = {0x59, 0x15}, CTRL = {0x11, 0x1D}, ESCAPE = {0x1B, 0x01},
            KEYPAD_ENTER = {0x0D, 0x11C}, KEYPAD_PLUS = {0x6B, 0x4E}, UP = {0x26, 0x148};

    /** Name of a world made with version 3 that has a chest with its items, to test those instead. Forge only. */
    private static final String LEGACY_WORLD = System.getProperty("effortlessbuilding.legacyworld");

    private Minecraft mc;
    private volatile int clientTicks;
    private boolean started;
    private int failures;

    /** Call at the end of every client tick. */
    public void tick(Minecraft client) {
        if (!Boolean.getBoolean("effortlessbuilding.clienttest")) return;
        clientTicks++;
        if (started || !(client.screen instanceof TitleScreen)) return;
        started = true;
        mc = client;
        Thread thread = new Thread(this::run, "Client test");
        thread.setDaemon(true);
        thread.start();
    }

    private void run() {
        try {
            if (LEGACY_WORLD != null) {
                legacyItems();
                return;
            }
            createWorld();
            buildAndUndo();
            breaking();
            anchoring();
            vanillaPlacing();
            modifiers();
            previews();
            survival();
            mining();
            randomizer();
            screens();
        } catch (Throwable t) {
            failures++;
            LOG.error("Client test crashed", t);
        } finally {
            LOG.info(failures == 0 ? "CLIENT TEST PASSED" : "CLIENT TEST FAILED, {} problems", failures);
            mc.execute(mc::stop);
        }
    }

    private void createWorld() {
        String name = "clienttest" + System.currentTimeMillis();
        mc.execute(() -> mc.createWorldOpenFlows().createFreshLevel(name,
                new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                new WorldOptions(1, false, false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions()));
        for (int i = 0; i < 600 && !client(() -> mc.player != null && mc.screen == null); i++) ticks(2);
        command("time set noon");
        command("gamerule doDaylightCycle false");
        command("gamerule doMobSpawning false");
        home();
        ticks(20);
        rightClick(); // the first simulated click does not reach the game
    }

    private void buildAndUndo() {
        hold("stone 64");
        for (BuildModeEnum mode : new BuildModeEnum[]{BuildModeEnum.FLOOR, BuildModeEnum.WALL, BuildModeEnum.CUBE, BuildModeEnum.SPHERE}) {
            mode(mode);
            shape(mode);
            Set<BlockPos> preview = preview();
            expect(preview.size() > 4, mode + " has a preview of " + preview.size() + " blocks");
            screenshot("preview_" + mode);
            rightClick();
            expect(placed(Blocks.STONE).equals(preview), mode + " places what was previewed");
            screenshot("placed_" + mode);
            key(Z);
            expect(!placed(Blocks.STONE).isEmpty(), "Z without Ctrl does nothing");
            withCtrl(Z);
            expect(placed(Blocks.STONE).isEmpty(), "Ctrl+Z undoes " + mode);
        }
        withCtrl(Y);
        expect(!placed(Blocks.STONE).isEmpty(), "Ctrl+Y redoes");
        withCtrl(Z);
        expect(placed(Blocks.STONE).isEmpty(), "Ctrl+Z undoes the redo");
    }

    private void breaking() {
        command("fill -4 -60 3 4 -58 3 minecraft:oak_planks");
        ticks(5);
        mode(BuildModeEnum.WALL);
        look(25, 15);
        leftClick();
        look(-25, -5);
        Set<BlockPos> preview = preview();
        expect(preview.size() > 4, "Breaking has a preview of " + preview.size() + " blocks");
        screenshot("preview_breaking");
        Set<BlockPos> before = placed(Blocks.OAK_PLANKS);
        leftClick();
        before.removeAll(preview);
        expect(placed(Blocks.OAK_PLANKS).equals(before), "Breaking removes what was previewed");
        command("fill -4 -60 3 4 -58 3 minecraft:air");
        ticks(5);
    }

    private void anchoring() {
        mode(BuildModeEnum.WALL);
        shape(BuildModeEnum.WALL);
        Set<BlockPos> preview = preview();
        key(KEYPAD_ENTER);
        expect(client(BuildAnchor::isActive), "The anchor key pins the preview");
        look(150, 5);
        expect(preview().equals(preview), "An anchored preview stays in place");
        look(0, 15);
        key(UP);
        Set<BlockPos> moved = new HashSet<>();
        preview.forEach(pos -> moved.add(pos.south()));
        expect(preview().equals(moved), "The arrow key moves an anchored preview");
        screenshot("anchored");
        rightClick();
        expect(placed(Blocks.STONE).equals(moved), "An anchored shape is placed where it was shown");
        withCtrl(Z);

        shape(BuildModeEnum.WALL);
        leftClick();
        expect(client(() -> BuildPipelineClient.getBuildState() == null), "Left click cancels placing");
        expect(placed(Blocks.STONE).isEmpty(), "Cancelling places nothing");
    }

    private void vanillaPlacing() {
        mode(BuildModeEnum.DISABLED);
        look(0, 40);
        rightClick();
        expect(placed(Blocks.STONE).size() == 1, "Without a build mode, one block is placed");
        leftClick();
        ticks(8);
        expect(placed(Blocks.STONE).isEmpty(), "Without a build mode, one block is broken");
    }

    private void modifiers() {
        client(() -> {
            MirrorModifier mirror = new MirrorModifier();
            mirror.originX = 0.5;
            mirror.originY = -59;
            mirror.originZ = 6.5;
            mirror.mirrorX = true;
            mirror.mirrorZ = true;
            mirror.setEnabled(true);
            mirror.setDimension("minecraft:overworld");
            RadialMirrorModifier radial = new RadialMirrorModifier();
            radial.originX = 0.5;
            radial.originY = -59;
            radial.originZ = 6.5;
            radial.setEnabled(false);
            radial.setDimension("minecraft:overworld");
            ModifierSystem.CLIENT.addModifier(mirror);
            ModifierSystem.CLIENT.addModifier(radial);
            return null;
        });
        key(KEYPAD_PLUS);
        expect(client(() -> mc.screen instanceof ModifiersScreen), "The keypad plus key opens the modifiers");
        click(mc.getWindow().getGuiScaledWidth() / 2 - 100, mc.getWindow().getGuiScaledHeight() / 2 - 88);
        screenshot("screen_modifiers");
        key(ESCAPE);
        ticks(5);
        expect(server(s -> ModifierServerStorage.getModifiers(player(s).getUUID()).getModifiers().size()) == 2, "The server received the modifiers");
        expect(client(() -> ModifierSystem.CLIENT.getModifiers().size()) == 2, "The server sent the modifiers back");

        mode(BuildModeEnum.LINE);
        look(-20, 35);
        rightClick();
        look(-45, 30);
        Set<BlockPos> preview = preview();
        screenshot("preview_mirror");
        rightClick();
        expect(preview.size() > 4 && placed(Blocks.STONE).equals(preview), "Mirrored blocks are placed as previewed");
        withCtrl(Z);
        client(() -> {
            ModifierSystem.CLIENT.getModifiers().get(0).setEnabled(false);
            ModifierSystem.CLIENT.getModifiers().get(1).setEnabled(true);
            return null;
        });
        ticks(3);
        screenshot("radial_modifier");
        client(() -> {
            ModifierSystem.CLIENT.clearModifiers();
            mc.setScreen(new ModifiersScreen());
            mc.screen.onClose();
            return null;
        });
        ticks(5);
    }

    /** Blocks with a special look, which are drawn in a different way. */
    private void previews() {
        for (String block : new String[]{"chest", "shulker_box", "white_banner", "glass", "oak_stairs", "water_bucket"}) {
            hold(block);
            mode(BuildModeEnum.FLOOR);
            shape(BuildModeEnum.FLOOR);
            screenshot("preview_" + block);
            leftClick();
        }
    }

    private void survival() {
        command("gamemode survival @a");
        hold("stone 5");
        mode(BuildModeEnum.FLOOR);
        shape(BuildModeEnum.FLOOR);
        screenshot("survival_missing_blocks");
        rightClick();
        expect(placed(Blocks.STONE).size() == 5, "In survival only the available blocks are placed");
        withCtrl(Z);
        expect(server(s -> player(s).getInventory().countItem(Items.STONE)) == 5, "Undoing returns the blocks");

        command("fill -4 -60 3 4 -58 3 minecraft:stone_bricks");
        ticks(5);
        mode(BuildModeEnum.WALL);
        look(25, 15);
        leftClick();
        look(-25, -5);
        screenshot("survival_cannot_break");
        rightClick();
        command("fill -4 -60 3 4 -58 3 minecraft:air");
        command("gamemode creative @a");
        ticks(5);
    }

    /** Blocks the mod does not break, such as those not placed by the player, can still be mined as usual. */
    private void mining() {
        command("gamemode survival @a");
        // Away from the earlier builds: the mod remembers where the player placed blocks, and breaks those itself.
        command("tp @a 60.5 -60 0.5 0 0");
        ticks(20);
        for (boolean allowBreaking : new boolean[]{true, false}) {
            server(s -> ServerConfig.INSTANCE.survivalAllowBreaking = allowBreaking);
            for (String held : new String[]{"stone 5", "air", "diamond_shovel"}) {
                hold(held);
                mode(BuildModeEnum.WALL);
                command("setblock 60 -60 3 minecraft:dirt");
                look(0, 30);
                post(0x201, 1, lastMouse);
                ticks(30);
                post(0x202, 0, lastMouse);
                ticks(6);
                expect(server(s -> s.overworld().getBlockState(new BlockPos(60, -60, 3)).isAir()), "Mining works with " + held + ", allow breaking " + allowBreaking);
            }
        }
        server(s -> ServerConfig.INSTANCE.survivalAllowBreaking = true);
        command("kill @e[type=item]");
        command("gamemode creative @a");
        home();
        ticks(20);
    }

    /** Takes the blocks out of bags that version 3 saved. */
    private void legacyItems() {
        mc.execute(() -> mc.createWorldOpenFlows().loadLevel(mc.screen, LEGACY_WORLD));
        for (int i = 0; i < 600 && !client(() -> mc.player != null && mc.screen == null); i++) ticks(2);
        expect(client(() -> mc.player != null && mc.screen == null), "The world of version 3 opens without questions");
        command("gamemode survival @a");
        command("clear @a");
        command("tp @a 0.5 -60 0.5 0 -30");
        ticks(20);
        rightClick();
        int[] sizes = {5, 9, 27};
        for (int i = 0; i < sizes.length; i++) {
            int size = sizes[i];
            command("item replace entity @a weapon.mainhand from block 0 -60 5 container." + i);
            ticks(5);
            rightClick();
            ticks(5);
            int shown = client(() -> mc.player.containerMenu.slots.subList(0, Math.min(size, mc.player.containerMenu.slots.size())).stream().mapToInt(s -> s.getItem().getCount()).sum());
            expect(client(() -> mc.screen != null && mc.player.containerMenu.slots.size() == size + 36) && shown > 0, "Bag with " + size + " slots opens with " + shown + " items");
            screenshot("legacy_bag_" + size);
            for (int slot = 0; slot < size; slot++) {
                int from = slot;
                client(() -> { mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, from, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, mc.player); return null; });
            }
            ticks(8);
            int taken = server(s -> player(s).getInventory().items.stream().mapToInt(net.minecraft.world.item.ItemStack::getCount).sum()) - 1;
            expect(taken == shown, "All " + shown + " items are taken out, got " + taken);
            expect(client(() -> mc.player.getInventory().items.stream().mapToInt(net.minecraft.world.item.ItemStack::getCount).sum()) - 1 == shown, "The client shows the same");
            key(ESCAPE);
            rightClick();
            ticks(5);
            expect(client(() -> mc.player.containerMenu.slots.subList(0, size).stream().noneMatch(net.minecraft.world.inventory.Slot::hasItem)), "The bag is empty after opening it again");
            key(ESCAPE);
            command("clear @a");
            ticks(3);
        }
        for (int i = 0; i < 9; i++) command("item replace entity @a hotbar." + i + " from block 0 -60 5 container." + i);
        ticks(5);
        expect(server(s -> player(s).getInventory().items.subList(0, 9).stream().noneMatch(net.minecraft.world.item.ItemStack::isEmpty)), "All nine items still exist");
        client(() -> { mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)); return null; });
        int left = (mc.getWindow().getGuiScaledWidth() - 176) / 2, top = (mc.getWindow().getGuiScaledHeight() - 166) / 2;
        for (int i : new int[]{0, 2, 3, 6}) {
            moveMouse(left + 16 + i * 18, top + 150);
            ticks(3);
            screenshot("legacy_tooltip_" + i);
        }
        key(ESCAPE);
    }

    private void randomizer() {
        expect(server(s -> s.getRecipeManager().byKey(new ResourceLocation("effortlessbuilding", "randomizer_tool")).isPresent()), "The recipe of the Randomizer Tool is loaded");
        hold("effortlessbuilding:randomizer_tool");
        command("item replace entity @a hotbar.1 with minecraft:stone 64");
        command("item replace entity @a hotbar.2 with minecraft:birch_planks 64");
        mode(BuildModeEnum.FLOOR);
        client(() -> { mc.options.keyShift.setDown(true); return null; });
        ticks(3);
        rightClick();
        client(() -> { mc.options.keyShift.setDown(false); return null; });
        ticks(5);
        expect(client(() -> mc.screen instanceof RandomizerScreen), "Sneak and right click opens the Randomizer Tool");
        int left = (mc.getWindow().getGuiScaledWidth() - 176) / 2, top = (mc.getWindow().getGuiScaledHeight() - 150) / 2;
        // Pick up each block from the hotbar, put it in the palette and put it back.
        for (int i = 1; i <= 2; i++) {
            click(left + 16 + i * 18, top + 134);
            click(left + 16 + i * 18 - 18, top + 44);
            click(left + 16 + i * 18, top + 134);
        }
        scroll(left + 16, top + 26, 1);
        screenshot("screen_randomizer");
        expect(server(s -> RandomizerToolData.getItems(player(s).getMainHandItem()).subList(0, 2)
                .equals(java.util.List.of(Items.STONE, Items.BIRCH_PLANKS))), "The palette is stored on the tool");
        expect(server(s -> RandomizerToolData.getRatios(player(s).getMainHandItem()).get(0)) == 2, "Scrolling changes the ratio");
        moveMouse(left + 16, top + 134);
        ticks(3);
        screenshot("tooltip_randomizer");
        key(ESCAPE);

        shape(BuildModeEnum.FLOOR);
        Set<BlockPos> preview = preview();
        screenshot("preview_randomizer");
        rightClick();
        Set<BlockPos> both = placed(Blocks.STONE);
        both.addAll(placed(Blocks.BIRCH_PLANKS));
        expect(both.equals(preview), "The Randomizer Tool places what was previewed");
        withCtrl(Z);
    }

    private void screens() {
        hold("stone 64");
        post(0x104, 0x12, 0x20380001L); // Alt down
        ticks(15);
        expect(client(() -> mc.screen instanceof RadialMenu), "Alt opens the menu");
        int x = mc.getWindow().getGuiScaledWidth() / 2, y = mc.getWindow().getGuiScaledHeight() / 2;
        moveMouse(x + 25, y - 40);
        ticks(3);
        screenshot("screen_menu");
        moveMouse(x - 108, y - 13);
        ticks(3);
        screenshot("screen_menu_button");
        moveMouse(x, y);
        post(0x105, 0x12, 0xC0380001L);
        ticks(5);
        expect(client(() -> mc.screen == null), "Releasing Alt closes the menu");

        show(new ClientConfigScreen(), "screen_client_settings");
        show(new ServerConfigScreen(), "screen_server_settings");
        int reach = ServerConfig.INSTANCE.creativeReach;
        client(() -> {
            ServerConfig changed = ServerConfig.fromJson(ServerConfig.INSTANCE.toJson());
            changed.creativeReach = reach - 1;
            nl.requios.effortlessbuilding.network.PacketHandler.sendToServer(
                    new nl.requios.effortlessbuilding.network.UpdateServerConfigC2SPacket(changed.toJson()));
            return null;
        });
        ticks(5);
        expect(ServerConfig.INSTANCE.creativeReach == reach - 1, "The server accepts changed settings");
    }

    private void show(Screen screen, String name) {
        client(() -> { mc.setScreen(screen); return null; });
        ticks(3);
        moveMouse(mc.getWindow().getGuiScaledWidth() / 2 - 120, mc.getWindow().getGuiScaledHeight() / 2 - 20);
        scroll(5, 60, -2);
        ticks(3);
        screenshot(name);
        key(ESCAPE);
        expect(client(() -> mc.screen == null), name + " closes");
    }

    // -------------------------------------------------------------------------
    // Actions
    // -------------------------------------------------------------------------

    /** Does all clicks of the shape but the last. */
    private void shape(BuildModeEnum mode) {
        look(20, 30);
        rightClick();
        look(-25, mode == BuildModeEnum.WALL ? -10 : 22);
        if (mode == BuildModeEnum.CUBE || mode == BuildModeEnum.SPHERE) {
            rightClick();
            look(-25, -5);
        }
    }

    private void mode(BuildModeEnum mode) {
        client(() -> { BuildModes.CLIENT.setBuildMode(mode); return null; });
        ticks(2);
    }

    private void home() {
        command("tp @a 0.5 -60 0.5 0 0");
    }

    private void hold(String item) {
        command("item replace entity @a weapon.mainhand with " + (item.contains(":") ? "" : "minecraft:") + item);
        ticks(4);
    }

    private void look(float yaw, float pitch) {
        client(() -> {
            mc.player.setYRot(yaw);
            mc.player.setXRot(pitch);
            return null;
        });
        ticks(3);
    }

    private void rightClick() {
        button(0x204, 0x205);
    }

    private void leftClick() {
        button(0x201, 0x202);
    }

    private void button(int down, int up) {
        post(down, 1, lastMouse);
        ticks(2);
        post(up, 0, lastMouse);
        ticks(5);
    }

    private long lastMouse;

    private void moveMouse(int guiX, int guiY) {
        double scale = mc.getWindow().getGuiScale();
        lastMouse = (long) (guiY * scale) << 16 | (long) (guiX * scale);
        post(0x200, 0, lastMouse);
        ticks(1);
    }

    private void click(int guiX, int guiY) {
        moveMouse(guiX, guiY);
        leftClick();
    }

    private void scroll(int guiX, int guiY, int steps) {
        moveMouse(guiX, guiY);
        post(0x20A, (steps * 120L) << 16, 0);
        ticks(3);
    }

    private void key(int[] key) {
        long scan = ((long) (key[1] & 0xFF) << 16) | ((key[1] & 0x100) != 0 ? 1L << 24 : 0) | 1;
        post(0x100, key[0], scan);
        ticks(2);
        post(0x101, key[0], scan | 0xC0000000L);
        ticks(4);
    }

    private void withCtrl(int[] key) {
        post(0x100, CTRL[0], 0x1D0001L);
        ticks(1);
        key(key);
        post(0x101, CTRL[0], 0xC01D0001L);
        ticks(2);
    }

    private void post(int message, long wParam, long lParam) {
        User32.PostMessage(GLFWNativeWin32.glfwGetWin32Window(mc.getWindow().getWindow()), message, wParam, lParam);
    }

    private void command(String command) {
        server(s -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), command));
    }

    // -------------------------------------------------------------------------
    // Checks
    // -------------------------------------------------------------------------

    private Set<BlockPos> preview() {
        return client(() -> {
            BlockSet blocks = BuildPipelineClient.getPreviewBlocks(mc);
            return blocks == null ? new HashSet<>() : new HashSet<>(blocks.keySet());
        });
    }

    private Set<BlockPos> placed(Block block) {
        return server(s -> {
            Set<BlockPos> result = new HashSet<>();
            for (BlockPos pos : BlockPos.betweenClosed(-30, -60, -30, 30, -30, 40)) {
                if (s.overworld().getBlockState(pos).is(block)) result.add(pos.immutable());
            }
            return result;
        });
    }

    private void expect(boolean condition, String what) {
        if (!condition) failures++;
        LOG.info("{} {}", condition ? "OK  " : "FAIL", what);
    }

    private void screenshot(String name) {
        client(() -> {
            Screenshot.grab(mc.gameDirectory, name.toLowerCase() + ".png", mc.getMainRenderTarget(), message -> {});
            return null;
        });
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private <T> T client(Supplier<T> action) {
        return mc.submit(action).join();
    }

    private <T> T server(Function<MinecraftServer, T> action) {
        MinecraftServer server = mc.getSingleplayerServer();
        return server.submit(() -> action.apply(server)).join();
    }

    /** Waits for game ticks rather than time, because the mod looks at the mouse buttons once per tick. */
    private void ticks(int ticks) {
        int end = clientTicks + ticks;
        try {
            while (clientTicks < end) Thread.sleep(5);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
