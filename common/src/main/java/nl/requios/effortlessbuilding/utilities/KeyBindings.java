package nl.requios.effortlessbuilding.utilities;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import nl.requios.effortlessbuilding.mixin.KeyMappingAccessor;
import org.lwjgl.sdl.SDLMouse;

import java.nio.FloatBuffer;

/**
 * Central holder for all mod keybindings.
 * Instances are created here; loader-specific code registers them.
 */
public class KeyBindings {

    public static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("effortlessbuilding", "keybindings"));

    public static KeyMapping openRadialMenu = new KeyMapping(
            "key.effortlessbuilding.open_radial_menu",
            InputConstants.KEY_LALT,
            CATEGORY
    );
    
    public static KeyMapping openModifiersScreen = new KeyMapping(
            "key.effortlessbuilding.open_modifiers_screen",
            InputConstants.KEY_ADD,
            CATEGORY
    );

    public static KeyMapping undo = new KeyMapping(
            "key.effortlessbuilding.undo.desc",
            InputConstants.KEY_Z,
            CATEGORY
    );

    public static KeyMapping redo = new KeyMapping(
            "key.effortlessbuilding.redo.desc",
            InputConstants.KEY_Y,
            CATEGORY
    );

    /**
     * Checks if the physical key bound to a KeyMapping is currently held down.
     * Unlike KeyMapping.isDown(), this works even when a Screen is open.
     */
    public static boolean isKeyDown(KeyMapping keyMapping) {
        InputConstants.Key key = ((KeyMappingAccessor) keyMapping).effortlessbuilding$getKey();
        // Unbound keys have no scancode to query.
        if (key.equals(InputConstants.UNKNOWN)) return false;

        if (key.getType() == InputConstants.Type.MOUSE) {
            int pressedButtons = SDLMouse.SDL_GetMouseState((FloatBuffer) null, null);
            return (pressedButtons & 1 << key.getValue() - 1) != 0;
        }
        return InputConstants.isKeyDown(key.getValue());
    }
}
