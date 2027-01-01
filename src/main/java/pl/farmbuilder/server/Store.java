package pl.farmbuilder.server;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/** Pamięta zbudowane farmy w pliku farmbuilder.json w folderze świata. */
final class Store {
    static final class Entry {
        String farm;
        String dimension;
        String rotation;
        int x, y, z, units;
    }

    private static final Gson GSON = new Gson();

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("farmbuilder.json");
    }

    static List<Entry> load(MinecraftServer server) {
        try {
            Path p = file(server);
            if (Files.exists(p)) {
                List<Entry> list = GSON.fromJson(Files.readString(p), new TypeToken<List<Entry>>() {}.getType());
                if (list != null) return list;
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[farmbuilder] nie można odczytać zapisu farm: " + e);
        }
        return new ArrayList<>();
    }

    static void save(MinecraftServer server, List<Entry> list) {
        try {
            Files.writeString(file(server), GSON.toJson(list));
        } catch (IOException e) {
            System.err.println("[farmbuilder] nie można zapisać farm: " + e);
        }
    }
}
