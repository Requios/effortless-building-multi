package nl.requios.effortlessbuilding;

import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;
import nl.requios.effortlessbuilding.screen.ClientConfigScreen;

/**
 * Isolated in its own class so that {@code ConfigScreenHandler} and {@code ClientConfigScreen}
 * are never loaded on a dedicated server (they reference client-only {@code Screen}).
 */
public final class ForgeConfigScreenRegistrar {

    public static void register() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new ClientConfigScreen()));
    }
}
