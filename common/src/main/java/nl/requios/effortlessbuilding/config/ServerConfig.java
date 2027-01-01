package nl.requios.effortlessbuilding.config;

import net.minecraft.util.Mth;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.minecraft.world.entity.player.Player;

import java.util.Locale;

/**
 * Server-authoritative configuration.
 * The {@link #INSTANCE} is populated on both client (via sync packet) and server (via storage).
 */
public class ServerConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** For which blocks a survival player needs a suitable tool in the inventory. */
    public enum RequireTools {
        OFF,
        /** Only blocks that drop nothing without the right tool, such as stone and ores. */
        SOME,
        /** Every block that some tool is made for, so also wood and dirt. */
        ALL;

        private static RequireTools fromJson(JsonPrimitive json) {
            // Up to version 4.4.1 this was on or off.
            if (json.isBoolean()) return json.getAsBoolean() ? SOME : OFF;
            return valueOf(json.getAsString().toUpperCase(Locale.ROOT));
        }
    }

    /** Shared instance — on the server it's loaded from disk, on the client it's synced via packet. */
    public static final ServerConfig INSTANCE = new ServerConfig();

    // --- Survival settings ---
    /** If off, the mod does nothing for survival players, except that the Randomizer Tool places single blocks. */
    public boolean survivalAllowed = true;
    public int survivalReach = 32;
    public int survivalMaxBlocksPlaced = 2000;
    public int survivalMaxBlocksPerAxis = 64;
    public int survivalMaxMirrorSize = 256;
    public int survivalMaxArrayCount = 64;
    public int survivalMaxArrayOffset = 64;
    public boolean survivalAllowBreaking = true;
    public boolean survivalOnlyPlacedBlocks = true;
    public float survivalMaxHardness = -1f; // -1 = no limit
    public RequireTools survivalRequireTools = RequireTools.OFF;
    /** Durability the tool loses for every broken block. 0 = tools don't wear. */
    public int survivalDurabilityPerBlock = 0;

    // --- General settings ---
    /** Show each player the welcome message once for this world. */
    public boolean showWelcomeMessage = true;
    /** Show each player the build-mode usage hint once for this world. */
    public boolean showBuildModeHint = true;

    // --- Creative settings ---
    public int creativeReach = 200;
    public int creativeMaxBlocksPlaced = 50000;
    public int creativeMaxBlocksPerAxis = 1000;
    public int creativeMaxMirrorSize = 256;
    public int creativeMaxArrayCount = 256;
    public int creativeMaxArrayOffset = 256;

    // --- Player-aware convenience accessors ---

    /** Whether the player can use build modes, modifiers and undo in the current game mode. */
    public boolean isAllowed(Player player) {
        return survivalAllowed || player.isCreative();
    }

    public int getReach(Player player) {
        if (!isAllowed(player)) return 5; // vanilla survival reach of 4.5, rounded up
        return player.isCreative() ? creativeReach : survivalReach;
    }

    public int getMaxBlocksPlaced(Player player) {
        return player.isCreative() ? creativeMaxBlocksPlaced : survivalMaxBlocksPlaced;
    }

    public int getMaxBlocksPerAxis(Player player) {
        return player.isCreative() ? creativeMaxBlocksPerAxis : survivalMaxBlocksPerAxis;
    }

    public int getMaxMirrorSize(Player player) {
        return player.isCreative() ? creativeMaxMirrorSize : survivalMaxMirrorSize;
    }

    public int getMaxArrayCount(Player player) {
        return player.isCreative() ? creativeMaxArrayCount : survivalMaxArrayCount;
    }

    public int getMaxArrayOffset(Player player) {
        return player.isCreative() ? creativeMaxArrayOffset : survivalMaxArrayOffset;
    }

    // --- Mutators (with clamping) ---

    public void clampAll() {
        survivalReach = Mth.clamp(survivalReach, 1, 1000);
        survivalMaxBlocksPlaced = Mth.clamp(survivalMaxBlocksPlaced, 1, 100000);
        survivalMaxBlocksPerAxis = Mth.clamp(survivalMaxBlocksPerAxis, 1, 1000);
        survivalMaxMirrorSize = Mth.clamp(survivalMaxMirrorSize, 1, 1000);
        survivalMaxArrayCount = Mth.clamp(survivalMaxArrayCount, 1, 1000);
        survivalMaxArrayOffset = Mth.clamp(survivalMaxArrayOffset, 1, 1000);

        survivalDurabilityPerBlock = Mth.clamp(survivalDurabilityPerBlock, 0, 10);

        creativeReach = Mth.clamp(creativeReach, 1, 1000);
        creativeMaxBlocksPlaced = Mth.clamp(creativeMaxBlocksPlaced, 1, 100000);
        creativeMaxBlocksPerAxis = Mth.clamp(creativeMaxBlocksPerAxis, 1, 1000);
        creativeMaxMirrorSize = Mth.clamp(creativeMaxMirrorSize, 1, 1000);
        creativeMaxArrayCount = Mth.clamp(creativeMaxArrayCount, 1, 1000);
        creativeMaxArrayOffset = Mth.clamp(creativeMaxArrayOffset, 1, 1000);
    }

    public void copyFrom(ServerConfig other) {
        this.survivalAllowed = other.survivalAllowed;
        this.survivalReach = other.survivalReach;
        this.survivalMaxBlocksPlaced = other.survivalMaxBlocksPlaced;
        this.survivalMaxBlocksPerAxis = other.survivalMaxBlocksPerAxis;
        this.survivalMaxMirrorSize = other.survivalMaxMirrorSize;
        this.survivalMaxArrayCount = other.survivalMaxArrayCount;
        this.survivalMaxArrayOffset = other.survivalMaxArrayOffset;
        this.survivalAllowBreaking = other.survivalAllowBreaking;
        this.survivalOnlyPlacedBlocks = other.survivalOnlyPlacedBlocks;
        this.survivalMaxHardness = other.survivalMaxHardness;
        this.survivalRequireTools = other.survivalRequireTools;
        this.survivalDurabilityPerBlock = other.survivalDurabilityPerBlock;
        this.showWelcomeMessage = other.showWelcomeMessage;
        this.showBuildModeHint = other.showBuildModeHint;

        this.creativeReach = other.creativeReach;
        this.creativeMaxBlocksPlaced = other.creativeMaxBlocksPlaced;
        this.creativeMaxBlocksPerAxis = other.creativeMaxBlocksPerAxis;
        this.creativeMaxMirrorSize = other.creativeMaxMirrorSize;
        this.creativeMaxArrayCount = other.creativeMaxArrayCount;
        this.creativeMaxArrayOffset = other.creativeMaxArrayOffset;
    }

    public void reset() {
        copyFrom(new ServerConfig());
    }

    // --- Serialization ---

    public String toJson() {
        JsonObject obj = new JsonObject();
        obj.addProperty("survivalAllowed", survivalAllowed);
        obj.addProperty("survivalReach", survivalReach);
        obj.addProperty("survivalMaxBlocksPlaced", survivalMaxBlocksPlaced);
        obj.addProperty("survivalMaxBlocksPerAxis", survivalMaxBlocksPerAxis);
        obj.addProperty("survivalMaxMirrorSize", survivalMaxMirrorSize);
        obj.addProperty("survivalMaxArrayCount", survivalMaxArrayCount);
        obj.addProperty("survivalMaxArrayOffset", survivalMaxArrayOffset);
        obj.addProperty("survivalAllowBreaking", survivalAllowBreaking);
        obj.addProperty("survivalOnlyPlacedBlocks", survivalOnlyPlacedBlocks);
        obj.addProperty("survivalMaxHardness", survivalMaxHardness);
        obj.addProperty("survivalRequireTools", survivalRequireTools.name().toLowerCase(Locale.ROOT));
        obj.addProperty("survivalDurabilityPerBlock", survivalDurabilityPerBlock);
        obj.addProperty("showWelcomeMessage", showWelcomeMessage);
        obj.addProperty("showBuildModeHint", showBuildModeHint);

        obj.addProperty("creativeReach", creativeReach);
        obj.addProperty("creativeMaxBlocksPlaced", creativeMaxBlocksPlaced);
        obj.addProperty("creativeMaxBlocksPerAxis", creativeMaxBlocksPerAxis);
        obj.addProperty("creativeMaxMirrorSize", creativeMaxMirrorSize);
        obj.addProperty("creativeMaxArrayCount", creativeMaxArrayCount);
        obj.addProperty("creativeMaxArrayOffset", creativeMaxArrayOffset);
        return GSON.toJson(obj);
    }

    public static ServerConfig fromJson(String json) {
        ServerConfig config = new ServerConfig();
        try {
            JsonObject obj = GSON.fromJson(json, JsonObject.class);
            if (obj.has("survivalAllowed")) config.survivalAllowed = obj.get("survivalAllowed").getAsBoolean();
            if (obj.has("survivalReach")) config.survivalReach = obj.get("survivalReach").getAsInt();
            if (obj.has("survivalMaxBlocksPlaced")) config.survivalMaxBlocksPlaced = obj.get("survivalMaxBlocksPlaced").getAsInt();
            if (obj.has("survivalMaxBlocksPerAxis")) config.survivalMaxBlocksPerAxis = obj.get("survivalMaxBlocksPerAxis").getAsInt();
            if (obj.has("survivalMaxMirrorSize")) config.survivalMaxMirrorSize = obj.get("survivalMaxMirrorSize").getAsInt();
            if (obj.has("survivalMaxArrayCount")) config.survivalMaxArrayCount = obj.get("survivalMaxArrayCount").getAsInt();
            if (obj.has("survivalMaxArrayOffset")) config.survivalMaxArrayOffset = obj.get("survivalMaxArrayOffset").getAsInt();
            if (obj.has("survivalAllowBreaking")) config.survivalAllowBreaking = obj.get("survivalAllowBreaking").getAsBoolean();
            if (obj.has("survivalOnlyPlacedBlocks")) config.survivalOnlyPlacedBlocks = obj.get("survivalOnlyPlacedBlocks").getAsBoolean();
            if (obj.has("survivalMaxHardness")) config.survivalMaxHardness = obj.get("survivalMaxHardness").getAsFloat();
            if (obj.has("survivalRequireTools")) config.survivalRequireTools = RequireTools.fromJson(obj.getAsJsonPrimitive("survivalRequireTools"));
            // Up to version 4.4.1 tools either wore normally or not at all.
            if (obj.has("survivalUseDurability")) config.survivalDurabilityPerBlock = obj.get("survivalUseDurability").getAsBoolean() ? 1 : 0;
            if (obj.has("survivalDurabilityPerBlock")) config.survivalDurabilityPerBlock = obj.get("survivalDurabilityPerBlock").getAsInt();
            if (obj.has("showWelcomeMessage")) config.showWelcomeMessage = obj.get("showWelcomeMessage").getAsBoolean();
            if (obj.has("showBuildModeHint")) config.showBuildModeHint = obj.get("showBuildModeHint").getAsBoolean();

            if (obj.has("creativeReach")) config.creativeReach = obj.get("creativeReach").getAsInt();
            if (obj.has("creativeMaxBlocksPlaced")) config.creativeMaxBlocksPlaced = obj.get("creativeMaxBlocksPlaced").getAsInt();
            if (obj.has("creativeMaxBlocksPerAxis")) config.creativeMaxBlocksPerAxis = obj.get("creativeMaxBlocksPerAxis").getAsInt();
            if (obj.has("creativeMaxMirrorSize")) config.creativeMaxMirrorSize = obj.get("creativeMaxMirrorSize").getAsInt();
            if (obj.has("creativeMaxArrayCount")) config.creativeMaxArrayCount = obj.get("creativeMaxArrayCount").getAsInt();
            if (obj.has("creativeMaxArrayOffset")) config.creativeMaxArrayOffset = obj.get("creativeMaxArrayOffset").getAsInt();
        } catch (Exception ignored) {}
        config.clampAll();
        return config;
    }
}
