package ua.easyprefix;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Persistent per-world prefix and group storage. */
public final class PrefixStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Logger LOGGER = LoggerFactory.getLogger("EasyPrefix");
    private static final Map<UUID, String> PREFIXES = new ConcurrentHashMap<>();
    private static final Map<UUID, String> GROUPS = new ConcurrentHashMap<>();

    private PrefixStore() {}

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("easyprefix-data.json");
    }

    public static synchronized void load(MinecraftServer server) {
        PREFIXES.clear();
        GROUPS.clear();
        Path path = file(server);
        if (!Files.exists(path)) return;

        try {
            JsonObject root = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject players = root.has("players") && root.get("players").isJsonObject()
                    ? root.getAsJsonObject("players") : new JsonObject();

            for (Map.Entry<String, JsonElement> entry : players.entrySet()) {
                try {
                    UUID id = UUID.fromString(entry.getKey());
                    if (!entry.getValue().isJsonObject()) continue;
                    JsonObject data = entry.getValue().getAsJsonObject();
                    if (data.has("prefix") && !data.get("prefix").isJsonNull())
                        PREFIXES.put(id, data.get("prefix").getAsString());
                    if (data.has("group") && !data.get("group").isJsonNull())
                        GROUPS.put(id, data.get("group").getAsString());
                } catch (RuntimeException ignored) {
                    // Ignore malformed player records and continue loading valid entries.
                }
            }
        } catch (Exception e) {
            LOGGER.error("Could not load EasyPrefix data from {}", path, e);
        }
    }

    public static void setPrefix(MinecraftServer server, UUID id, String prefix) {
        PREFIXES.put(id, prefix);
        save(server);
    }

    public static void setGroup(MinecraftServer server, UUID id, String group) {
        GROUPS.put(id, group);
        save(server);
    }

    public static String getPrefix(UUID id) {
        return PREFIXES.getOrDefault(id, "");
    }

    public static String getGroup(UUID id) {
        return GROUPS.getOrDefault(id, "");
    }

    public static synchronized void save(MinecraftServer server) {
        JsonObject root = new JsonObject();
        JsonObject players = new JsonObject();
        Set<UUID> ids = new HashSet<>(PREFIXES.keySet());
        ids.addAll(GROUPS.keySet());

        for (UUID id : ids) {
            JsonObject data = new JsonObject();
            data.addProperty("prefix", PREFIXES.getOrDefault(id, ""));
            data.addProperty("group", GROUPS.getOrDefault(id, ""));
            players.add(id.toString(), data);
        }
        root.add("players", players);

        try {
            Files.writeString(file(server), GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save EasyPrefix data", e);
        }
    }
}
