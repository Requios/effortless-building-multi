package nl.requios.effortlessbuilding.menu;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import nl.requios.effortlessbuilding.item.LegacyBagItem;

/**
 * Takes blocks out of a randomizer bag of version 3. Only exists on the server: the client shows
 * the vanilla hopper or chest screen with the same number of slots.
 */
public class LegacyBagMenu extends AbstractContainerMenu {
    private final InteractionHand hand;
    private final ItemStack bag;
    private final int size;
    private final SimpleContainer contents;
    /** Items of mods that are not installed right now. They stay in the bag. */
    private final ListTag unknownItems = new ListTag();

    public LegacyBagMenu(int containerId, Inventory inventory, InteractionHand hand, ItemStack bag) {
        super(menuType(((LegacyBagItem) bag.getItem()).getSize()), containerId);
        this.hand = hand;
        this.bag = bag;
        size = ((LegacyBagItem) bag.getItem()).getSize();
        contents = new SimpleContainer(size);

        ListTag items = LegacyBagItem.getItems(bag);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag item = items.getCompound(i);
            ItemStack stack = ItemStack.of(item);
            int slot = item.getInt("Slot");
            if (stack.isEmpty() || slot < 0 || slot >= size) unknownItems.add(item.copy());
            else contents.setItem(slot, stack);
        }
        contents.addListener(container -> save());

        for (int i = 0; i < size; i++) {
            addSlot(new Slot(contents, i, 0, 0) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        for (int i = 9; i < 36; i++) addPlayerSlot(inventory, i);
        for (int i = 0; i < 9; i++) addPlayerSlot(inventory, i);
    }

    private static MenuType<?> menuType(int size) {
        return size == 5 ? MenuType.HOPPER : size == 9 ? MenuType.GENERIC_9x1 : MenuType.GENERIC_9x3;
    }

    private void addPlayerSlot(Inventory inventory, int index) {
        addSlot(new Slot(inventory, index, 0, 0) {
            @Override
            public boolean mayPickup(Player player) {
                return getItem() != bag;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return getItem() != bag;
            }
        });
    }

    private void save() {
        ListTag items = new ListTag();
        for (int i = 0; i < size; i++) {
            ItemStack stack = contents.getItem(i);
            if (stack.isEmpty()) continue;
            CompoundTag item = new CompoundTag();
            item.putInt("Slot", i);
            items.add(stack.save(item));
        }
        items.addAll(unknownItems);
        ((LegacyBagItem) bag.getItem()).setItems(bag, items);
    }

    /** Closes the screen once the bag leaves the hand, as its blocks could be taken twice otherwise. */
    @Override
    public boolean stillValid(Player player) {
        return !bag.isEmpty() && player.getItemInHand(hand) == bag;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        // The number keys and the offhand key would move the bag itself.
        if (clickType == ClickType.SWAP && player.getInventory().getItem(button) == bag) return;
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (index >= size || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (!moveItemStackTo(stack, size, slots.size(), true)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }
}
