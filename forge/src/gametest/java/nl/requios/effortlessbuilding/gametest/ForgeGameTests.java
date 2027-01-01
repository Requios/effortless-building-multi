package nl.requios.effortlessbuilding.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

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
            List<TestFunction> tests = new ArrayList<>();
            BuildScenarios.all().forEach((name, test) -> tests.add(test(name,
                    helper -> BuildScenarios.run(helper, Scenarios::player, test))));
            LegacyItemScenarios.all().forEach((name, test) -> tests.add(test(name, helper -> {
                test.accept(player(helper));
                helper.succeed();
            })));
            return tests;
        }

        private static TestFunction test(String name, Consumer<GameTestHelper> test) {
            return new TestFunction("effortlessbuilding", name, "effortlessbuilding_gametest:empty", 100, 0, true, test);
        }

        private static FakePlayer player(GameTestHelper helper) {
            return new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "Builder"));
        }
    }
}
