package fr.ninjagoku4560.iseeitall.utilities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Readable names for the logs: player name, or registry id such as "minecraft:chest". */
public class getName {
    public static String Entity(Entity entity) {
        if (entity instanceof Player player) {
            return player.getName().getString();
        }
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
    }

    public static String Item(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    public static String Block(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    public static String Block(Level world, BlockPos blockPos) {
        return Block(world.getBlockState(blockPos).getBlock());
    }
}
