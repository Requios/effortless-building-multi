package nl.requios.effortlessbuilding.utilities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import nl.requios.effortlessbuilding.Constants;
import nl.requios.effortlessbuilding.compat.opac.OpenPartiesIntegration;
import nl.requios.effortlessbuilding.platform.Services;

import java.util.*;

/**
 * Server-side per-player undo/redo stacks.
 * Each entry records the block positions with their old and new states.
 * In survival, undo/redo also handles inventory: undoing a placement gives
 * items back; undoing a break consumes items (or skips if unavailable).
 */
public class UndoManager {

    private static final int MAX_STACK_SIZE = 50;

    private static final Map<UUID, Deque<UndoEntry>> undoStacks = new HashMap<>();
    private static final Map<UUID, Deque<UndoEntry>> redoStacks = new HashMap<>();

    /**
     * A single undo-able operation: a set of block changes in a specific dimension.
     */
    public record BlockChange(BlockState oldState, BlockState newState, boolean isTransformation) {
        public BlockChange(BlockState oldState, BlockState newState) {
            this(oldState, newState, false);
        }

        /** A block altered in place by a tool (stripped log, path, farmland): no items change hands. */
        public static BlockChange transformed(BlockState oldState, BlockState newState) {
            return new BlockChange(oldState, newState, true);
        }
    }

    public record UndoEntry(ResourceKey<Level> dimension, Map<BlockPos, BlockChange> changes) {}

    // -------------------------------------------------------------------------
    // Recording
    // -------------------------------------------------------------------------

    /**
     * Record a new operation. Clears the redo stack.
     */
    public static void recordOperation(ServerPlayer player, ResourceKey<Level> dimension, Map<BlockPos, BlockChange> changes) {
        if (changes.isEmpty()) return;

        UUID id = player.getUUID();
        Deque<UndoEntry> undoStack = undoStacks.computeIfAbsent(id, k -> new ArrayDeque<>());
        undoStack.push(new UndoEntry(dimension, changes));
        if (undoStack.size() > MAX_STACK_SIZE) {
            ((ArrayDeque<UndoEntry>) undoStack).removeLast();
        }

        // New operation invalidates redo history
        redoStacks.computeIfAbsent(id, k -> new ArrayDeque<>()).clear();
    }

    // -------------------------------------------------------------------------
    // Undo / Redo
    // -------------------------------------------------------------------------

    /**
     * Undo the most recent operation. Returns the number of blocks restored, or -1 if nothing to undo.
     * In survival, undoing a placement (block→air) gives items back; undoing a break (air→block)
     * consumes items from inventory (positions without enough items are skipped).
     */
    public static int undo(ServerPlayer player) {
        UUID id = player.getUUID();
        Deque<UndoEntry> undoStack = undoStacks.get(id);
        if (undoStack == null || undoStack.isEmpty()) return -1;

        UndoEntry entry = undoStack.pop();
        ServerLevel level = player.level().getServer().getLevel(entry.dimension());
        if (level == null) {
            Constants.LOG.warn("[EffortlessBuilding] Cannot undo: dimension {} no longer loaded", entry.dimension());
            return -1;
        }

        int restored = 0;

        for (var e : entry.changes().entrySet()) {
            BlockPos pos = e.getKey();
            BlockChange change = e.getValue();
            if (swapBlock(player, level, pos, change, true)) {
                restored++;
            }
        }

        // Push to redo stack
        Deque<UndoEntry> redoStack = redoStacks.computeIfAbsent(id, k -> new ArrayDeque<>());
        redoStack.push(entry);
        if (redoStack.size() > MAX_STACK_SIZE) {
            ((ArrayDeque<UndoEntry>) redoStack).removeLast();
        }

        return restored;
    }

    /**
     * Redo the most recently undone operation. Returns the number of blocks re-applied, or -1 if nothing to redo.
     * In survival, redoing a placement consumes items; redoing a break gives items back.
     */
    public static int redo(ServerPlayer player) {
        UUID id = player.getUUID();
        Deque<UndoEntry> redoStack = redoStacks.get(id);
        if (redoStack == null || redoStack.isEmpty()) return -1;

        UndoEntry entry = redoStack.pop();
        ServerLevel level = player.level().getServer().getLevel(entry.dimension());
        if (level == null) {
            Constants.LOG.warn("[EffortlessBuilding] Cannot redo: dimension {} no longer loaded", entry.dimension());
            return -1;
        }

        int reapplied = 0;

        for (var e : entry.changes().entrySet()) {
            BlockPos pos = e.getKey();
            BlockChange change = e.getValue();
            if (swapBlock(player, level, pos, change, false)) {
                reapplied++;
            }
        }

        // Push back to undo stack
        Deque<UndoEntry> undoStack = undoStacks.computeIfAbsent(id, k -> new ArrayDeque<>());
        undoStack.push(entry);
        if (undoStack.size() > MAX_STACK_SIZE) {
            ((ArrayDeque<UndoEntry>) undoStack).removeLast();
        }

        return reapplied;
    }

    // -------------------------------------------------------------------------
    // Cleanup
    // -------------------------------------------------------------------------

    /**
     * Clear undo/redo stacks for a player (call on disconnect).
     */
    public static void clearPlayer(UUID playerId) {
        undoStacks.remove(playerId);
        redoStacks.remove(playerId);
    }

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    /**
     * Reverts or re-applies one change. In survival this is an exchange: the player pays for the
     * block that appears and gets back the block that disappears, so that undo and redo can never
     * create or destroy items.
     *
     * @return false if the world changed in the meantime, or the player lacks the required items
     */
    private static boolean swapBlock(ServerPlayer player, ServerLevel level, BlockPos pos,
                                     BlockChange change, boolean undoing) {
        BlockState from = undoing ? change.newState() : change.oldState();
        BlockState to = undoing ? change.oldState() : change.newState();

        if (!mayChange(player, level, pos)) return false;
        if (player.isCreative()) return setBlock(player, level, pos, to);

        // Someone may have built here since. Compare blocks rather than states, because fences,
        // stairs and the like change shape as soon as a neighbour is placed.
        BlockState current = level.getBlockState(pos);
        boolean untouched = from.canBeReplaced() ? current.canBeReplaced() : current.is(from.getBlock());
        if (!untouched) return false;

        if (change.isTransformation()) return setBlock(player, level, pos, to);

        // What the player displaced (air, water, short grass) cost nothing, unlike what they placed.
        boolean toIsFree = to.isAir() || to.getBlock() instanceof LiquidBlock || undoing && to.canBeReplaced();
        boolean fromWasFree = !undoing && from.canBeReplaced();

        ItemStack payment = ItemStack.EMPTY;
        if (!toIsFree) {
            payment = InventoryHelper.takeForPlacement(player, to.getBlock().asItem(), itemCount(to));
            if (payment.isEmpty()) return false;
        }

        ItemStack refund = fromWasFree ? ItemStack.EMPTY : pickUp(player, level, pos, current);
        if (!setBlock(player, level, pos, to)) {
            InventoryHelper.giveOrDropStack(player, payment);
            return false;
        }
        if (!payment.isEmpty()) {
            BlockUtilities.transferBlockItemData(level, player, pos, payment);
            PlacedBlockTracker.trackAll(player.getUUID(), level.dimension(), List.of(pos));
        }
        InventoryHelper.giveOrDropStack(player, refund);
        return true;
    }

    /** Undoing may not reach into land that was claimed or protected in the meantime. */
    private static boolean mayChange(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (!level.mayInteract(player, pos) || !OpenPartiesIntegration.mayBuild(level, player, pos)) return false;
        BlockState current = level.getBlockState(pos);
        return current.canBeReplaced() || Services.PLATFORM.canBreakBlock(level, player, pos, current);
    }

    private static boolean setBlock(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.isAir()) return Services.PLATFORM.placeBlock(level, player, pos, state, Direction.UP);
        level.setBlock(pos, state, 3);
        return true;
    }

    /** The block as an item, including stored data such as the contents of a shulker box. */
    private static ItemStack pickUp(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
        Item item = state.getBlock().asItem();
        if (item == Items.AIR) return ItemStack.EMPTY;
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity != null) {
            for (ItemStack drop : Block.getDrops(state, level, pos, blockEntity, player, player.getMainHandItem())) {
                if (drop.is(item)) return drop;
            }
        }
        return new ItemStack(item, itemCount(state));
    }

    /** How many items went into this block: two for a double slab, up to four for candles. */
    private static int itemCount(BlockState state) {
        if (state.hasProperty(BlockStateProperties.SLAB_TYPE)) {
            return state.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE ? 2 : 1;
        }
        for (IntegerProperty stacked : List.of(BlockStateProperties.CANDLES, BlockStateProperties.PICKLES,
                BlockStateProperties.LAYERS, BlockStateProperties.FLOWER_AMOUNT)) {
            if (state.hasProperty(stacked)) return state.getValue(stacked);
        }
        return 1;
    }
}
