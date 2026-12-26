package nl.requios.effortlessbuilding.gametest;

import com.mojang.authlib.GameProfile;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

import java.util.UUID;

/** Runs the shared {@link BuildScenarios} on Fabric: {@code gradlew :fabric:runGametest}. */
public class FabricGameTests implements ModInitializer {

    @Override
    public void onInitialize() {
        BuildScenarios.all().forEach((name, scenario) -> Registry.register(BuiltInRegistries.TEST_FUNCTION,
                Identifier.fromNamespaceAndPath("effortlessbuilding_gametest", name),
                helper -> BuildScenarios.run(helper,
                        h -> FakePlayer.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "Builder")), scenario)));

        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
                !BuildScenarios.PROTECTED.contains(pos));
    }
}
