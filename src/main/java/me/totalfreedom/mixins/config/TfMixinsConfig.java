package me.totalfreedom.mixins.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TfMixinsConfig
{
    public static final String FILE = "config/tf-mixins.properties";

    private static final Logger LOGGER = LoggerFactory.getLogger("tf-mixins");

    public enum Feature
    {
        DISK_LIMITS("disk-limits",
            "Limits NBT read from disk (player files, chunks, saved data) to prevent loading a bad file."),
        DECODE_LIMITS("decode-limits",
            "Limits on registry sets (#tag lists such as can_break) and component maps while items",
            "are decoded (prevents item \"time bombs\")."),
        NETWORK_LIMITS("network-limits",
            "Caps on list and registry-set sizes in item data received from clients."),
        CREATIVE_GUARD("creative-guard",
            "Encodes every item a creative-mode client sets in its inventory and refuses (and logs)",
            "the ones over the item limits before they reach the inventory."),
        PLAYER_GUARD("player-guard",
            "Per-item checks when player inventories and ender chests are saved: an oversized item",
            "is left out of the player file (and logged) instead of stalling the save."),
        ENTITY_SAVE_GUARD("entity-save-guard",
            "Per-item checks for items saved by entities and single-item blocks (dropped items,",
            "item frames, armor stands, mob equipment, villager trades, jukeboxes, lecterns, ...)."),
        LOG_LIMITS("log-limits",
            "Truncates NBT text and decode-problem messages written to the log, so a bomb cannot",
            "hang the server while its error message is built."),
        LIVE_INVENTORY_HOLDER("live-inventory-holder",
            "Makes Inventory#getHolder() for block inventories return the live block instead of a",
            "snapshot, which re-saves the whole container on every call (plugins call it per click).");

        private final String key;
        private final String[] help;

        Feature(final String key, final String... help)
        {
            this.key = key;
            this.help = help;
        }

        public String key()
        {
            return this.key;
        }
    }

    private record Limit(String key, long def, long max, String section, String[] help)
    {
    }

    private static final Map<String, Limit> LIMITS = new LinkedHashMap<>();

    static
    {
        final String disk = "Disk I/O limits";
        limit(disk, "disk-quota-bytes", 104_857_600L, Long.MAX_VALUE,
            "Max uncompressed bytes in one NBT file read from disk. Default is vanilla's 100 MiB.");
        limit(disk, "max-disk-depth", 128, 512,
            "Max nesting depth of NBT read from disk. Vanilla allows 512.");
        limit(disk, "max-list-entries", 32_768, Integer.MAX_VALUE,
            "Max entries in one NBT list read from disk.");
        limit(disk, "max-compound-entries", 8_192, Integer.MAX_VALUE,
            "Max keys in one NBT compound read from disk.");
        limit(disk, "max-tags", 5_000_000L, Long.MAX_VALUE,
            "Max total tags in one NBT tree written to disk. A normal player file has a few thousand.");

        final String decode = "Item decode limits (registry sets also network-limits)";
        limit(decode, "max-registry-set-entries", 512, Integer.MAX_VALUE,
            "Max entries in one registry set (#tag list) such as can_place_on or can_break.");
        limit(decode, "max-dfu-map-entries", 1_024, Integer.MAX_VALUE,
            "Max keys in one component map (such as custom_data) while decoding.");

        final String items = "Item saves (containers always; players with player-guard; entities with entity-save-guard)";
        limit(items, "max-container-nbt-tags", 65_536, Integer.MAX_VALUE,
            "Max NBT tags in the items of one container (chest, shulker, ...), counted on load/save.");
        limit(items, "max-container-encode-millis", 50, 60_000,
            "Max milliseconds to save one container item. Applies to container block entities only.");
        limit(items, "max-item-nbt-tags", 32_768, Integer.MAX_VALUE,
            "Max NBT tags one item may produce on its own when saved.");
        limit(items, "max-item-nesting-depth", 24, Integer.MAX_VALUE,
            "Max depth of items inside items (e.g. shulker in bundle in bundle ...).");
        limit(items, "max-nested-items", 4_096, Integer.MAX_VALUE,
            "Max items inside one item, counting every level.");

        final String network = "Network limits";
        limit(network, "max-network-collection", 65_536, Integer.MAX_VALUE,
            "Max entries in one list or map in item data received from a client.");

        final String logging = "Log output limits";
        limit(logging, "max-snbt-chars", 1_024, Integer.MAX_VALUE,
            "Max characters of NBT text written to the log.");
        limit(logging, "max-snbt-elements", 64, Integer.MAX_VALUE,
            "Max list or compound entries shown in NBT text written to the log.");
        limit(logging, "max-problem-desc-chars", 512, Integer.MAX_VALUE,
            "Max characters of one decode-problem message written to the log.");
    }

    private static final Map<String, Long> VALUES = new LinkedHashMap<>();
    private static final Map<Feature, Boolean> FEATURES = new LinkedHashMap<>();

    static
    {
        load();
    }

    private TfMixinsConfig()
    {
    }

    private static void limit(final String section, final String key, final long def, final long max, final String help)
    {
        LIMITS.put(key, new Limit(key, def, max, section, new String[] {help}));
    }

    public static int intValue(final String key)
    {
        return (int) longValue(key);
    }

    public static long longValue(final String key)
    {
        final Long value = VALUES.get(key);
        if (value == null)
        {
            throw new IllegalArgumentException("tf-mixins: unknown setting " + key);
        }
        return value;
    }

    public static boolean isEnabled(final Feature feature)
    {
        return FEATURES.get(feature);
    }

    public static void init()
    {
    }

    private static void load()
    {
        final Path path = Path.of(FILE);
        final Properties file = new Properties();
        boolean created = false;
        if (Files.isRegularFile(path))
        {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8))
            {
                file.load(reader);
            }
            catch (final IOException | IllegalArgumentException ex)
            {
                LOGGER.warn("tf-mixins: could not read {}, using defaults: {}", FILE, ex.toString());
                file.clear();
            }
        }
        else
        {
            try
            {
                if (path.getParent() != null)
                {
                    Files.createDirectories(path.getParent());
                }
                Files.writeString(path, template(), StandardCharsets.UTF_8);
                created = true;
            }
            catch (final IOException ex)
            {
                LOGGER.warn("tf-mixins: could not write {}: {}", FILE, ex.toString());
            }
        }

        final List<String> changed = new ArrayList<>();
        final TreeSet<String> unknown = new TreeSet<>(file.stringPropertyNames());

        for (final Feature feature : Feature.values())
        {
            unknown.remove(feature.key);
            final String flag = "tfm.feature." + feature.key;
            boolean value = true;
            String source = null;
            final String fromFile = file.getProperty(feature.key);
            if (fromFile != null)
            {
                final Boolean parsed = parseBoolean(fromFile);
                if (parsed == null)
                {
                    LOGGER.warn("tf-mixins: {} in {} must be true or false, not '{}'; using true", feature.key, FILE, fromFile.trim());
                }
                else
                {
                    value = parsed;
                    source = "file";
                }
            }
            final String fromFlag = System.getProperty(flag);
            if (fromFlag != null)
            {
                final Boolean parsed = parseBoolean(fromFlag);
                if (parsed == null)
                {
                    LOGGER.warn("tf-mixins: -D{} must be true or false, not '{}'; ignored", flag, fromFlag.trim());
                }
                else
                {
                    value = parsed;
                    source = "-D";
                }
            }
            FEATURES.put(feature, value);
            if (!value)
            {
                changed.add(feature.key + "=false (" + source + ")");
            }
        }

        for (final Limit limit : LIMITS.values())
        {
            unknown.remove(limit.key);
            final String flag = "tfm.nbt." + limit.key;
            long value = limit.def;
            String source = null;
            final String fromFile = file.getProperty(limit.key);
            if (fromFile != null)
            {
                final Long parsed = parseLimit(limit, fromFile, limit.key + " in " + FILE);
                if (parsed != null)
                {
                    value = parsed;
                    source = "file";
                }
            }
            final String fromFlag = System.getProperty(flag);
            if (fromFlag != null)
            {
                final Long parsed = parseLimit(limit, fromFlag, "-D" + flag);
                if (parsed != null)
                {
                    value = parsed;
                    source = "-D";
                }
            }
            VALUES.put(limit.key, value);
            if (value != limit.def)
            {
                changed.add(limit.key + "=" + value + " (" + source + ")");
            }
        }

        for (final String key : unknown)
        {
            LOGGER.warn("tf-mixins: unknown setting '{}' in {}, ignored", key, FILE);
        }
        LOGGER.info(
            "tf-mixins: {} {}; {}",
            created ? "wrote default settings to" : "settings from",
            FILE,
            changed.isEmpty() ? "all defaults" : "changed: " + String.join(", ", changed)
        );
    }

    private static Boolean parseBoolean(final String raw)
    {
        final String value = raw.trim();
        if (value.equalsIgnoreCase("true"))
        {
            return Boolean.TRUE;
        }
        if (value.equalsIgnoreCase("false"))
        {
            return Boolean.FALSE;
        }
        return null;
    }

    private static Long parseLimit(final Limit limit, final String raw, final String where)
    {
        final String value = raw.trim().replace("_", "");
        final long parsed;
        try
        {
            parsed = Long.parseLong(value);
        }
        catch (final NumberFormatException ex)
        {
            LOGGER.warn("tf-mixins: {} must be a whole number, not '{}'; ignored", where, raw.trim());
            return null;
        }
        if (parsed < 1 || parsed > limit.max)
        {
            LOGGER.warn("tf-mixins: {} must be between 1 and {}, not {}; ignored", where, limit.max, parsed);
            return null;
        }
        return parsed;
    }

    private static String template()
    {
        final StringBuilder out = new StringBuilder();
        out.append("# tf-mixins settings.\n");
        out.append("#\n");
        out.append("# Note: A startup flag overrides this file: -Dtfm.feature.<name>=false, -Dtfm.nbt.<key>=N.\n");
        out.append("#\n");
        out.append("# ---\n");
        out.append("# FEATURES (boolean): controls whether certain mixins are applied.\n");
        out.append("# The core container-item guard (chests, shulkers, barrels, hoppers, ...) is always on.\n");
        out.append("# ---\n");
        for (final Feature feature : Feature.values())
        {
            out.append('\n');
            for (final String line : feature.help)
            {
                out.append("# ").append(line).append('\n');
            }
            out.append(feature.key).append("=true\n");
        }
        out.append("\n# ---\n");
        out.append("# LIMITS (integer): the commented value is the default. Remove the # and change the number to\n");
        out.append("# override it. Every limit must be at least 1.\n");
        String section = null;
        for (final Limit limit : LIMITS.values())
        {
            if (!limit.section.equals(section))
            {
                if (section != null)
                {
                    out.append('\n');
                }
                section = limit.section;
                out.append("# ---\n# ").append(section).append("\n# ---\n");
            }
            out.append('\n');
            for (final String line : limit.help)
            {
                out.append("# ").append(line).append('\n');
            }
            out.append('#').append(limit.key).append('=').append(limit.def).append('\n');
        }
        return out.toString();
    }
}
