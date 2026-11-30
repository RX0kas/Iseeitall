package fr.ninjagoku4560.iseeitall.experimental;

import fr.ninjagoku4560.iseeitall.Iseeitall;
import fr.ninjagoku4560.iseeitall.utilities.ModConfig;

public class ModExperimentalFeature {
    public static void logStatus() {
        if (ModConfig.get(ModConfig.EXPERIMENTAL_FEATURE)) {
            Iseeitall.LOGGER.warn("Experimental feature are enabled.");
            Iseeitall.LOGGER.warn("These are features currently under development. There's a good chance it won't work!");
        }
    }
}
