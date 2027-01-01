package nl.requios.effortlessbuilding.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import nl.requios.effortlessbuilding.menu.LegacyBagMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A randomizer bag of version 3, so that players can still take their blocks out of it.
 * The Randomizer Tool replaces it, so nothing can be put in.
 *
 * <p>Version 3.10 and older saved the blocks in Forge's capability data only. Version 3.11 saved them
 * in the item tag as well. Here they live in the item tag, which is also sent to the client.
 */
public class LegacyBagItem extends Item {
    private static final String CONTENTS = "BagInventoryData";
    private static final int MAX_TOOLTIP_LINES = 5;

    private final int size;

    public LegacyBagItem(int size) {
        super(new Item.Properties().stacksTo(1));
        this.size = size;
    }

    public int getSize() {
        return size;
    }

    /** The saved blocks, each with the slot it is in. Changes to this list are not saved. */
    public static ListTag getItems(ItemStack bag) {
        loadSavedData(bag);
        CompoundTag tag = bag.getTag();
        return tag == null ? new ListTag() : tag.getCompound(CONTENTS).getList("Items", Tag.TAG_COMPOUND);
    }

    public void setItems(ItemStack bag, ListTag items) {
        loadSavedData(bag);
        CompoundTag contents = new CompoundTag();
        contents.putInt("Size", size);
        contents.put("Items", items);
        bag.getOrCreateTag().put(CONTENTS, contents);
    }

    /**
     * Forge leaves capability data unread until something asks for a capability. Without this, blocks of
     * version 3.10 stay hidden, and data that was not read yet would put back blocks that were taken out.
     */
    private static void loadSavedData(ItemStack bag) {
        bag.getCapability(ForgeCapabilities.ITEM_HANDLER);
    }

    /** What the client gets to see. */
    @Override
    public @Nullable CompoundTag getShareTag(ItemStack bag) {
        loadSavedData(bag);
        return super.getShareTag(bag);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack bag = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            player.openMenu(new SimpleMenuProvider(
                    (containerId, inventory, menuPlayer) -> new LegacyBagMenu(containerId, inventory, hand, bag),
                    bag.getHoverName()));
        }
        return InteractionResultHolder.sidedSuccess(bag, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack bag, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        ListTag items = getItems(bag);
        for (int i = 0; i < Math.min(items.size(), MAX_TOOLTIP_LINES); i++) {
            ItemStack stack = ItemStack.of(items.getCompound(i));
            if (!stack.isEmpty()) tooltip.add(stack.getHoverName().copy().append(" x" + stack.getCount()));
        }
        if (items.size() > MAX_TOOLTIP_LINES) {
            tooltip.add(Component.translatable("container.shulkerBox.more", items.size() - MAX_TOOLTIP_LINES)
                    .withStyle(ChatFormatting.ITALIC));
        }
        tooltip.add(Component.translatable("item.effortlessbuilding.legacy.bag_replaced",
                        Component.translatable("item.effortlessbuilding.randomizer_tool").withStyle(ChatFormatting.BLUE))
                .withStyle(ChatFormatting.GRAY));
        tooltip.add((items.isEmpty()
                ? Component.translatable("item.effortlessbuilding.legacy.bag_empty")
                : Component.translatable("item.effortlessbuilding.legacy.bag",
                        Component.translatable("item.effortlessbuilding.randomizer_tool.right_click").withStyle(ChatFormatting.BLUE)))
                .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new SavedData(stack);
    }

    /** Reads the capability data of version 3, and keeps writing it, so that going back to version 3 is possible. */
    private record SavedData(ItemStack bag) implements ICapabilitySerializable<CompoundTag> {

        @Override
        public void deserializeNBT(CompoundTag saved) {
            // When both are there, version 3 used this one.
            if (!saved.getList("Items", Tag.TAG_COMPOUND).isEmpty()) bag.getOrCreateTag().put(CONTENTS, saved.copy());
        }

        @Override
        public CompoundTag serializeNBT() {
            CompoundTag tag = bag.getTag();
            return tag == null ? new CompoundTag() : tag.getCompound(CONTENTS).copy();
        }

        @Override
        public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
            return LazyOptional.empty();
        }
    }
}
