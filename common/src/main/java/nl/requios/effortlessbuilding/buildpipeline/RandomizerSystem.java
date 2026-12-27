package nl.requios.effortlessbuilding.buildpipeline;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import nl.requios.effortlessbuilding.item.RandomizerToolData;
import nl.requios.effortlessbuilding.item.RandomizerToolItem;
import nl.requios.effortlessbuilding.utilities.BlockEntry;
import nl.requios.effortlessbuilding.utilities.BlockSet;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Assigns a configured random block item to each final, modifier-expanded block entry.
 *
 * <p>The choice only depends on the position and the seed. The client keeps one seed for a whole build
 * and sends it along, so the preview stays still while the shape changes and the server places exactly
 * what was shown. Every build gets a new seed, so the same spot does not always get the same block.
 */
public final class RandomizerSystem implements IBuildSystem {
    public static final RandomizerSystem INSTANCE = new RandomizerSystem();

    // Per thread, because in singleplayer the client previews while the server places.
    private static final ThreadLocal<Long> SEED = ThreadLocal.withInitial(() -> ThreadLocalRandom.current().nextLong());

    private RandomizerSystem() {}

    public static long getSeed() { return SEED.get(); }

    public static void setSeed(long seed) { SEED.set(seed); }

    public static void clearSeed() { SEED.remove(); }

    @Override
    public void processBlocks(BlockSet blocks, Player player, BuildPipeline.BuildState action) {
        if (action != BuildPipeline.BuildState.PLACING) return;
        ItemStack tool = player.getMainHandItem();
        if (!(tool.getItem() instanceof RandomizerToolItem)) return;

        List<ItemStack> slots = RandomizerToolData.getStacks(tool);
        List<Integer> ratios = RandomizerToolData.getRatios(tool);
        long totalRatio = 0;
        for (int i = 0; i < RandomizerToolData.SLOT_COUNT; i++) {
            ItemStack stack = slots.get(i);
            if (stack.isEmpty() || stack.getItem() instanceof BlockItem && BuildPipeline.isBuildTriggerItem(stack)) {
                totalRatio += ratios.get(i);
            }
        }
        if (totalRatio == 0) {
            blocks.clear();
            return;
        }

        long seed = getSeed();
        var iterator = blocks.values().iterator();
        while (iterator.hasNext()) {
            BlockEntry entry = iterator.next();
            ItemStack choice = getChoice(slots, ratios, randomIndex(entry.blockPos.asLong(), seed, totalRatio));
            if (choice.isEmpty()) {
                iterator.remove();
                continue;
            }
            BlockItem blockItem = (BlockItem) choice.getItem();
            entry.item = blockItem;
            entry.blockState = blockItem.getBlock().defaultBlockState();
        }
    }

    private static ItemStack getChoice(List<ItemStack> slots, List<Integer> ratios, long selection) {
        long upperBound = 0;
        for (int i = 0; i < RandomizerToolData.SLOT_COUNT; i++) {
            ItemStack stack = slots.get(i);
            if (!stack.isEmpty() && (!(stack.getItem() instanceof BlockItem)
                    || !BuildPipeline.isBuildTriggerItem(stack))) continue;
            upperBound += ratios.get(i);
            if (selection < upperBound) return stack;
        }
        return ItemStack.EMPTY;
    }

    private static long randomIndex(long position, long seed, long size) {
        return Math.floorMod(mix(mix(position) + seed), size);
    }

    private static long mix(long value) {
        value += 0x9E3779B97F4A7C15L;
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }
}
