package fr.ninjagoku4560.iseeitall;

import fr.ninjagoku4560.iseeitall.history.Action;
import fr.ninjagoku4560.iseeitall.history.History;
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
        // Player broke a block. Always saved in the history (needed to find who dug a tunnel),
        // logWhenBreakBlock only controls the console message because mining would flood it.
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!getPlayerInfo.shouldLog(player)) {
                return;
            }
            String block = getName.Block(state.getBlock());
            if (ModConfig.get(ModConfig.LOG_WHEN_BREAK_BLOCK)) {
                History.log(player, Action.BREAK, block, world, pos);
            } else {
                History.save(player.getUUID(), player.getName().getString(), Action.BREAK, block, null, world, pos);
            }
        });

        // Player hit an entity
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClientSide() && ModConfig.get(ModConfig.LOG_WHEN_HIT_ENTITY) && getPlayerInfo.shouldLog(player)) {
                History.log(player, Action.HIT, getName.Entity(entity), world, entity.blockPosition());
            }
            return InteractionResult.PASS;
        });

        // Player used an item
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack heldItemStack = player.getItemInHand(hand);
            if (!world.isClientSide() && ModConfig.get(ModConfig.LOG_WHEN_USE_ITEM) && !heldItemStack.isEmpty() && getPlayerInfo.shouldLog(player)) {
                History.log(player, Action.USE_ITEM, getName.Item(heldItemStack.getItem()), world, player.blockPosition());
            }
            return InteractionResult.PASS;
        });

        // Player used a storage block. The callback runs for each hand, only log the main hand once.
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            BlockPos pos = hitResult.getBlockPos();
            if (!world.isClientSide() && ModConfig.get(ModConfig.LOG_WHEN_USE_BLOCK) && hand == InteractionHand.MAIN_HAND
                    && BlockUtil.isStorageBlock(world.getBlockState(pos).getBlock()) && getPlayerInfo.shouldLog(player)) {
                History.log(player, Action.USE_BLOCK, getName.Block(world, pos), world, pos);
            }
            return InteractionResult.PASS;
        });

        // Player used an entity (ride, trade...). The callback runs for each hand, only log the main hand once.
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClientSide() && ModConfig.get(ModConfig.LOG_WHEN_USE_ENTITY) && hand == InteractionHand.MAIN_HAND && getPlayerInfo.shouldLog(player)) {
                History.log(player, Action.USE_ENTITY, getName.Entity(entity), world, entity.blockPosition());
            }
            return InteractionResult.PASS;
        });
    }
}
