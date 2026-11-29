package ua.easyprefix;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Small JSON-backed store. Values are escaped before writing. */
public final class PrefixStore {
    private static final Map<UUID, String> PREFIXES = new ConcurrentHashMap<>();
    private static final Map<UUID, String> GROUPS = new ConcurrentHashMap<>();
    private PrefixStore() {}

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("easyprefix-data.json");
    }

    public static void setPrefix(MinecraftServer server, UUID id, String prefix) {
        PREFIXES.put(id, prefix);
        save(server);
    }

    public static void setGroup(MinecraftServer server, UUID id, String group) {
        GROUPS.put(id, group);
        save(server);
    }

    public static String getPrefix(UUID id) { return PREFIXES.getOrDefault(id, ""); }
    public static String getGroup(UUID id) { return GROUPS.getOrDefault(id, ""); }

    public static synchronized void save(MinecraftServer server) {
        StringBuilder out = new StringBuilder("{\n  \"players\": {\n");
        boolean first = true;
        for (UUID id : PREFIXES.keySet()) {
            if (!first) out.append(",\n");
            first = false;
            out.append("    \"").append(id).append("\": {\"prefix\": \"")
                .append(escape(PREFIXES.getOrDefault(id, ""))).append("\", \"group\": \"")
                .append(escape(GROUPS.getOrDefault(id, ""))).append("\"}");
        }
        out.append("\n  }\n}\n");
        try {
            Files.writeString(file(server), out.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save EasyPrefix data", e);
        }
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}
