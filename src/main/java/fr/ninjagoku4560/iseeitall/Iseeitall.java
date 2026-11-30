package fr.ninjagoku4560.iseeitall;

import fr.ninjagoku4560.iseeitall.CustomEvent.SleepingEvent;
import fr.ninjagoku4560.iseeitall.experimental.ModExperimentalFeature;
import fr.ninjagoku4560.iseeitall.experimental.StealDetection;
import fr.ninjagoku4560.iseeitall.utilities.ModConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static net.minecraft.commands.Commands.literal;

public class Iseeitall implements ModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("Iseeitall");

    @Override
    public void onInitialize() {
        LOGGER.info("Initialization of the ISIA mod server side");
        ModConfig.load();

        // Listeners are registered once; they read the config every time they fire.
        Event.register();
        EntitySleepEvents.START_SLEEPING.register(SleepingEvent::onStartSleeping);
        EntitySleepEvents.STOP_SLEEPING.register(SleepingEvent::onStopSleeping);
        StealDetection.register();
        ModExperimentalFeature.logStatus();

        // Reload command: only re-reads the config file
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(literal("reloadISIAConfig")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(context -> {
                    ModConfig.load();
                    ModExperimentalFeature.logStatus();
                    context.getSource().sendSuccess(() -> Component.literal("The config was reload"), false);
                    return 1;
                })));
    }
}
