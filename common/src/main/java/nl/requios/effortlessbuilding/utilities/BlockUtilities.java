package nl.requios.effortlessbuilding.utilities;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * Helpers for transforming {@link BlockState} beyond what vanilla's
 * {@link BlockState#mirror} and {@link BlockState#rotate} cover.
 */
public final class BlockUtilities {

    private BlockUtilities() {}

    /**
     * Mirrors the block-entity part of {@link BlockItem#place(BlockPlaceContext)}.
     *
     * <p>The build pipeline intentionally sets the block directly so a modifier can
     * control the exact target position and transformed state. Direct placement skips
     * vanilla's item-to-block-entity transfer, however, which would otherwise erase
     * contents such as a filled shulker box or data stored by another mod.</p>
     */
    public static void transferBlockItemData(ServerLevel level, ServerPlayer player,
                                             BlockPos pos, ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem blockItem)) return;

        BlockState placedState = level.getBlockState(pos);
        if (!placedState.is(blockItem.getBlock())) return;

        BlockItem.updateCustomBlockEntityTag(level, player, pos, stack);
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity != null) {
            blockEntity.applyComponentsFromItemStack(stack);
            blockEntity.setChanged();
        }
        placedState.getBlock().setPlacedBy(level, pos, placedState, player, stack);
    }

    /**
     * Mirrors a block state vertically (Y axis).
     * <p>Vanilla's {@code BlockState.mirror()} only handles horizontal mirrors.
     * This method flips:
     * <ul>
     *   <li>{@code HALF} (top ↔ bottom) — stairs, trapdoors</li>
     *   <li>{@code FACING} when vertical (UP ↔ DOWN) — pistons, observers, dispensers</li>
     * </ul>
     */
    public static BlockState applyVerticalMirror(BlockState state) {
        // Flip top/bottom half (stairs, trapdoors, etc.)
        if (state.hasProperty(BlockStateProperties.HALF)) {
            Half half = state.getValue(BlockStateProperties.HALF);
            state = state.setValue(BlockStateProperties.HALF,
                    half == Half.TOP ? Half.BOTTOM : Half.TOP);
        }

        // Flip vertical facing (pistons, observers, dispensers, end rods, etc.)
        if (state.hasProperty(BlockStateProperties.FACING)) {
            Direction dir = state.getValue(BlockStateProperties.FACING);
            if (dir == Direction.UP || dir == Direction.DOWN) {
                state = state.setValue(BlockStateProperties.FACING, dir.getOpposite());
            }
        }

        return state;
    }
}

