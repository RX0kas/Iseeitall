package fr.ninjagoku4560.iseeitall.utilities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public class BlockUtil {
    private static final Set<Block> STORAGE_BLOCKS = Set.of(
            Blocks.CHEST,
            Blocks.TRAPPED_CHEST,
            Blocks.DISPENSER,
            Blocks.FURNACE,
            Blocks.BLAST_FURNACE,
            Blocks.BREWING_STAND,
            Blocks.HOPPER,
            Blocks.DROPPER,
            Blocks.BARREL,
            Blocks.SMOKER,
            Blocks.LECTERN,
            Blocks.JUKEBOX,
            Blocks.ENDER_CHEST
    );

    public static boolean isStorageBlock(Block block) {
        return STORAGE_BLOCKS.contains(block);
    }

    /**
     * Total count of each item in the container at {@code pos}, keyed by item id (e.g. "minecraft:diamond").
     * Returns null if the block has no inventory (ender chest, lectern...).
     */
    public static Map<String, Integer> getContainerContents(Level world, BlockPos pos) {
        if (!(world.getBlockEntity(pos) instanceof Container container)) {
            return null;
        }
        Map<String, Integer> contents = new TreeMap<>();
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (!stack.isEmpty()) {
                contents.merge(getName.Item(stack.getItem()), stack.getCount(), Integer::sum);
            }
        }
        return contents;
    }
}
