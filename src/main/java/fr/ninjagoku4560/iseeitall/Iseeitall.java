package fr.ninjagoku4560.iseeitall;

import fr.ninjagoku4560.iseeitall.CustomEvent.SleepingEvent;
import fr.ninjagoku4560.iseeitall.command.IsiaCommand;
import fr.ninjagoku4560.iseeitall.experimental.ModExperimentalFeature;
import fr.ninjagoku4560.iseeitall.experimental.StealDetection;
import fr.ninjagoku4560.iseeitall.history.History;
import fr.ninjagoku4560.iseeitall.utilities.ModConfig;
import fr.ninjagoku4560.iseeitall.xray.XrayDetector;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public class Iseeitall implements ModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("Iseeitall");

    /** Folder for ISIA data: history database and steal detection files. */
    public static final Path DATA_FOLDER = FabricLoader.getInstance().getGameDir().resolve("ISIAdata");

    @Override
    public void onInitialize() {
        LOGGER.info("Initialization of the ISIA mod server side");
        ModConfig.load();

        // History database: opened with the server, closed (and flushed) when it stops
        ServerLifecycleEvents.SERVER_STARTING.register(server -> History.start(DATA_FOLDER.resolve("history.db")));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> History.stop());

        // Listeners are registered once; they read the config every time they fire.
        IsiaCommand.registerInspector(); // before Event so an inspected block is never logged as attacked
        Event.register();
        EntitySleepEvents.START_SLEEPING.register(SleepingEvent::onStartSleeping);
        EntitySleepEvents.STOP_SLEEPING.register(SleepingEvent::onStopSleeping);
        StealDetection.register();
        XrayDetector.register();
        ModExperimentalFeature.logStatus();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> IsiaCommand.register(dispatcher));
    }
}
