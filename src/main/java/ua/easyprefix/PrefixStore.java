package ua.easyprefix;

import com.google.gson.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Persistent per-world player prefixes and group definitions. */
public final class PrefixStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Logger LOGGER = LoggerFactory.getLogger("EasyPrefix");
    private static final Map<UUID,String> PREFIXES = new ConcurrentHashMap<>();
    private static final Map<UUID,String> GROUPS = new ConcurrentHashMap<>();
    private static final Map<UUID,String> PLAYER_NAMES = new ConcurrentHashMap<>();
    private static final Map<String,String> GROUP_PREFIXES = new ConcurrentHashMap<>();
    private PrefixStore() {}

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("easyprefix-data.json");
    }

    public static synchronized void load(MinecraftServer server) {
        PREFIXES.clear(); GROUPS.clear(); PLAYER_NAMES.clear(); GROUP_PREFIXES.clear();
        Path path=file(server);
        if (!Files.exists(path)) return;
        try {
            JsonObject root=JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject players=root.has("players") && root.get("players").isJsonObject()?root.getAsJsonObject("players"):new JsonObject();
            for (Map.Entry<String,JsonElement> entry:players.entrySet()) {
                try {
                    UUID id=UUID.fromString(entry.getKey());
                    if (!entry.getValue().isJsonObject()) continue;
                    JsonObject data=entry.getValue().getAsJsonObject();
                    if (data.has("prefix") && !data.get("prefix").isJsonNull()) PREFIXES.put(id,data.get("prefix").getAsString());
                    if (data.has("group") && !data.get("group").isJsonNull() && !data.get("group").getAsString().isBlank()) GROUPS.put(id,data.get("group").getAsString());
                    if (data.has("name") && !data.get("name").isJsonNull()) PLAYER_NAMES.put(id,data.get("name").getAsString());
                } catch (RuntimeException ignored) {}
            }
            JsonObject groups=root.has("groups") && root.get("groups").isJsonObject()?root.getAsJsonObject("groups"):new JsonObject();
            for (Map.Entry<String,JsonElement> entry:groups.entrySet())
                if (entry.getValue().isJsonPrimitive()) GROUP_PREFIXES.put(entry.getKey(),entry.getValue().getAsString());
        } catch (Exception e) {
            LOGGER.error("Could not load EasyPrefix data from {}",path,e);
        }
    }

    public static void rememberPlayer(MinecraftServer server, UUID id, String name) {
        PLAYER_NAMES.put(id,name); save(server);
    }
    public static void setPrefix(MinecraftServer server, UUID id, String prefix) {
        PREFIXES.put(id,prefix); save(server);
    }
    public static String getPersonalPrefix(UUID id) { return PREFIXES.getOrDefault(id,""); }
    public static String getEffectivePrefix(UUID id) {
        String group=GROUPS.get(id);
        return group!=null && GROUP_PREFIXES.containsKey(group)?GROUP_PREFIXES.get(group):getPersonalPrefix(id);
    }
    public static String getGroup(UUID id) { return GROUPS.getOrDefault(id,""); }

    public static boolean createGroup(MinecraftServer server,String name,String prefix) {
        if (GROUP_PREFIXES.containsKey(name)) return false;
        GROUP_PREFIXES.put(name,prefix); save(server); return true;
    }
    public static boolean updateGroup(MinecraftServer server,String oldName,String newName,String prefix) {
        if (!GROUP_PREFIXES.containsKey(oldName) || (!oldName.equals(newName) && GROUP_PREFIXES.containsKey(newName))) return false;
        GROUP_PREFIXES.remove(oldName); GROUP_PREFIXES.put(newName,prefix);
        GROUPS.replaceAll((id,group)->group.equals(oldName)?newName:group);
        save(server); return true;
    }
    public static boolean deleteGroup(MinecraftServer server,String name) {
        if (GROUP_PREFIXES.remove(name)==null) return false;
        GROUPS.entrySet().removeIf(entry->entry.getValue().equals(name));
        save(server); return true;
    }
    public static boolean hasGroup(String name) { return GROUP_PREFIXES.containsKey(name); }
    public static Map<String,String> getGroups() { return Map.copyOf(GROUP_PREFIXES); }

    public static List<String> getGroupMembers(String group) {
        List<String> result=new ArrayList<>();
        GROUPS.forEach((id,value)->{
            if (value.equals(group)) {
                String name=PLAYER_NAMES.get(id);
                if (name!=null && !name.isBlank()) result.add(name);
            }
        });
        result.sort(String.CASE_INSENSITIVE_ORDER); return result;
    }
    public static UUID findPlayerIdByName(String name) {
        for (Map.Entry<UUID,String> entry:PLAYER_NAMES.entrySet())
            if (entry.getValue().equalsIgnoreCase(name)) return entry.getKey();
        return null;
    }
    public static void setGroup(MinecraftServer server,UUID id,String playerName,String group) {
        GROUPS.put(id,group); PLAYER_NAMES.put(id,playerName); save(server);
    }
    public static void removeFromGroup(MinecraftServer server,UUID id) {
        GROUPS.remove(id); save(server);
    }
    public static synchronized void save(MinecraftServer server) {
        JsonObject root=new JsonObject(), players=new JsonObject(), groups=new JsonObject();
        Set<UUID> ids=new HashSet<>(PREFIXES.keySet()); ids.addAll(GROUPS.keySet()); ids.addAll(PLAYER_NAMES.keySet());
        for (UUID id:ids) {
            JsonObject data=new JsonObject();
            data.addProperty("prefix",PREFIXES.getOrDefault(id,""));
            data.addProperty("group",GROUPS.getOrDefault(id,""));
            data.addProperty("name",PLAYER_NAMES.getOrDefault(id,""));
            players.add(id.toString(),data);
        }
        root.add("players",players); GROUP_PREFIXES.forEach(groups::addProperty); root.add("groups",groups);
        try { Files.writeString(file(server),GSON.toJson(root),StandardCharsets.UTF_8); }
        catch (IOException e) { throw new IllegalStateException("Could not save EasyPrefix data",e); }
    }
}
