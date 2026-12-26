package nl.requios.effortlessbuilding.config;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import nl.requios.effortlessbuilding.Constants;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Server-side config persistence.
 * Stores a single {@code server_config.json} in the world directory.
 */
public class ServerConfigStorage {

    private static Path configFile(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT)
                .resolve("effortlessbuilding")
                .resolve("server_config.json");
    }

    /**
     * Settings for worlds that have no config of their own yet. Lets modpacks and servers ship
     * their own defaults: {@code <gameDir>/config/effortlessbuilding-server-defaults.json}.
     * The format is that of a world's {@code server_config.json}. The file is never created by the mod,
     * so that worlds without it keep following the built-in defaults.
     */
    private static Path defaultsFile() {
        return Path.of("config", Constants.MOD_ID + "-server-defaults.json");
    }

    public static void load(MinecraftServer server) {
        Path file = configFile(server);
        if (!Files.exists(file)) {
            file = defaultsFile();
        }
        if (!Files.exists(file)) {
            ServerConfig.INSTANCE.reset();
            return;
        }
        try {
            String json = Files.readString(file);
            ServerConfig loaded = ServerConfig.fromJson(json);
            ServerConfig.INSTANCE.copyFrom(loaded);
        } catch (Exception e) {
            Constants.LOG.error("[EffortlessBuilding] Failed to load server config: {}", e.getMessage());
            ServerConfig.INSTANCE.reset();
        }
    }

    public static void save(MinecraftServer server) {
        Path file = configFile(server);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, ServerConfig.INSTANCE.toJson());
        } catch (Exception e) {
            Constants.LOG.error("[EffortlessBuilding] Failed to save server config: {}", e.getMessage());
        }
    }

    public static void clear() {
        ServerConfig.INSTANCE.reset();
    }
}

