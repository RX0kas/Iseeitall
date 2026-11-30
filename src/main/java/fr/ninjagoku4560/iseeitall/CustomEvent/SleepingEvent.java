package fr.ninjagoku4560.iseeitall.CustomEvent;

import fr.ninjagoku4560.iseeitall.history.Action;
import fr.ninjagoku4560.iseeitall.history.History;
import fr.ninjagoku4560.iseeitall.utilities.ModConfig;
import fr.ninjagoku4560.iseeitall.utilities.getPlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class SleepingEvent {
    public static void onStartSleeping(LivingEntity entity, BlockPos sleepingPos) {
        if (ModConfig.get(ModConfig.LOG_IF_START_SLEEPING) && entity instanceof Player player && getPlayerInfo.shouldLog(player)) {
            History.log(player, Action.SLEEP_START, null, player.level(), sleepingPos);
        }
    }

    public static void onStopSleeping(LivingEntity entity, BlockPos sleepingPos) {
        if (ModConfig.get(ModConfig.LOG_IF_STOP_SLEEPING) && entity instanceof Player player && getPlayerInfo.shouldLog(player)) {
            History.log(player, Action.SLEEP_STOP, null, player.level(), sleepingPos);
        }
    }
}
