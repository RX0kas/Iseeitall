package fr.ninjagoku4560.iseeitall.xray;

import fr.ninjagoku4560.iseeitall.utilities.ModConfig;

/**
 * Thresholds of the X-ray detection.
 *
 * @param windowMillis     only the breaks of this recent period are counted
 * @param alertVeins       minimum number of rare ore veins found in the window
 * @param maxBlocksPerVein alert when the blocks broken per vein found is at most this
 * @param cooldownMillis   minimum time between two alerts for the same player
 */
public record XraySettings(long windowMillis, int alertVeins, int maxBlocksPerVein, long cooldownMillis) {
    public static final long COOLDOWN_MILLIS = 10 * 60_000L;

    public static XraySettings fromConfig() {
        return new XraySettings(
                ModConfig.getInt(ModConfig.XRAY_WINDOW_MINUTES) * 60_000L,
                Math.max(1, ModConfig.getInt(ModConfig.XRAY_ALERT_VEINS)),
                ModConfig.getInt(ModConfig.XRAY_MAX_BLOCKS_PER_VEIN),
                COOLDOWN_MILLIS);
    }
}
