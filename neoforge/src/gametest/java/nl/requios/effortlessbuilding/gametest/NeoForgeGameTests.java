package nl.requios.effortlessbuilding.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.UUID;
import java.util.function.Consumer;

/** Runs the shared {@link BuildScenarios} on NeoForge: {@code gradlew :neoforge:runGameTestServer}. */
@Mod("effortlessbuilding_gametest")
public class NeoForgeGameTests {

    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "effortlessbuilding_gametest");

    public NeoForgeGameTests(IEventBus eventBus) {
        BuildScenarios.all().forEach((name, scenario) -> TESTS.register(name, () ->
                helper -> BuildScenarios.run(helper,
                        h -> new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "Builder")), scenario)));
        TESTS.register(eventBus);

        NeoForge.EVENT_BUS.addListener((BreakBlockEvent event) -> {
            if (BuildScenarios.PROTECTED.contains(event.getPos())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((BlockEvent.EntityPlaceEvent event) -> {
            if (BuildScenarios.PROTECTED.contains(event.getPos())) event.setCanceled(true);
        });
    }
}
