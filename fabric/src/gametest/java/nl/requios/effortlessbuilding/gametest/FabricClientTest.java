package nl.requios.effortlessbuilding.gametest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Runs the {@link ClientTest} on Fabric: {@code gradlew :fabric:runClientTest}. */
public class FabricClientTest implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(new ClientTest()::tick);
    }
}
