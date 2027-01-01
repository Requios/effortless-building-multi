package nl.requios.effortlessbuilding.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.gametest.GameTestHolder;

import java.util.Collection;
import java.util.UUID;

/** Runs the shared {@link BuildScenarios} on Forge: {@code gradlew :forge:runGameTestServer}. */
@Mod("effortlessbuilding_gametest")
public class ForgeGameTests {

    public ForgeGameTests() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener((RegisterGameTestsEvent event) -> event.register(Scenarios.class));
        MinecraftForge.EVENT_BUS.addListener((BlockEvent.BreakEvent event) -> {
            if (BuildScenarios.PROTECTED.contains(event.getPos())) event.setCanceled(true);
        });
        MinecraftForge.EVENT_BUS.addListener((BlockEvent.EntityPlaceEvent event) -> {
            if (BuildScenarios.PROTECTED.contains(event.getPos())) event.setCanceled(true);
        });
        if (FMLEnvironment.dist.isClient()) ClientTicks.register();
    }

    /** Runs the {@link ClientTest} on Forge: {@code gradlew :forge:runClientTest}. */
    private static class ClientTicks {
        static void register() {
            ClientTest test = new ClientTest();
            MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
                if (event.phase == TickEvent.Phase.END) test.tick(Minecraft.getInstance());
            });
        }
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
