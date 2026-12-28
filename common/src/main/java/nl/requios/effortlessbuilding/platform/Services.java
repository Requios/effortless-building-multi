package nl.requios.effortlessbuilding.platform;

import nl.requios.effortlessbuilding.Constants;
import nl.requios.effortlessbuilding.platform.services.INetworkHelper;
import nl.requios.effortlessbuilding.platform.services.IPlatformHelper;

// Gives the common code access to things that differ per mod loader. The interfaces are in the services package, and each
// loader project has its own implementation of them.
public class Services {

    // In this example we provide a platform helper which provides information about what platform the mod is running on.
    // For example this can be used to check if the code is running on Forge vs Fabric, or to ask the modloader if another
    // mod is loaded.
    public static final IPlatformHelper PLATFORM = load(IPlatformHelper.class);
    public static final INetworkHelper NETWORK = load(INetworkHelper.class);

    // Loads the implementation for the loader we run on, named after the interface: IPlatformHelper is implemented by
    // FabricPlatformHelper and NeoForgePlatformHelper. The merged jar holds both. A ServiceLoader is not safe there: it
    // also inspects the class of the other loader when that happens to be listed first, which crashes.
    public static <T> T load(Class<T> clazz) {

        String loader = isNeoForge() ? "NeoForge" : "Fabric";
        String name = Services.class.getPackageName() + "." + loader + clazz.getSimpleName().substring(1);
        try {
            final T loadedService = clazz.cast(Class.forName(name).getConstructor().newInstance());
            Constants.LOG.debug("Loaded {} for service {}", loadedService, clazz);
            return loadedService;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to load " + name, e);
        }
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
