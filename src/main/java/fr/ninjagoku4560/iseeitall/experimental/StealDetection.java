package fr.ninjagoku4560.iseeitall.experimental;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import fr.ninjagoku4560.iseeitall.Iseeitall;
import fr.ninjagoku4560.iseeitall.history.Action;
import fr.ninjagoku4560.iseeitall.history.History;
import fr.ninjagoku4560.iseeitall.utilities.BlockUtil;
import fr.ninjagoku4560.iseeitall.utilities.ModConfig;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Remembers who opened each container last and what was inside. When someone opens it again,
 * the difference with the saved content is what the previous player took or put.
 * One JSON file per container in ISIAdata/.
 */
public class StealDetection {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** What is saved for one container. contents: item id -> total count. */
    record ContainerRecord(String dimension, int x, int y, int z, String owner, String lastOpenedBy, Map<String, Integer> contents) {}

    public static void register() {
        Iseeitall.LOGGER.info("Initialization of the Steal Detection");

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            // The callback runs for each hand: only handle the main hand so a container is processed once.
            if (!ModConfig.get(ModConfig.EXPERIMENTAL_FEATURE) || hand != InteractionHand.MAIN_HAND || !(world instanceof ServerLevel level)) {
                return InteractionResult.PASS;
            }
            BlockPos pos = hitResult.getBlockPos();
            if (!BlockUtil.isStorageBlock(level.getBlockState(pos).getBlock())) {
                return InteractionResult.PASS;
            }
            Map<String, Integer> contents = BlockUtil.getContainerContents(level, pos);
            if (contents != null) {
                onContainerOpened(level, pos, player.getName().getString(), contents);
            }
            return InteractionResult.PASS; // Continue l'exécution normale
        });
    }

    private static void onContainerOpened(ServerLevel level, BlockPos pos, String playerName, Map<String, Integer> contents) {
        String dimension = level.dimension().identifier().toString();
        Path file = dataFile(dimension, pos);
        ContainerRecord previous = read(file);

        String owner;
        if (previous == null) {
            owner = playerName;
            Iseeitall.LOGGER.info("No owner for the container at {} in {}, the new owner is {}", pos.toShortString(), dimension, playerName);
        } else {
            owner = previous.owner();
            if (!owner.equals(playerName)) {
                Iseeitall.LOGGER.warn("{} opened a container owned by {} at {} in {}", playerName, owner, pos.toShortString(), dimension);
            }
            logDifferences(previous, contents, level, pos);
        }

        write(file, new ContainerRecord(dimension, pos.getX(), pos.getY(), pos.getZ(), owner, playerName, contents));
    }

    /** Compares the saved content with the current one: the change was made by the last player who opened it. */
    static void logDifferences(ContainerRecord previous, Map<String, Integer> current, ServerLevel level, BlockPos pos) {
        Map<String, Integer> before = previous.contents() == null ? Map.of() : previous.contents();
        TreeSet<String> items = new TreeSet<>(before.keySet());
        items.addAll(current.keySet());

        List<String> taken = new ArrayList<>();
        List<String> put = new ArrayList<>();
        for (String item : items) {
            int difference = current.getOrDefault(item, 0) - before.getOrDefault(item, 0);
            if (difference < 0) {
                taken.add(-difference + " " + item);
                History.save(null, previous.lastOpenedBy(), Action.CONTAINER_TAKE, item, -difference, level, pos);
            } else if (difference > 0) {
                put.add(difference + " " + item);
                History.save(null, previous.lastOpenedBy(), Action.CONTAINER_PUT, item, difference, level, pos);
            }
        }

        if (!taken.isEmpty()) {
            Iseeitall.LOGGER.warn("{} took {} from the container at {} (owner: {})", previous.lastOpenedBy(), taken, pos.toShortString(), previous.owner());
        }
        if (!put.isEmpty()) {
            Iseeitall.LOGGER.info("{} put {} in the container at {} (owner: {})", previous.lastOpenedBy(), put, pos.toShortString(), previous.owner());
        }
    }

    private static Path dataFile(String dimension, BlockPos pos) {
        String name = dimension.replaceAll("[^a-zA-Z0-9_.-]", "_") + "_" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ() + ".json";
        return Iseeitall.DATA_FOLDER.resolve(name);
    }

    private static ContainerRecord read(Path file) {
        if (!Files.exists(file)) {
            return null;
        }
        try {
            return GSON.fromJson(Files.readString(file), ContainerRecord.class);
        } catch (IOException | JsonParseException e) {
            Iseeitall.LOGGER.error("Could not read {}, the container will be treated as new", file, e);
            return null;
        }
    }

    private static void write(Path file, ContainerRecord record) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(record));
        } catch (IOException e) {
            Iseeitall.LOGGER.error("Could not write {}", file, e);
        }
    }
}
