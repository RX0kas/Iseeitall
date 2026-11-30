package fr.ninjagoku4560.iseeitall;

import fr.ninjagoku4560.iseeitall.utilities.BlockUtil;
import fr.ninjagoku4560.iseeitall.utilities.ModConfig;
import fr.ninjagoku4560.iseeitall.utilities.getName;
import fr.ninjagoku4560.iseeitall.utilities.getPlayerInfo;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

public class Event {

    /**
     * Registers the listeners. Must be called only once: each listener checks the
     * config itself, so /reloadISIAConfig only has to reload the config.
     */
    public static void register() {
        // Player broke a block
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (ModConfig.get(ModConfig.LOG_WHEN_BREAK_BLOCK) && getPlayerInfo.shouldLog(player)) {
                Iseeitall.LOGGER.info("The player {} broke {} at {}", player.getName().getString(), getName.Block(state.getBlock()), pos.toShortString());
            }
        });

        // Player hit an entity
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (ModConfig.get(ModConfig.LOG_WHEN_HIT_ENTITY) && getPlayerInfo.shouldLog(player)) {
                Iseeitall.LOGGER.info("The player {} hit {}", player.getName().getString(), getName.Entity(entity));
            }
            return InteractionResult.PASS;
        });

        // Player used an item
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack heldItemStack = player.getItemInHand(hand);
            if (ModConfig.get(ModConfig.LOG_WHEN_USE_ITEM) && !heldItemStack.isEmpty() && getPlayerInfo.shouldLog(player)) {
                Iseeitall.LOGGER.info("The player {} used {}", player.getName().getString(), getName.Item(heldItemStack.getItem()));
            }
            return InteractionResult.PASS;
        });

        // Player used a storage block. The callback runs for each hand, only log the main hand once.
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            BlockPos pos = hitResult.getBlockPos();
            if (ModConfig.get(ModConfig.LOG_WHEN_USE_BLOCK) && hand == InteractionHand.MAIN_HAND
                    && BlockUtil.isStorageBlock(world.getBlockState(pos).getBlock()) && getPlayerInfo.shouldLog(player)) {
                Iseeitall.LOGGER.info("The player {} used {} at {}", player.getName().getString(), getName.Block(world, pos), pos.toShortString());
            }
            return InteractionResult.PASS;
        });

        // Player used an entity (ride, trade...). The callback runs for each hand, only log the main hand once.
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (ModConfig.get(ModConfig.LOG_WHEN_USE_ENTITY) && hand == InteractionHand.MAIN_HAND && getPlayerInfo.shouldLog(player)) {
                Iseeitall.LOGGER.info("The player {} used {}", player.getName().getString(), getName.Entity(entity));
            }
            return InteractionResult.PASS;
        });
    }
}
