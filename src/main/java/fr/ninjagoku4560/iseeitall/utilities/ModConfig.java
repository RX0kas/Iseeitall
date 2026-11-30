package fr.ninjagoku4560.iseeitall.utilities;

import fr.ninjagoku4560.iseeitall.Iseeitall;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads config/ISIA.txt ("key=value" lines) once and keeps the values in memory.
 * Values are looked up by key, so the order of the lines in the file no longer matters.
 * Call {@link #load()} again to pick up changes (done by /reloadISIAConfig).
 */
public final class ModConfig {
    public static final String LOG_IF_OP = "logIfOP";
    public static final String LOG_WHEN_BREAK_BLOCK = "logWhenBreakBlock";
    public static final String LOG_WHEN_HIT_ENTITY = "logWhenHitEntity";
    public static final String LOG_WHEN_USE_ITEM = "logWhenUseItem";
    public static final String LOG_WHEN_USE_BLOCK = "logWhenUseBlock";
    public static final String LOG_WHEN_USE_ENTITY = "logWhenUseEntity";
    public static final String LOG_IF_START_SLEEPING = "logIfStartSleeping";
    public static final String LOG_IF_STOP_SLEEPING = "logIfStopSleeping";
    public static final String EXPERIMENTAL_FEATURE = "ExperimentalFeature";

    private static final Map<String, Boolean> DEFAULTS = new LinkedHashMap<>();

    static {
        DEFAULTS.put(LOG_IF_OP, false);
        DEFAULTS.put(LOG_WHEN_BREAK_BLOCK, false);
        DEFAULTS.put(LOG_WHEN_HIT_ENTITY, true);
        DEFAULTS.put(LOG_WHEN_USE_ITEM, true);
        DEFAULTS.put(LOG_WHEN_USE_BLOCK, true);
        DEFAULTS.put(LOG_WHEN_USE_ENTITY, true);
        DEFAULTS.put(LOG_IF_START_SLEEPING, false);
        DEFAULTS.put(LOG_IF_STOP_SLEEPING, false);
        DEFAULTS.put(EXPERIMENTAL_FEATURE, false);
    }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("ISIA.txt");

    private static volatile Map<String, Boolean> values = Map.copyOf(DEFAULTS);

    private ModConfig() {}

    public static boolean get(String key) {
        Boolean value = values.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Unknown ISIA config key: " + key);
        }
        return value;
    }

    /** (Re)loads the file, creating it or adding missing keys with their default value. */
    public static void load() {
        Map<String, Boolean> loaded = new LinkedHashMap<>(DEFAULTS);
        try {
            Files.createDirectories(FILE.getParent());
            String content = Files.exists(FILE) ? Files.readString(FILE) : "";
            Set<String> seen = new HashSet<>();

            for (String rawLine : content.split("\\R")) {
                String line = rawLine.strip();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int separator = line.indexOf('=');
                if (separator < 0) {
                    Iseeitall.LOGGER.warn("Ignoring invalid line in {}: \"{}\"", FILE.getFileName(), line);
                    continue;
                }
                String key = line.substring(0, separator).strip();
                String value = line.substring(separator + 1).strip();
                if (!DEFAULTS.containsKey(key)) {
                    Iseeitall.LOGGER.warn("Unknown option \"{}\" in {}", key, FILE.getFileName());
                    continue;
                }
                seen.add(key);
                if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")) {
                    loaded.put(key, Boolean.parseBoolean(value));
                } else {
                    Iseeitall.LOGGER.warn("Option \"{}\" must be true or false (got \"{}\"), using default {}", key, value, DEFAULTS.get(key));
                }
            }

            List<String> missing = DEFAULTS.keySet().stream()
                    .filter(key -> !seen.contains(key))
                    .map(key -> key + "=" + DEFAULTS.get(key))
                    .toList();
            if (!missing.isEmpty()) {
                String prefix = content.isEmpty() || content.endsWith("\n") ? "" : System.lineSeparator();
                Files.writeString(FILE, prefix + String.join(System.lineSeparator(), missing) + System.lineSeparator(),
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                Iseeitall.LOGGER.info("Added missing options to {}: {}", FILE.getFileName(), missing);
            }
        } catch (IOException e) {
            Iseeitall.LOGGER.error("Could not read the ISIA configuration file {}, using defaults", FILE, e);
        }
        values = Map.copyOf(loaded);
    }
}
