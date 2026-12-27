package nl.requios.effortlessbuilding.gametest;

import com.mojang.authlib.GameProfile;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;

import java.util.Collection;
import java.util.UUID;

/** Runs the shared {@link BuildScenarios} on Fabric: {@code gradlew :fabric:runGametest}. */
public class FabricGameTests implements ModInitializer {

    @Override
    public void onInitialize() {
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
                !BuildScenarios.PROTECTED.contains(pos));
    }

    @GameTestGenerator
    public Collection<TestFunction> scenarios() {
        return BuildScenarios.all().entrySet().stream().map(test -> new TestFunction(
                "effortlessbuilding", test.getKey(), "effortlessbuilding_gametest:empty", 100, 0, true,
                helper -> BuildScenarios.run(helper,
                        h -> FakePlayer.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "Builder")),
                        test.getValue()))).toList();
    }
}
