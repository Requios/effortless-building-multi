package nl.requios.effortlessbuilding.utilities;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import nl.requios.effortlessbuilding.mixin.KeyMappingAccessor;
import org.lwjgl.sdl.SDLMouse;

import java.nio.FloatBuffer;

import java.util.List;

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

    // Pin the preview in place, and move it around while pinned.
    public static KeyMapping anchor = new KeyMapping(
            "key.effortlessbuilding.anchor",
            InputConstants.KEY_NUMPADENTER,
            CATEGORY
    );

    public static KeyMapping nudgeForward = new KeyMapping(
            "key.effortlessbuilding.nudge_forward",
            InputConstants.KEY_UP,
            CATEGORY
    );

    public static KeyMapping nudgeBack = new KeyMapping(
            "key.effortlessbuilding.nudge_back",
            InputConstants.KEY_DOWN,
            CATEGORY
    );

    public static KeyMapping nudgeLeft = new KeyMapping(
            "key.effortlessbuilding.nudge_left",
            InputConstants.KEY_LEFT,
            CATEGORY
    );

    public static KeyMapping nudgeRight = new KeyMapping(
            "key.effortlessbuilding.nudge_right",
            InputConstants.KEY_RIGHT,
            CATEGORY
    );

    public static KeyMapping nudgeUp = new KeyMapping(
            "key.effortlessbuilding.nudge_up",
            InputConstants.KEY_PAGEUP,
            CATEGORY
    );

    public static KeyMapping nudgeDown = new KeyMapping(
            "key.effortlessbuilding.nudge_down",
            InputConstants.KEY_PAGEDOWN,
            CATEGORY
    );

    /** All keybindings, for the loaders to register. */
    public static final List<KeyMapping> ALL = List.of(openRadialMenu, openModifiersScreen, undo, redo,
            anchor, nudgeForward, nudgeBack, nudgeLeft, nudgeRight, nudgeUp, nudgeDown);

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
