package nl.requios.effortlessbuilding.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;

import java.util.Collection;
import java.util.UUID;

/** Runs the shared {@link BuildScenarios} on NeoForge: {@code gradlew :neoforge:runGameTestServer}. */
@Mod("effortlessbuilding_gametest")
public class NeoForgeGameTests {

    public NeoForgeGameTests(IEventBus eventBus) {
        eventBus.addListener((RegisterGameTestsEvent event) -> event.register(Scenarios.class));
        NeoForge.EVENT_BUS.addListener((BlockEvent.BreakEvent event) -> {
            if (BuildScenarios.PROTECTED.contains(event.getPos())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((BlockEvent.EntityPlaceEvent event) -> {
            if (BuildScenarios.PROTECTED.contains(event.getPos())) event.setCanceled(true);
        });
    }

    @GameTestHolder("effortlessbuilding_gametest")
    public static class Scenarios {

        @GameTestGenerator
        public static Collection<TestFunction> scenarios() {
            return BuildScenarios.all().entrySet().stream().map(test -> new TestFunction(
                    "effortlessbuilding", test.getKey(), "effortlessbuilding_gametest:empty", 100, 0, true,
                    helper -> BuildScenarios.run(helper,
                            h -> new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "Builder")),
                            test.getValue()))).toList();
        }
    }
}
