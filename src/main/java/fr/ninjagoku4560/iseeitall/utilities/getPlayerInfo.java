package fr.ninjagoku4560.iseeitall.utilities;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.Entity;

public class getPlayerInfo {
    public static boolean isOP(Entity entity) {
        if (entity instanceof ServerPlayer player) {
            return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);  // level of OP (2)
        }
        return false;
    }

    /** OPs are only logged when logIfOP=true, everyone else is always logged. */
    public static boolean shouldLog(Entity entity) {
        return !isOP(entity) || ModConfig.get(ModConfig.LOG_IF_OP);
    }
}
