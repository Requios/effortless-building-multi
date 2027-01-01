package nl.requios.effortlessbuilding.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.buffer.Unpooled;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import nl.requios.effortlessbuilding.item.LegacyBagItem;
import nl.requios.effortlessbuilding.menu.LegacyBagMenu;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Checks that nothing of version 3 gets lost. The saved data is written the way versions 3.10 and 3.11 did. */
public class LegacyItemScenarios {
    private static final String BLOCKS = "{Size:5,Items:[{Slot:0,id:\"minecraft:cobblestone\",Count:64b},{Slot:3,id:\"minecraft:oak_planks\",Count:12b}]}";
    private static final String NOTHING = "{Size:5,Items:[]}";
    private static final String BAG = "id:\"effortlessbuilding:randomizer_bag\",Count:1b";
    /** Version 3.10 and older. */
    private static final String IN_CAPABILITY = "{" + BAG + ",ForgeCaps:{Parent:" + BLOCKS + "}}";
    private static final String IN_TAG = "{" + BAG + ",tag:{BagInventoryData:" + BLOCKS + "}}";
    /** Version 3.11. */
    private static final String IN_BOTH = "{" + BAG + ",tag:{BagInventoryData:" + BLOCKS + "},ForgeCaps:{Parent:" + BLOCKS + "}}";

    public static Map<String, Consumer<ServerPlayer>> all() {
        Map<String, Consumer<ServerPlayer>> tests = new LinkedHashMap<>();
        tests.put("legacy_items_exist", player -> {
            for (String id : List.of("randomizer_bag", "golden_randomizer_bag", "diamond_randomizer_bag", "reach_upgrade1",
                    "reach_upgrade2", "reach_upgrade3", "muscles", "elastic_hand", "building_techniques_book")) {
                check(BuiltInRegistries.ITEM.containsKey(new ResourceLocation("effortlessbuilding", id)), id + " is missing");
            }
        });
        tests.put("legacy_bag_of_3_10_keeps_its_blocks", player -> checkBlocks(player, load(IN_CAPABILITY)));
        tests.put("legacy_bag_with_only_a_tag_keeps_its_blocks", player -> checkBlocks(player, load(IN_TAG)));
        tests.put("legacy_bag_of_3_11_keeps_its_blocks", player -> checkBlocks(player, load(IN_BOTH)));
        tests.put("legacy_bag_survives_empty_capability_data", player -> checkBlocks(player,
                load("{" + BAG + ",tag:{BagInventoryData:" + BLOCKS + "},ForgeCaps:{Parent:" + NOTHING + "}}")));
        tests.put("legacy_bag_survives_saving_copying_and_sending", player -> {
            ItemStack bag = load(IN_CAPABILITY);
            checkBlocks(player, ItemStack.of(bag.save(new CompoundTag())));
            checkBlocks(player, bag.copy());
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            buf.writeItem(bag);
            checkBlocks(player, buf.readItem());
        });
        tests.put("legacy_bag_gives_each_block_once", player -> {
            ItemStack bag = load(IN_BOTH);
            LegacyBagMenu menu = open(player, bag);
            menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
            check(player.getInventory().countItem(Items.COBBLESTONE) == 64, "Cobblestone was not taken out");
            ItemStack reloaded = ItemStack.of(bag.save(new CompoundTag()));
            check(LegacyBagItem.getItems(reloaded).size() == 1, "The cobblestone is still in the saved bag");
            check(bag.copy().save(new CompoundTag()).toString().split("cobblestone").length == 1, "The cobblestone is still in the saved data");
            menu = open(player, reloaded);
            menu.clicked(3, 0, ClickType.PICKUP, player);
            check(menu.getCarried().is(Items.OAK_PLANKS) && menu.getCarried().getCount() == 12, "Planks were not taken out");
            check(LegacyBagItem.getItems(ItemStack.of(reloaded.save(new CompoundTag()))).isEmpty(), "The bag is not empty");
        });
        tests.put("legacy_bag_keeps_what_does_not_fit", player -> {
            ItemStack bag = load(IN_BOTH);
            LegacyBagMenu menu = open(player, bag);
            for (int i = 1; i < 36; i++) player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
            player.getInventory().setItem(20, new ItemStack(Items.COBBLESTONE, 60));
            menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
            check(player.getInventory().countItem(Items.COBBLESTONE) == 64, "The free space was not filled");
            check(LegacyBagItem.getItems(bag).getCompound(0).getByte("Count") == 60, "The rest is not in the bag");
        });
        tests.put("legacy_bag_accepts_nothing", player -> {
            ItemStack bag = load(IN_BOTH);
            LegacyBagMenu menu = open(player, bag);
            player.getInventory().setItem(9, new ItemStack(Items.DIRT, 5));
            menu.clicked(5, 0, ClickType.QUICK_MOVE, player);
            menu.clicked(5, 0, ClickType.PICKUP, player);
            menu.clicked(1, 0, ClickType.PICKUP, player);
            check(menu.getCarried().is(Items.DIRT), "Something could be put in the bag");
            checkBlocks(player, bag);
        });
        tests.put("legacy_bag_stays_in_the_hand_while_open", player -> {
            ItemStack bag = load(IN_BOTH);
            LegacyBagMenu menu = open(player, bag);
            int bagSlot = 5 + 27;
            menu.clicked(bagSlot, 0, ClickType.PICKUP, player);
            menu.clicked(bagSlot, 0, ClickType.THROW, player);
            menu.clicked(bagSlot, 0, ClickType.QUICK_MOVE, player);
            menu.clicked(6, 0, ClickType.SWAP, player);
            check(player.getMainHandItem() == bag && menu.stillValid(player), "The bag left the hand");
            player.getInventory().setItem(0, ItemStack.EMPTY);
            check(!menu.stillValid(player), "The screen stays open without the bag");
        });
        tests.put("legacy_bag_keeps_items_of_missing_mods", player -> {
            ItemStack bag = load("{" + BAG + ",ForgeCaps:{Parent:{Size:5,Items:[{Slot:0,id:\"minecraft:stone\",Count:1b},{Slot:1,id:\"gone:block\",Count:9b}]}}}");
            open(player, bag).clicked(0, 0, ClickType.QUICK_MOVE, player);
            CompoundTag left = LegacyBagItem.getItems(bag).getCompound(0);
            check(LegacyBagItem.getItems(bag).size() == 1 && left.getString("id").equals("gone:block") && left.getByte("Count") == 9,
                    "The unknown item is gone");
        });
        return tests;
    }

    private static ItemStack load(String saved) {
        try {
            return ItemStack.of(TagParser.parseTag(saved));
        } catch (CommandSyntaxException e) {
            throw new IllegalArgumentException(saved, e);
        }
    }

    private static LegacyBagMenu open(ServerPlayer player, ItemStack bag) {
        player.getInventory().selected = 0;
        player.getInventory().setItem(0, bag);
        return new LegacyBagMenu(1, player.getInventory(), InteractionHand.MAIN_HAND, bag);
    }

    private static void checkBlocks(ServerPlayer player, ItemStack bag) {
        LegacyBagMenu menu = open(player, bag);
        ItemStack first = menu.getSlot(0).getItem(), fourth = menu.getSlot(3).getItem();
        check(first.is(Items.COBBLESTONE) && first.getCount() == 64 && fourth.is(Items.OAK_PLANKS) && fourth.getCount() == 12,
                "The bag holds " + LegacyBagItem.getItems(bag));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
