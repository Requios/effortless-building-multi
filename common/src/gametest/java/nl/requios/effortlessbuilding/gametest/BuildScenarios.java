package nl.requios.effortlessbuilding.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import nl.requios.effortlessbuilding.buildmode.BuildModeEnum;
import nl.requios.effortlessbuilding.buildmode.BuildSettings.ReplaceMode;
import nl.requios.effortlessbuilding.buildmode.ModeOptions.ActionEnum;
import nl.requios.effortlessbuilding.buildmode.ModeOptions;
import nl.requios.effortlessbuilding.buildmode.buildmodes.Circle;
import nl.requios.effortlessbuilding.buildmode.buildmodes.Cone;
import nl.requios.effortlessbuilding.buildmode.buildmodes.DiagonalLine;
import nl.requios.effortlessbuilding.buildmode.buildmodes.SlopeFloor;
import nl.requios.effortlessbuilding.buildmode.buildmodes.Sphere;
import nl.requios.effortlessbuilding.buildpipeline.BuildPipeline;
import nl.requios.effortlessbuilding.buildpipeline.RandomizerSystem;
import nl.requios.effortlessbuilding.config.ServerConfig;
import nl.requios.effortlessbuilding.config.ServerConfig.RequireTools;
import nl.requios.effortlessbuilding.item.RandomizerToolData;
import nl.requios.effortlessbuilding.item.RandomizerToolItem;
import nl.requios.effortlessbuilding.modifier.RadialMirrorModifier;
import nl.requios.effortlessbuilding.network.BreakBuildModePacket;
import nl.requios.effortlessbuilding.network.PacketHandler;
import nl.requios.effortlessbuilding.network.PlaceBuildModePacket;
import nl.requios.effortlessbuilding.platform.Services;
import nl.requios.effortlessbuilding.modifier.ArrayModifier;
import nl.requios.effortlessbuilding.modifier.ModifierServerStorage;
import nl.requios.effortlessbuilding.utilities.BlockEntry;
import nl.requios.effortlessbuilding.utilities.BlockSet;
import nl.requios.effortlessbuilding.utilities.PlacedBlockTracker;
import nl.requios.effortlessbuilding.utilities.UndoManager;
import org.apache.commons.lang3.function.TriFunction;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * In-game tests of the server side of building, shared by all loaders. Every scenario sends the same
 * packets a client would, on behalf of a fake player, and then looks at the world and the inventory.
 */
public final class BuildScenarios {

    /** Positions where another mod's protection forbids building. The loader modules hook this up. */
    public static final Set<BlockPos> PROTECTED = new java.util.HashSet<>();

    private static final BlockPos A = new BlockPos(1, 2, 1);

    private final GameTestHelper helper;
    private final ServerPlayer player;

    private BuildScenarios(GameTestHelper helper, ServerPlayer player) {
        this.helper = helper;
        this.player = player;
    }

    public static Map<String, Consumer<BuildScenarios>> all() {
        Map<String, Consumer<BuildScenarios>> tests = new LinkedHashMap<>();
        tests.put("floor_uses_one_item_per_block", BuildScenarios::floorUsesOneItemPerBlock);
        tests.put("breaking_keeps_shulker_contents", BuildScenarios::breakingKeepsShulkerContents);
        tests.put("replacing_keeps_shulker_contents", BuildScenarios::replacingKeepsShulkerContents);
        tests.put("plain_shulkers_leave_filled_ones_alone", BuildScenarios::plainShulkersLeaveFilledOnesAlone);
        tests.put("undo_and_redo_keep_shulker_contents", BuildScenarios::undoAndRedoKeepShulkerContents);
        tests.put("undoing_a_replace_does_not_duplicate", BuildScenarios::undoingAReplaceDoesNotDuplicate);
        tests.put("undoing_a_double_slab_costs_two", BuildScenarios::undoingADoubleSlabCostsTwo);
        tests.put("fences_can_be_undone", BuildScenarios::fencesCanBeUndone);
        tests.put("undoing_stripping_is_free", BuildScenarios::undoingStrippingIsFree);
        tests.put("full_inventory_drops_the_exact_rest", BuildScenarios::fullInventoryDropsTheExactRest);
        tests.put("bedrock_is_unbreakable_in_survival", BuildScenarios::bedrockIsUnbreakableInSurvival);
        tests.put("adventure_mode_cannot_build", BuildScenarios::adventureModeCannotBuild);
        tests.put("protected_blocks_cannot_be_broken", BuildScenarios::protectedBlocksCannotBeBroken);
        tests.put("ellipsoid_surface_is_correct", BuildScenarios::ellipsoidSurfaceIsCorrect);
        tests.put("radial_mirror_is_symmetric", BuildScenarios::radialMirrorIsSymmetric);
        tests.put("vertical_circle_stands_upright", BuildScenarios::verticalCircleStandsUpright);
        tests.put("vertical_cylinder_extends_sideways", BuildScenarios::verticalCylinderExtendsSideways);
        tests.put("horizontal_circle_is_unchanged", BuildScenarios::horizontalCircleIsUnchanged);
        tests.put("randomizer_places_what_was_previewed", BuildScenarios::randomizerPlacesWhatWasPreviewed);
        tests.put("shapes_have_no_gaps", BuildScenarios::shapesHaveNoGaps);
        tests.put("cone_narrows_to_a_point", BuildScenarios::coneNarrowsToAPoint);
        tests.put("hollow_cone_has_no_gaps", BuildScenarios::hollowConeHasNoGaps);
        tests.put("undo_respects_protection", BuildScenarios::undoRespectsProtection);
        tests.put("claims_are_respected", BuildScenarios::claimsAreRespected);
        tests.put("survival_limits_leave_creative_alone", BuildScenarios::survivalLimitsLeaveCreativeAlone);
        tests.put("mod_can_be_turned_off_in_survival", BuildScenarios::modCanBeTurnedOffInSurvival);
        tests.put("randomizer_places_single_blocks_when_turned_off", BuildScenarios::randomizerPlacesSingleBlocksWhenTurnedOff);
        tests.put("worn_out_tool_stops_breaking", BuildScenarios::wornOutToolStopsBreaking);
        tests.put("worn_out_tool_stops_replacing", BuildScenarios::wornOutToolStopsReplacing);
        tests.put("all_blocks_need_their_tool", BuildScenarios::allBlocksNeedTheirTool);
        tests.put("tools_wear_by_the_set_amount", BuildScenarios::toolsWearByTheSetAmount);
        tests.put("old_tool_settings_are_kept", BuildScenarios::oldToolSettingsAreKept);
        return tests;
    }

    /** Runs one scenario with default settings and a survival player, and cleans up after it. */
    public static void run(GameTestHelper helper, Function<GameTestHelper, ServerPlayer> playerFactory,
                           Consumer<BuildScenarios> scenario) {
        ServerPlayer player = playerFactory.apply(helper);
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(0, 2, 0)));
        player.setPos(at.x, at.y, at.z);
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        ServerConfig.INSTANCE.reset();
        try {
            scenario.accept(new BuildScenarios(helper, player));
        } finally {
            ServerConfig.INSTANCE.reset();
            PROTECTED.clear();
            ModifierServerStorage.setModifiers(player.getUUID(), List.of());
            UndoManager.clearPlayer(player.getUUID());
            PlacedBlockTracker.clearPlayer(player.getUUID());
        }
        helper.succeed();
    }

    // -------------------------------------------------------------------------
    // Scenarios
    // -------------------------------------------------------------------------

    private void floorUsesOneItemPerBlock() {
        hold(new ItemStack(Items.STONE, 30));
        place(BuildModeEnum.FLOOR, A, A.offset(4, 0, 4), ReplaceMode.ONLY_AIR);
        for (BlockPos pos : BlockPos.betweenClosed(A, A.offset(4, 0, 4))) expectBlock(pos, Blocks.STONE);
        expectItems(Items.STONE, 5);

        undo();
        for (BlockPos pos : BlockPos.betweenClosed(A, A.offset(4, 0, 4))) expectBlock(pos, Blocks.AIR);
        expectItems(Items.STONE, 30);

        redo();
        for (BlockPos pos : BlockPos.betweenClosed(A, A.offset(4, 0, 4))) expectBlock(pos, Blocks.STONE);
        expectItems(Items.STONE, 5);
    }

    private void breakingKeepsShulkerContents() {
        hold(filledShulker());
        place(BuildModeEnum.SINGLE, A, A, ReplaceMode.ONLY_AIR);
        expectBlock(A, Blocks.SHULKER_BOX);
        breakBlocks(BuildModeEnum.SINGLE, A, A);
        expectBlock(A, Blocks.AIR);
        expectFilledShulkers(1);
    }

    private void replacingKeepsShulkerContents() {
        hold(filledShulker());
        place(BuildModeEnum.SINGLE, A, A, ReplaceMode.ONLY_AIR);
        hold(new ItemStack(Items.STONE, 1));
        place(BuildModeEnum.SINGLE, A, A, ReplaceMode.BLOCKS_AND_AIR);
        expectBlock(A, Blocks.STONE);
        expectFilledShulkers(1);
    }

    private void plainShulkersLeaveFilledOnesAlone() {
        hold(new ItemStack(Items.SHULKER_BOX));
        player.getInventory().setItem(20, filledShulker());
        place(BuildModeEnum.LINE, A, A.east(3), ReplaceMode.ONLY_AIR);
        expectFilledShulkers(1);
        int placed = 0;
        for (int i = 0; i <= 3; i++) {
            if (helper.getBlockState(A.east(i)).is(Blocks.SHULKER_BOX)) placed++;
        }
        expect(placed == 1, "Expected 1 shulker box to be placed, got " + placed);
    }

    private void undoAndRedoKeepShulkerContents() {
        hold(filledShulker());
        place(BuildModeEnum.SINGLE, A, A, ReplaceMode.ONLY_AIR);
        undo();
        expectBlock(A, Blocks.AIR);
        expectFilledShulkers(1);
        redo();
        expectBlock(A, Blocks.SHULKER_BOX);
        expectFilledShulkers(0);
        breakBlocks(BuildModeEnum.SINGLE, A, A);
        expectFilledShulkers(1);
    }

    private void undoingAReplaceDoesNotDuplicate() {
        hold(new ItemStack(Items.DIRT, 5));
        place(BuildModeEnum.LINE, A, A.east(4), ReplaceMode.ONLY_AIR);
        hold(new ItemStack(Items.OAK_PLANKS, 5));
        place(BuildModeEnum.LINE, A, A.east(4), ReplaceMode.BLOCKS_AND_AIR);
        expectItems(Items.DIRT, 5);
        expectItems(Items.OAK_PLANKS, 0);

        undo();
        for (int i = 0; i <= 4; i++) expectBlock(A.east(i), Blocks.DIRT);
        expectItems(Items.DIRT, 0);
        expectItems(Items.OAK_PLANKS, 5);

        redo();
        for (int i = 0; i <= 4; i++) expectBlock(A.east(i), Blocks.OAK_PLANKS);
        expectItems(Items.DIRT, 5);
        expectItems(Items.OAK_PLANKS, 0);
    }

    private void undoingADoubleSlabCostsTwo() {
        helper.setBlock(A, Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE));
        track(A);
        breakBlocks(BuildModeEnum.SINGLE, A, A);
        expectItems(Items.OAK_SLAB, 2);
        undo();
        expectBlock(A, Blocks.OAK_SLAB);
        expectItems(Items.OAK_SLAB, 0);
    }

    private void fencesCanBeUndone() {
        hold(new ItemStack(Items.OAK_FENCE, 3));
        place(BuildModeEnum.LINE, A, A.east(2), ReplaceMode.ONLY_AIR);
        undo();
        for (int i = 0; i <= 2; i++) expectBlock(A.east(i), Blocks.AIR);
        expectItems(Items.OAK_FENCE, 3);
    }

    private void undoingStrippingIsFree() {
        helper.setBlock(A, Blocks.OAK_LOG);
        track(A);
        hold(new ItemStack(Items.IRON_AXE));
        place(BuildModeEnum.SINGLE, A, A, ReplaceMode.ONLY_BLOCKS);
        expectBlock(A, Blocks.STRIPPED_OAK_LOG);
        undo();
        expectBlock(A, Blocks.OAK_LOG);
        expectItems(Items.OAK_LOG, 0);
        expectItems(Items.STRIPPED_OAK_LOG, 0);
    }

    private void fullInventoryDropsTheExactRest() {
        for (int i = 0; i < 36; i++) player.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        player.getInventory().setItem(5, new ItemStack(Items.DIRT, 62));
        for (int i = 0; i <= 4; i++) {
            helper.setBlock(A.east(i), Blocks.DIRT);
            track(A.east(i));
        }
        breakBlocks(BuildModeEnum.LINE, A, A.east(4));
        expectItems(Items.DIRT, 64);
        int dropped = 0;
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                player.getBoundingBox().inflate(3))) {
            if (entity.getItem().is(Items.DIRT)) dropped += entity.getItem().getCount();
            entity.discard();
        }
        expect(dropped == 3, "Expected 3 dirt on the ground, got " + dropped);
    }

    private void bedrockIsUnbreakableInSurvival() {
        ServerConfig.INSTANCE.survivalOnlyPlacedBlocks = false;
        helper.setBlock(A, Blocks.BEDROCK);
        helper.setBlock(A.east(), Blocks.OBSIDIAN);
        breakBlocks(BuildModeEnum.LINE, A, A.east());
        expectBlock(A, Blocks.BEDROCK);
        expectBlock(A.east(), Blocks.AIR); // -1 still means: no limit for ordinary blocks

        hold(new ItemStack(Items.STONE, 1));
        place(BuildModeEnum.SINGLE, A, A, ReplaceMode.BLOCKS_AND_AIR);
        expectBlock(A, Blocks.BEDROCK);

        player.setGameMode(GameType.CREATIVE);
        breakBlocks(BuildModeEnum.SINGLE, A, A);
        expectBlock(A, Blocks.AIR);
    }

    /** The way to keep the mod out of survival while allowing it in creative. */
    private void survivalLimitsLeaveCreativeAlone() {
        ServerConfig.INSTANCE.survivalMaxBlocksPlaced = 1;
        ServerConfig.INSTANCE.survivalAllowBreaking = false;
        hold(new ItemStack(Items.STONE, 64));
        place(BuildModeEnum.FLOOR, A, A.offset(4, 0, 4), ReplaceMode.ONLY_AIR);
        expectItems(Items.STONE, 63);
        breakBlocks(BuildModeEnum.FLOOR, A, A.offset(4, 0, 4));
        expectItems(Items.STONE, 63);

        player.setGameMode(GameType.CREATIVE);
        place(BuildModeEnum.FLOOR, A, A.offset(4, 0, 4), ReplaceMode.ONLY_AIR);
        for (BlockPos pos : BlockPos.betweenClosed(A, A.offset(4, 0, 4))) expectBlock(pos, Blocks.STONE);
        breakBlocks(BuildModeEnum.FLOOR, A, A.offset(4, 0, 4));
        for (BlockPos pos : BlockPos.betweenClosed(A, A.offset(4, 0, 4))) expectBlock(pos, Blocks.AIR);
    }

    private void modCanBeTurnedOffInSurvival() {
        expect(!ServerConfig.fromJson("{\"survivalAllowed\": false}").survivalAllowed, "The setting was not loaded");
        expect(ServerConfig.fromJson("{}").survivalAllowed, "The mod is off in worlds from before the setting");
        addArray();
        hold(new ItemStack(Items.STONE, 64));
        place(BuildModeEnum.SINGLE, A, A, ReplaceMode.ONLY_AIR);
        expectRow(Blocks.STONE, 5, 2); // the block and its copy

        ServerConfig.INSTANCE.survivalAllowed = false;
        undo();
        breakBlocks(BuildModeEnum.SINGLE, A, A);
        place(BuildModeEnum.LINE, A.above(), A.above().east(4), ReplaceMode.ONLY_AIR);
        place(BuildModeEnum.DISABLED, A.above(), A.above(), ReplaceMode.ONLY_AIR);
        expectRow(Blocks.STONE, 5, 2);
        expectBlock(A.above(), Blocks.AIR);
        expectItems(Items.STONE, 62);

        // Creative is not affected, and the modifiers are still there.
        player.setGameMode(GameType.CREATIVE);
        place(BuildModeEnum.SINGLE, A.above(), A.above(), ReplaceMode.ONLY_AIR);
        expectBlock(A.above(), Blocks.STONE);
        expectBlock(A.above().east(), Blocks.STONE);
        breakBlocks(BuildModeEnum.SINGLE, A, A);
        expectRow(Blocks.STONE, 5, 0);
    }

    private void randomizerPlacesSingleBlocksWhenTurnedOff() {
        addArray();
        ServerConfig.INSTANCE.survivalAllowed = false;
        Item tool = BuiltInRegistries.ITEM.stream().filter(RandomizerToolItem.class::isInstance).findFirst().orElseThrow();
        ItemStack stack = new ItemStack(tool);
        RandomizerToolData.setConfiguration(stack, List.of(Items.STONE), List.of(1));
        hold(stack);
        player.getInventory().add(new ItemStack(Items.STONE, 64));

        place(BuildModeEnum.DISABLED, A, A, ReplaceMode.ONLY_AIR);
        expectRow(Blocks.STONE, 5, 1);
        // A client that asks for more than it may still gets one block, and never replaces anything.
        place(BuildModeEnum.LINE, A.above(), A.above().east(4), ReplaceMode.ONLY_AIR);
        expectBlock(A.above(), Blocks.STONE);
        expectBlock(A.above().east(), Blocks.AIR);
        helper.setBlock(A.east(), Blocks.DIRT);
        place(BuildModeEnum.DISABLED, A.east(), A.east(), ReplaceMode.BLOCKS_AND_AIR);
        expectBlock(A.east(), Blocks.DIRT);
        // Out of reach.
        Vec3 near = player.position();
        player.setPos(near.x, near.y + 20, near.z);
        place(BuildModeEnum.DISABLED, A.east(2), A.east(2), ReplaceMode.ONLY_AIR);
        expectBlock(A.east(2), Blocks.AIR);
        player.setPos(near.x, near.y, near.z);
        expectItems(Items.STONE, 62);
    }

    /** Copies everything one block to the east. */
    private void addArray() {
        ArrayModifier array = new ArrayModifier();
        array.setEnabled(true);
        array.setDimension(helper.getLevel().dimension().location().toString());
        ModifierServerStorage.setModifiers(player.getUUID(), List.of(array));
    }

    private void wornOutToolStopsBreaking() {
        row(Blocks.STONE, 5);
        requireTools(RequireTools.SOME, 1);
        player.getInventory().setItem(20, withUsesLeft(Items.IRON_PICKAXE, 3));
        breakBlocks(BuildModeEnum.LINE, A, A.east(4));
        expectItems(Items.COBBLESTONE, 3);
        expectItems(Items.IRON_PICKAXE, 0);
        expectRow(Blocks.STONE, 5, 2);

        // A second tool takes over from the first.
        player.getInventory().setItem(20, withUsesLeft(Items.IRON_PICKAXE, 1));
        player.getInventory().setItem(21, withUsesLeft(Items.IRON_PICKAXE, 1));
        breakBlocks(BuildModeEnum.LINE, A, A.east(4));
        expectRow(Blocks.STONE, 5, 0);
        expectItems(Items.COBBLESTONE, 5);
    }

    private void wornOutToolStopsReplacing() {
        row(Blocks.STONE, 5);
        requireTools(RequireTools.SOME, 1);
        hold(new ItemStack(Items.OAK_PLANKS, 5));
        player.getInventory().setItem(20, withUsesLeft(Items.IRON_PICKAXE, 2));
        place(BuildModeEnum.LINE, A, A.east(4), ReplaceMode.BLOCKS_AND_AIR);
        expectRow(Blocks.STONE, 5, 3);
        expectItems(Items.OAK_PLANKS, 3);
        expectItems(Items.COBBLESTONE, 2);
    }

    private void allBlocksNeedTheirTool() {
        Block[] blocks = {Blocks.OAK_PLANKS, Blocks.DIRT, Blocks.OAK_LEAVES, Blocks.GLASS};
        for (int i = 0; i < blocks.length; i++) helper.setBlock(A.east(i), blocks[i]);
        requireTools(RequireTools.ALL, 0);

        breakBlocks(BuildModeEnum.LINE, A, A.east(3));
        for (int i = 0; i < 3; i++) expectBlock(A.east(i), blocks[i]);
        expectBlock(A.east(3), Blocks.AIR); // no tool is made for glass

        player.getInventory().setItem(20, new ItemStack(Items.SHEARS));
        player.getInventory().setItem(21, new ItemStack(Items.WOODEN_AXE));
        breakBlocks(BuildModeEnum.LINE, A, A.east(3));
        expectItems(Items.OAK_LEAVES, 1);
        expectItems(Items.OAK_PLANKS, 1);
        expectBlock(A.east(), Blocks.DIRT);

        requireTools(RequireTools.SOME, 0);
        breakBlocks(BuildModeEnum.LINE, A, A.east(3));
        expectItems(Items.DIRT, 1);
    }

    private void toolsWearByTheSetAmount() {
        row(Blocks.OAK_PLANKS, 5);
        requireTools(RequireTools.OFF, 4);
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        player.getInventory().setItem(20, axe);
        breakBlocks(BuildModeEnum.LINE, A, A.east(4));
        expectItems(Items.OAK_PLANKS, 5);
        expect(axe.getDamageValue() == 20, "Expected 20 damage, got " + axe.getDamageValue());
    }

    private void oldToolSettingsAreKept() {
        ServerConfig old = ServerConfig.fromJson("{\"survivalRequireTools\": true, \"survivalUseDurability\": true, \"creativeReach\": 77}");
        expect(old.survivalRequireTools == RequireTools.SOME && old.survivalDurabilityPerBlock == 1, "Old settings were lost");
        expect(old.creativeReach == 77, "Settings after the tool settings were lost");
        ServerConfig off = ServerConfig.fromJson("{\"survivalRequireTools\": false, \"survivalUseDurability\": false}");
        expect(off.survivalRequireTools == RequireTools.OFF && off.survivalDurabilityPerBlock == 0, "Old settings were turned on");

        old.survivalRequireTools = RequireTools.ALL;
        old.survivalDurabilityPerBlock = 99;
        ServerConfig saved = ServerConfig.fromJson(old.toJson());
        expect(saved.survivalRequireTools == RequireTools.ALL && saved.survivalDurabilityPerBlock == 10, "Settings changed by saving");
    }

    private void requireTools(RequireTools requireTools, int durabilityPerBlock) {
        ServerConfig.INSTANCE.survivalOnlyPlacedBlocks = false;
        ServerConfig.INSTANCE.survivalRequireTools = requireTools;
        ServerConfig.INSTANCE.survivalDurabilityPerBlock = durabilityPerBlock;
    }

    private static ItemStack withUsesLeft(Item tool, int uses) {
        ItemStack stack = new ItemStack(tool);
        stack.setDamageValue(stack.getMaxDamage() - uses);
        return stack;
    }

    private void row(Block block, int length) {
        for (int i = 0; i < length; i++) helper.setBlock(A.east(i), block);
    }

    private void expectRow(Block block, int length, int count) {
        int actual = 0;
        for (int i = 0; i < length; i++) if (helper.getBlockState(A.east(i)).is(block)) actual++;
        expect(actual == count, "Expected " + count + " blocks left, found " + actual);
    }

    private void adventureModeCannotBuild() {
        helper.setBlock(A, Blocks.DIRT);
        track(A);
        hold(new ItemStack(Items.STONE, 1));
        player.setGameMode(GameType.ADVENTURE);
        place(BuildModeEnum.SINGLE, A.above(), A.above(), ReplaceMode.ONLY_AIR);
        breakBlocks(BuildModeEnum.SINGLE, A, A);
        expectBlock(A, Blocks.DIRT);
        expectBlock(A.above(), Blocks.AIR);
    }

    private void protectedBlocksCannotBeBroken() {
        for (int i = 0; i <= 2; i++) {
            helper.setBlock(A.east(i), Blocks.DIRT);
            track(A.east(i));
        }
        PROTECTED.add(helper.absolutePos(A.east()));
        breakBlocks(BuildModeEnum.LINE, A, A.east(2));
        expectBlock(A, Blocks.AIR);
        expectBlock(A.east(), Blocks.DIRT);
        expectBlock(A.east(2), Blocks.AIR);
        expectItems(Items.DIRT, 2);

        player.getInventory().selected = 8;
        hold(new ItemStack(Items.STONE, 1));
        place(BuildModeEnum.SINGLE, A.east(), A.east(), ReplaceMode.BLOCKS_AND_AIR);
        expectBlock(A.east(), Blocks.DIRT);
        expectItems(Items.STONE, 1);
        expectItems(Items.DIRT, 2);
    }

    /** The middle, the ends and the surface of stretched and flattened spheres. */
    private void ellipsoidSurfaceIsCorrect() {
        for (int[] size : new int[][]{{40, 20, 10}, {7, 7, 7}, {30, 3, 9}, {2, 12, 5}, {8, 1, 8}, {10, 0, 6}}) {
            for (BlockPos start : List.of(BlockPos.ZERO, new BlockPos(20_000_001, 70, -20_000_001))) {
                BlockPos end = start.offset(size[0], size[1], -size[2]);
                Set<BlockPos> full = shape(ActionEnum.FULL, () -> Sphere.getSphereBlocks(player, start.getX(), start.getY(), start.getZ(),
                        end.getX(), start.getY(), end.getZ(), end.getX(), end.getY(), end.getZ()));
                Set<BlockPos> hollow = shape(ActionEnum.HOLLOW, () -> Sphere.getSphereBlocks(player, start.getX(), start.getY(), start.getZ(),
                        end.getX(), start.getY(), end.getZ(), end.getX(), end.getY(), end.getZ()));
                String name = "sphere " + (size[0] + 1) + "x" + (size[1] + 1) + "x" + (size[2] + 1);
                expectFillsBox(name, full, start, end);
                expect(full.containsAll(hollow), "Hollow " + name + " sticks out");
                for (BlockPos pos : full) {
                    BlockPos opposite = start.offset(end).subtract(pos);
                    expect(full.contains(opposite), name + " is not symmetric at " + pos);
                    boolean visible = !full.contains(pos.north()) || !full.contains(pos.south()) || !full.contains(pos.east())
                            || !full.contains(pos.west()) || size[1] > 0 && (!full.contains(pos.above()) || !full.contains(pos.below()));
                    expect(hollow.contains(pos) == visible, "Hollow " + name + " is wrong at " + pos);
                }
            }
        }
    }

    /** Stretched circles and diagonal lines of every size are connected, and reach both corners. */
    private void shapesHaveNoGaps() {
        for (int x = 0; x <= 40; x++) {
            for (int z = -40; z <= 40; z++) {
                BlockPos end = new BlockPos(x, 0, z);
                String size = (x + 1) + "x" + (Math.abs(z) + 1);
                for (ActionEnum fill : List.of(ActionEnum.FULL, ActionEnum.HOLLOW)) {
                    Set<BlockPos> circle = shape(fill, () -> Circle.getCircleBlocks(player, 0, 0, 0, end.getX(), 0, end.getZ()));
                    expectFillsBox(fill + " circle " + size, circle, BlockPos.ZERO, end);
                    expectConnected(fill + " circle " + size, circle);
                }

                for (int y : new int[]{0, 7, -23}) {
                    List<BlockPos> line = DiagonalLine.getDiagonalLineBlocks(0, 0, 0, x, y, z);
                    int longest = Math.max(x, Math.max(Math.abs(y), Math.abs(z)));
                    expect(line.size() == longest + 1, "Diagonal line " + size + " has " + line.size() + " blocks");
                    expect(line.get(0).equals(BlockPos.ZERO) && line.get(longest).equals(end.above(y)), "Diagonal line " + size + " misses an end");
                    for (int i = 1; i <= longest; i++)
                        expect(touch(line.get(i), line.get(i - 1)), "Gap in diagonal line " + size);
                }

                // A slope covers its whole floor area, however steep it is.
                Set<BlockPos> slope = shape(ActionEnum.FULL, () -> SlopeFloor.getSlopeFloorBlocks(player, 0, 0, 0, end.getX(), 0, end.getZ(),
                        end.getX(), 12, end.getZ()));
                expectConnected("slope " + size, slope);
                Set<BlockPos> covered = new HashSet<>();
                slope.forEach(pos -> covered.add(pos.atY(0)));
                expect(covered.size() == (x + 1) * (Math.abs(z) + 1), "Slope " + size + " leaves holes");
            }
        }
    }

    private Set<BlockPos> shape(ActionEnum fill, Supplier<List<BlockPos>> blocks) {
        ModeOptions.applyForCalculation(fill, ActionEnum.CUBE_FULL, ActionEnum.SHORT_EDGE,
                ActionEnum.CIRCLE_START_CORNER, ActionEnum.HORIZONTAL);
        return new HashSet<>(blocks.get());
    }

    private void expectFillsBox(String name, Set<BlockPos> blocks, BlockPos start, BlockPos end) {
        BoundingBox box = BoundingBox.encapsulatingPositions(blocks).orElseThrow();
        expect(box.equals(BoundingBox.fromCorners(start, end)), name + " does not reach its corners: " + box);
    }

    private static boolean touch(BlockPos a, BlockPos b) {
        return !a.equals(b) && Math.abs(a.getX() - b.getX()) <= 1 && Math.abs(a.getY() - b.getY()) <= 1 && Math.abs(a.getZ() - b.getZ()) <= 1;
    }

    /** Every block can be reached from every other one, also diagonally. */
    private void expectConnected(String name, Set<BlockPos> blocks) {
        Set<BlockPos> left = new HashSet<>(blocks);
        Deque<BlockPos> open = new ArrayDeque<>();
        open.add(blocks.iterator().next());
        left.remove(open.peek());
        while (!open.isEmpty()) {
            BlockPos pos = open.poll();
            for (BlockPos next : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1)))
                if (left.remove(next)) open.add(next.immutable());
        }
        expect(left.isEmpty(), "Gap in " + name + ", loose blocks at " + left);
    }

    private void radialMirrorIsSymmetric() {
        // Both close to and far from the world origin, where rounding noise in cos/sin differs.
        for (BlockPos centre : List.of(new BlockPos(0, 70, 0), new BlockPos(5, 70, -3), new BlockPos(1000, 70, -2001))) {
            RadialMirrorModifier radial = new RadialMirrorModifier();
            radial.slices = 4;
            radial.originX = centre.getX() + 0.5;
            radial.originZ = centre.getZ() + 0.5;
            for (int dx = 1; dx <= 12; dx++) {
                for (int dz = 0; dz <= 12; dz++) {
                    BlockSet blocks = new BlockSet();
                    blocks.add(new BlockEntry(centre.offset(dx, 0, dz)));
                    radial.processBlocks(blocks, player, BuildPipeline.BuildState.PLACING);
                    Set<BlockPos> expected = Set.of(centre.offset(dx, 0, dz), centre.offset(-dz, 0, dx),
                            centre.offset(-dx, 0, -dz), centre.offset(dz, 0, -dx));
                    expect(blocks.keySet().equals(expected),
                            "Offset " + dx + "," + dz + " around " + centre.toShortString() + " gave " + blocks.keySet());
                }
            }
        }
    }

    private void verticalCircleStandsUpright() {
        hold(new ItemStack(Items.STONE, 64));
        // 5 wide and 5 high: everything but the corners.
        placeCircle(BuildModeEnum.CIRCLE, A, A.offset(0, 4, 4), null, ActionEnum.VERTICAL);
        expectDisc((a, b) -> A.offset(0, a, b));
        undo();
        placeCircle(BuildModeEnum.CIRCLE, A, A.offset(4, 4, 0), null, ActionEnum.VERTICAL);
        expectDisc((a, b) -> A.offset(a, b, 0));
        undo();
        // One block wide: a straight pillar rather than nothing at all.
        placeCircle(BuildModeEnum.CIRCLE, A, A.offset(0, 3, 0), null, ActionEnum.VERTICAL);
        for (int y = 0; y < 4; y++) expectBlock(A.offset(0, y, 0), Blocks.STONE);
        expectItems(Items.STONE, 60);
    }

    private void verticalCylinderExtendsSideways() {
        hold(new ItemStack(Items.STONE, 64));
        player.getInventory().add(new ItemStack(Items.STONE, 64));
        placeCircle(BuildModeEnum.CYLINDER, A, A.offset(0, 4, 4), A.offset(3, 4, 4), ActionEnum.VERTICAL);
        for (int x = 0; x < 4; x++) {
            int depth = x;
            expectDisc((a, b) -> A.offset(depth, a, b));
        }
        expectBlock(A.offset(4, 2, 2), Blocks.AIR);
        undo();
        placeCircle(BuildModeEnum.CYLINDER, A, A.offset(4, 4, 0), A.offset(4, 4, 2), ActionEnum.VERTICAL);
        for (int z = 0; z < 3; z++) {
            int depth = z;
            expectDisc((a, b) -> A.offset(a, b, depth));
        }
        expectBlock(A.offset(2, 2, 3), Blocks.AIR);
    }

    private void horizontalCircleIsUnchanged() {
        hold(new ItemStack(Items.STONE, 64));
        placeCircle(BuildModeEnum.CIRCLE, A, A.offset(4, 0, 4), null, ActionEnum.HORIZONTAL);
        expectDisc((a, b) -> A.offset(a, 0, b));
        for (BlockPos pos : BlockPos.betweenClosed(A.above(), A.offset(4, 1, 4))) expectBlock(pos, Blocks.AIR);
    }

    private void coneNarrowsToAPoint() {
        hold(new ItemStack(Items.STONE, 64));
        // Pointing up, down and sideways: 21 + 5 + 1 blocks.
        placeCircle(BuildModeEnum.CONE, A, A.offset(4, 0, 4), A.offset(4, 2, 4), ActionEnum.HORIZONTAL);
        expectCone((a, b, layer) -> A.offset(a, layer, b));
        undo();
        BlockPos top = A.above(4);
        placeCircle(BuildModeEnum.CONE, top, top.offset(4, 0, 4), top.offset(4, -2, 4), ActionEnum.HORIZONTAL);
        expectCone((a, b, layer) -> top.offset(a, -layer, b));
        undo();
        placeCircle(BuildModeEnum.CONE, A, A.offset(0, 4, 4), A.offset(2, 4, 4), ActionEnum.VERTICAL);
        expectCone((a, b, layer) -> A.offset(layer, a, b));
        undo();
        expectItems(Items.STONE, 64);

        // An even width ends in four blocks, because there is no single middle.
        placeCircle(BuildModeEnum.CONE, A, A.offset(3, 0, 3), A.offset(3, 3, 3), ActionEnum.HORIZONTAL);
        for (BlockPos pos : BlockPos.betweenClosed(A.above(3), A.offset(3, 3, 3))) {
            boolean middle = pos.getX() > A.getX() && pos.getX() < A.getX() + 3 && pos.getZ() > A.getZ() && pos.getZ() < A.getZ() + 3;
            expectBlock(pos, middle ? Blocks.STONE : Blocks.AIR);
        }
    }

    /** Every block of the full cone that can be seen from outside, other than from below, is also in the hollow one. */
    private void hollowConeHasNoGaps() {
        for (int size = 2; size <= 24; size++) {
            for (int height = 1; height <= 24; height++) {
                BlockPos second = new BlockPos(size, 0, size / 2 + 3);
                Set<BlockPos> full = cone(second, height, ActionEnum.FULL);
                Set<BlockPos> hollow = cone(second, height, ActionEnum.HOLLOW);
                expect(full.containsAll(hollow), "Hollow cone sticks out");
                for (BlockPos pos : full) {
                    boolean visible = !full.contains(pos.above()) || !full.contains(pos.north()) || !full.contains(pos.south())
                            || !full.contains(pos.east()) || !full.contains(pos.west());
                    expect(hollow.contains(pos) == visible, "Hollow cone " + size + "x" + height + " is wrong at " + pos);
                    expect(pos.getY() == 0 || full.contains(pos.below()), "Cone gets wider at " + pos);
                }
            }
        }
    }

    private Set<BlockPos> cone(BlockPos second, int height, ActionEnum fill) {
        ModeOptions.applyForCalculation(fill, ActionEnum.CUBE_FULL, ActionEnum.SHORT_EDGE,
                ActionEnum.CIRCLE_START_CORNER, ActionEnum.HORIZONTAL);
        return new HashSet<>(Cone.getConeBlocks(player, 0, 0, 0, second.getX(), 0, second.getZ(),
                second.getX(), height - 1, second.getZ()));
    }

    private void undoRespectsProtection() {
        hold(new ItemStack(Items.STONE, 2));
        place(BuildModeEnum.LINE, A, A.east(), ReplaceMode.ONLY_AIR);
        PROTECTED.add(helper.absolutePos(A));
        undo();
        expectBlock(A, Blocks.STONE);
        expectBlock(A.east(), Blocks.AIR);
        expectItems(Items.STONE, 1);

        player.getAbilities().instabuild = true;
        PROTECTED.clear();
        place(BuildModeEnum.SINGLE, A.above(), A.above(), ReplaceMode.ONLY_AIR);
        PROTECTED.add(helper.absolutePos(A.above()));
        undo();
        expectBlock(A.above(), Blocks.STONE);
    }

    /** Only does something when run together with Open Parties and Claims. */
    private void claimsAreRespected() {
        if (!Services.PLATFORM.isModLoaded("openpartiesandclaims")) return;
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(A);
        hold(new ItemStack(Items.OAK_LOG, 64));
        place(BuildModeEnum.SINGLE, A, A, ReplaceMode.ONLY_AIR);
        expectBlock(A, Blocks.OAK_LOG);
        try {
            claim(level, pos, UUID.randomUUID());
            undo();
            expectBlock(A, Blocks.OAK_LOG);
            place(BuildModeEnum.SINGLE, A.above(), A.above(), ReplaceMode.ONLY_AIR);
            expectBlock(A.above(), Blocks.AIR);
            breakBlocks(BuildModeEnum.SINGLE, A, A);
            expectBlock(A, Blocks.OAK_LOG);
            expectItems(Items.OAK_LOG, 63);
            hold(new ItemStack(Items.IRON_AXE));
            place(BuildModeEnum.SINGLE, A, A, ReplaceMode.BLOCKS_AND_AIR);
            expectBlock(A, Blocks.OAK_LOG);

            // The owner can do all of it.
            claim(level, pos, player.getUUID());
            place(BuildModeEnum.SINGLE, A, A, ReplaceMode.BLOCKS_AND_AIR);
            expectBlock(A, Blocks.STRIPPED_OAK_LOG);
            breakBlocks(BuildModeEnum.SINGLE, A, A);
            expectBlock(A, Blocks.AIR);
            hold(new ItemStack(Items.STONE, 1));
            place(BuildModeEnum.SINGLE, A, A, ReplaceMode.ONLY_AIR);
            expectBlock(A, Blocks.STONE);
            undo();
            expectBlock(A, Blocks.AIR);
        } finally {
            claim(level, pos, null);
        }
    }

    private static void claim(ServerLevel level, BlockPos pos, UUID owner) {
        try {
            Class<?> api = Class.forName("xaero.pac.common.server.api.OpenPACServerAPI");
            Object manager = api.getMethod("getServerClaimsManager")
                    .invoke(api.getMethod("get", net.minecraft.server.MinecraftServer.class).invoke(null, level.getServer()));
            var dimension = level.dimension().location();
            Class<?> type = Class.forName("xaero.pac.common.server.claims.api.IServerClaimsManagerAPI");
            if (owner == null) {
                type.getMethod("unclaim", dimension.getClass(), int.class, int.class)
                        .invoke(manager, dimension, pos.getX() >> 4, pos.getZ() >> 4);
            } else {
                type.getMethod("claim", dimension.getClass(), UUID.class, int.class, int.class, int.class, boolean.class)
                        .invoke(manager, dimension, owner, -1, pos.getX() >> 4, pos.getZ() >> 4, false);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private void randomizerPlacesWhatWasPreviewed() {
        Item tool = BuiltInRegistries.ITEM.stream().filter(RandomizerToolItem.class::isInstance).findFirst().orElseThrow();
        ItemStack stack = new ItemStack(tool);
        RandomizerToolData.setConfiguration(stack, List.of(Items.STONE, Items.DIRT, Items.OAK_PLANKS), List.of(1, 1, 1));
        hold(stack);
        player.getInventory().add(new ItemStack(Items.STONE, 64));
        player.getInventory().add(new ItemStack(Items.DIRT, 64));
        player.getInventory().add(new ItemStack(Items.OAK_PLANKS, 64));

        Map<BlockPos, Block> first = null;
        for (long seed : new long[]{1, 1, 2}) {
            // What the client shows for this seed, for a part of the shape and for the whole.
            Map<BlockPos, Block> part = previewRandomizer(seed, A.offset(2, 0, 4));
            Map<BlockPos, Block> whole = previewRandomizer(seed, A.offset(4, 0, 4));
            part.forEach((pos, block) -> expect(whole.get(pos) == block, "Preview changed while the shape grew"));

            BlockPos start = helper.absolutePos(A);
            PacketHandler.handlePlaceBuildMode(new PlaceBuildModePacket(BuildModeEnum.FLOOR, start,
                    helper.absolutePos(A.offset(4, 0, 4)), null, Direction.UP, Vec3.atBottomCenterOf(start),
                    ActionEnum.FULL, ActionEnum.CUBE_FULL, ActionEnum.SHORT_EDGE, ActionEnum.CIRCLE_START_CORNER,
                    ActionEnum.HORIZONTAL, ReplaceMode.ONLY_AIR, false, seed), player);
            whole.forEach((pos, block) -> expect(helper.getLevel().getBlockState(pos).is(block),
                    "Placed something else than previewed at " + pos.toShortString()));
            undo();

            if (first == null) first = whole;
            else expect(first.equals(whole) == (seed == 1), "Seed " + seed + " gave the wrong mix");
        }
    }

    private Map<BlockPos, Block> previewRandomizer(long seed, BlockPos end) {
        BlockSet blocks = new BlockSet();
        for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(A), helper.absolutePos(end))) {
            blocks.add(new BlockEntry(pos.immutable()));
        }
        RandomizerSystem.setSeed(seed);
        RandomizerSystem.INSTANCE.processBlocks(blocks, player, BuildPipeline.BuildState.PLACING);
        RandomizerSystem.clearSeed();
        Map<BlockPos, Block> result = new LinkedHashMap<>();
        blocks.forEach((pos, entry) -> result.put(pos, ((BlockItem) entry.item).getBlock()));
        return result;
    }

    // -------------------------------------------------------------------------
    // Actions
    // -------------------------------------------------------------------------

    private void hold(ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    }

    private void track(BlockPos pos) {
        PlacedBlockTracker.trackAll(player.getUUID(), helper.getLevel().dimension(), List.of(helper.absolutePos(pos)));
    }

    private void place(BuildModeEnum mode, BlockPos first, BlockPos second, ReplaceMode replaceMode) {
        BlockPos start = helper.absolutePos(first);
        PacketHandler.handlePlaceBuildMode(new PlaceBuildModePacket(mode, start, helper.absolutePos(second), null,
                Direction.UP, Vec3.atBottomCenterOf(start), ActionEnum.FULL, ActionEnum.CUBE_FULL,
                ActionEnum.SHORT_EDGE, ActionEnum.CIRCLE_START_CORNER, ActionEnum.HORIZONTAL, replaceMode, false, 0L), player);
    }

    private void placeCircle(BuildModeEnum mode, BlockPos first, BlockPos second, BlockPos third, ActionEnum orientation) {
        BlockPos start = helper.absolutePos(first);
        PacketHandler.handlePlaceBuildMode(new PlaceBuildModePacket(mode, start, helper.absolutePos(second),
                third == null ? null : helper.absolutePos(third), Direction.UP, Vec3.atBottomCenterOf(start),
                ActionEnum.FULL, ActionEnum.CUBE_FULL, ActionEnum.SHORT_EDGE, ActionEnum.CIRCLE_START_CORNER,
                orientation, ReplaceMode.ONLY_AIR, false, 0L), player);
    }

    private void breakBlocks(BuildModeEnum mode, BlockPos first, BlockPos second) {
        PacketHandler.handleBreakBuildMode(new BreakBuildModePacket(mode, helper.absolutePos(first),
                helper.absolutePos(second), null, ActionEnum.FULL, ActionEnum.CUBE_FULL,
                ActionEnum.SHORT_EDGE, ActionEnum.CIRCLE_START_CORNER, ActionEnum.HORIZONTAL, false), player);
    }

    private void undo() {
        PacketHandler.handleUndo(player);
    }

    private void redo() {
        PacketHandler.handleRedo(player);
    }

    private static ItemStack filledShulker() {
        ItemStack shulker = new ItemStack(Items.SHULKER_BOX);
        ContainerHelper.saveAllItems(shulker.getOrCreateTagElement(BlockItem.BLOCK_ENTITY_TAG),
                NonNullList.of(ItemStack.EMPTY, new ItemStack(Items.DIAMOND, 7)));
        return shulker;
    }

    // -------------------------------------------------------------------------
    // Checks
    // -------------------------------------------------------------------------

    private void expect(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    private void expectBlock(BlockPos pos, Block block) {
        Block actual = helper.getBlockState(pos).getBlock();
        expect(actual == block, "Expected " + block + " at " + pos.toShortString() + ", found " + actual);
    }

    /** Expects a filled 5x5 stone circle: a square without its corners. */
    private void expectDisc(BiFunction<Integer, Integer, BlockPos> position) {
        for (int a = 0; a < 5; a++) {
            for (int b = 0; b < 5; b++) {
                boolean corner = a % 4 == 0 && b % 4 == 0;
                expectBlock(position.apply(a, b), corner ? Blocks.AIR : Blocks.STONE);
            }
        }
    }

    /** Expects a 5 wide, 3 high stone cone. */
    private void expectCone(TriFunction<Integer, Integer, Integer, BlockPos> position) {
        expectDisc((a, b) -> position.apply(a, b, 0));
        for (int a = 0; a < 5; a++) {
            for (int b = 0; b < 5; b++) {
                int distance = Math.abs(a - 2) + Math.abs(b - 2);
                expectBlock(position.apply(a, b, 1), distance <= 1 ? Blocks.STONE : Blocks.AIR);
                expectBlock(position.apply(a, b, 2), distance == 0 ? Blocks.STONE : Blocks.AIR);
            }
        }
    }

    private void expectItems(Item item, int count) {
        int actual = player.getInventory().countItem(item);
        expect(actual == count, "Expected " + count + "x " + item + " in the inventory, found " + actual);
    }

    private void expectFilledShulkers(int count) {
        int actual = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.is(Items.SHULKER_BOX) || BlockItem.getBlockEntityData(stack) == null) continue;
            NonNullList<ItemStack> contents = NonNullList.withSize(27, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(BlockItem.getBlockEntityData(stack), contents);
            if (contents.get(0).is(Items.DIAMOND) && contents.get(0).getCount() == 7) actual += stack.getCount();
        }
        expect(actual == count, "Expected " + count + " filled shulker boxes, found " + actual);
    }
}
