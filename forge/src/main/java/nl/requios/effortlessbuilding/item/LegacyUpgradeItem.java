package nl.requios.effortlessbuilding.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A reach or power level upgrade of version 3. It does nothing, but players keep it and can read why. */
public class LegacyUpgradeItem extends Item {
    public LegacyUpgradeItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.effortlessbuilding.legacy.version3").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("item.effortlessbuilding.legacy.upgrade",
                Component.translatable("effortlessbuilding.screen.server_config")).withStyle(ChatFormatting.GRAY));
    }
}
