package nl.requios.effortlessbuilding.platform;

import nl.requios.effortlessbuilding.Constants;
import nl.requios.effortlessbuilding.platform.services.INetworkHelper;
import nl.requios.effortlessbuilding.platform.services.IPlatformHelper;

import java.util.ServiceLoader;

// Service loaders are a built-in Java feature that allow us to locate implementations of an interface that vary from one
// environment to another. In the context of MultiLoader we use this feature to access a mock API in the common code that
// is swapped out for the platform specific implementation at runtime.
public class Services {

    // In this example we provide a platform helper which provides information about what platform the mod is running on.
    // For example this can be used to check if the code is running on Forge vs Fabric, or to ask the modloader if another
    // mod is loaded.
    public static final IPlatformHelper PLATFORM = load(IPlatformHelper.class);
    public static final INetworkHelper NETWORK = load(INetworkHelper.class);

    // This code is used to load a service for the current environment. Your implementation of the service must be defined
    // manually by including a text file in META-INF/services named with the fully qualified class name of the service.
    // Inside the file you should write the fully qualified class name of the implementation to load for the platform. For
    // example our file on Forge points to ForgePlatformHelper while Fabric points to FabricPlatformHelper.
    public static <T> T load(Class<T> clazz) {

        // The merged jar lists the implementations of both loaders, so only pick the one for the loader we run on.
        String prefix = isNeoForge() ? "NeoForge" : "Fabric";
        final T loadedService = ServiceLoader.load(clazz)
                .stream()
                .filter(provider -> provider.type().getSimpleName().startsWith(prefix))
                .findFirst()
                .map(ServiceLoader.Provider::get)
                .orElseThrow(() -> new NullPointerException("Failed to load service for " + clazz.getName()));
        Constants.LOG.debug("Loaded {} for service {}", loadedService, clazz);
        return loadedService;
    }

    private static boolean isNeoForge() {
        // Fabric mods such as CreativeCore ship copies of NeoForge annotations like @Mod, so look for the loader itself.
        try {
            Class.forName("net.neoforged.fml.loading.FMLEnvironment", false, Services.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
