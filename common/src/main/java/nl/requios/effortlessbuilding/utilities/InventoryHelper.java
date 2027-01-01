package nl.requios.effortlessbuilding.utilities;

import net.minecraft.tags.BlockTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import nl.requios.effortlessbuilding.config.ServerConfig;
import nl.requios.effortlessbuilding.compat.ae2.AE2Integration;

/**
 * Server-safe inventory helpers for counting, consuming, and giving items.
 *
 * <p>Methods suffixed with {@code WithNetwork} also consult the player's
 * AE2 ME network (via a wireless terminal) as a supplemental item source.
 */
public class InventoryHelper {

    /**
     * Whether a stack may be used up as anonymous building material. Stacks that carry their own
     * data (a filled shulker box, an upgraded backpack, a renamed block) are not interchangeable
     * with plain copies, so they are never counted or consumed in bulk.
     */
    private static boolean isBuildingMaterial(ItemStack stack, Item item) {
        return stack.is(item) && stack.getComponentsPatch().isEmpty();
    }

    /**
     * Counts how many plain copies of the given item the player has across their entire inventory,
     * including main hand, off hand, and all inventory slots.
     */
    public static int findTotalItemsInInventory(Player player, Item item) {
        int total = 0;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (isBuildingMaterial(stack, item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    /**
     * Consumes {@code count} items from the player's inventory.
     * Drains the main-hand stack first, then searches the rest of the inventory.
     *
     * @return the number of items actually consumed (may be less than count if inventory runs out)
     */
    public static int consumeItems(Player player, Item item, int count) {
        if (count <= 0) return 0;
        int remaining = count;
        Inventory inv = player.getInventory();

        // Drain main hand first
        ItemStack mainHand = player.getMainHandItem();
        if (isBuildingMaterial(mainHand, item)) {
            int take = Math.min(remaining, mainHand.getCount());
            mainHand.shrink(take);
            remaining -= take;
            if (remaining <= 0) return count;
        }

        // Then search the rest of inventory
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (isBuildingMaterial(stack, item)) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
                if (remaining <= 0) return count;
            }
        }

        return count - remaining;
    }

    /**
     * Removes {@code count} items from the player's inventory and returns them, including any data they
     * carry. Plain copies are preferred; a customised stack is only used if there are too few of those.
     *
     * @return the removed items, or an empty stack (with the inventory untouched) if the player has too few
     */
    public static ItemStack takeForPlacement(Player player, Item item, int count) {
        if (findTotalItemsInInventory(player, item) >= count) {
            consumeItems(player, item, count);
            return new ItemStack(item, count);
        }
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(item) && !stack.getComponentsPatch().isEmpty() && stack.getCount() >= count) {
                return stack.split(count);
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * Gives {@code count} plain items to the player. Adds to inventory first;
     * any overflow is dropped at the player's feet.
     */
    public static void giveOrDropItems(Player player, Item item, int count) {
        if (count <= 0) return;
        giveOrDropStack(player, new ItemStack(item, count));
    }

    /**
     * Gives a stack to the player with all of its data intact. Adds to inventory first;
     * any overflow is dropped at the player's feet.
     */
    public static void giveOrDropStack(Player player, ItemStack items) {
        ItemStack remaining = items.copy();
        while (!remaining.isEmpty()) {
            ItemStack stack = remaining.split(remaining.getMaxStackSize());
            // add() also reports success when only part of the stack fitted, so look at what is left.
            player.getInventory().add(stack);
            if (!stack.isEmpty()) {
                ItemEntity drop = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack);
                drop.setNoPickUpDelay();
                player.level().addFreshEntity(drop);
            }
        }
    }

    /** Whether the player carries the tool that the Require Tools setting demands for this block, if any. */
    public static boolean hasRequiredTool(Player player, BlockState state) {
        boolean required = switch (ServerConfig.INSTANCE.survivalRequireTools) {
            case OFF -> false;
            case SOME -> state.requiresCorrectToolForDrops();
            case ALL -> state.requiresCorrectToolForDrops() || hasOwnTool(state);
        };
        return !required || !findTool(player, state).isEmpty();
    }

    /** Whether some tool is made for this block. Blocks that break instantly, like flowers, never need one. */
    private static boolean hasOwnTool(BlockState state) {
        return state.getBlock().defaultDestroyTime() != 0
                && (state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL)
                || state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_HOE));
    }

    /**
     * Finds a suitable tool for the given block state, the one in the main hand first.
     *
     * @return the stack itself, or an empty stack if the player has none
     */
    private static ItemStack findTool(Player player, BlockState state) {
        if (isToolFor(player.getMainHandItem(), state)) return player.getMainHandItem();
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (isToolFor(inv.getItem(i), state)) return inv.getItem(i);
        }
        return ItemStack.EMPTY;
    }

    private static boolean isToolFor(ItemStack stack, BlockState state) {
        if (stack.isEmpty()) return false;
        if (stack.isCorrectToolForDrops(state)) return true;
        // Shears on leaves are faster than a hand, but not "correct", since leaves need no tool in vanilla.
        return ServerConfig.INSTANCE.survivalRequireTools == ServerConfig.RequireTools.ALL
                && !state.requiresCorrectToolForDrops() && stack.getDestroySpeed(state) > 1;
    }

    /**
     * Finds the tool to mine the given block state with, so its enchantments can be used for the drops.
     * Falls back to the main hand item if there is no suitable tool.
     */
    public static ItemStack findCorrectTool(Player player, BlockState state) {
        ItemStack tool = findTool(player, state);
        return tool.isEmpty() ? player.getMainHandItem() : tool;
    }

    /** Wears the tool from {@link #findCorrectTool} by {@code amount}, if it can wear at all. */
    public static void damageCorrectTool(Player player, BlockState state, int amount) {
        if (!(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)) return;
        ItemStack tool = findCorrectTool(player, state);
        if (!tool.isEmpty() && tool.isDamageableItem()) {
            tool.hurtAndBreak(amount, serverPlayer.serverLevel(), serverPlayer, item -> {});
        }
    }

    // -------------------------------------------------------------------------
    // AE2 network-aware inventory helpers
    // -------------------------------------------------------------------------

    /**
     * Counts total items available, including both the player's physical inventory
     * and any items on the AE2 ME network reachable via a wireless terminal.
     *
     * @return inventory count + AE2 network count
     */
    public static int findTotalItemsWithNetwork(Player player, Item item) {
        int inventoryCount = findTotalItemsInInventory(player, item);
        int networkCount = AE2Integration.countOnNetwork(player, item);
        return (int) Math.min(Integer.MAX_VALUE, (long) inventoryCount + networkCount);
    }

    /**
     * If the player has an AE2 wireless terminal linked to an ME network, extracts
     * up to {@code needed} items from that network. The items are removed from
     * digital storage — no physical ItemStack is created (they are consumed as
     * building material).
     *
     * @return number of items actually extracted from the network
     */
    public static int supplementFromNetwork(Player player, Item item, int needed) {
        if (needed <= 0) return 0;
        return AE2Integration.extractFromNetwork(player, item, needed);
    }

    /**
     * Attempts to refill the player's main-hand stack from the AE2 network.
     * Only works if the held item is a block/item that exists on the network.
     *
     * @return number of items restocked
     */
    public static int restockFromNetwork(Player player) {
        return AE2Integration.restockMainHand(player);
    }
}
