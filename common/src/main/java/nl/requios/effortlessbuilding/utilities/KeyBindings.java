package nl.requios.effortlessbuilding.utilities;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import nl.requios.effortlessbuilding.mixin.KeyMappingAccessor;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Central holder for all mod keybindings.
 * Instances are created here; loader-specific code registers them.
 */
public class KeyBindings {

    public static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(ResourceLocation.fromNamespaceAndPath("effortlessbuilding", "keybindings"));

    public static KeyMapping openRadialMenu = new KeyMapping(
            "key.effortlessbuilding.open_radial_menu",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT_ALT,
            CATEGORY
    );
    
    public static KeyMapping openModifiersScreen = new KeyMapping(
            "key.effortlessbuilding.open_modifiers_screen",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_KP_ADD,
            CATEGORY
    );

    public static KeyMapping undo = new KeyMapping(
            "key.effortlessbuilding.undo.desc",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            CATEGORY
    );

    public static KeyMapping redo = new KeyMapping(
            "key.effortlessbuilding.redo.desc",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Y,
            CATEGORY
    );

    // Pin the preview in place, and move it around while pinned.
    public static KeyMapping anchor = new KeyMapping(
            "key.effortlessbuilding.anchor",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_KP_ENTER,
            CATEGORY
    );

    public static KeyMapping nudgeForward = new KeyMapping(
            "key.effortlessbuilding.nudge_forward",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_UP,
            CATEGORY
    );

    public static KeyMapping nudgeBack = new KeyMapping(
            "key.effortlessbuilding.nudge_back",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_DOWN,
            CATEGORY
    );

    public static KeyMapping nudgeLeft = new KeyMapping(
            "key.effortlessbuilding.nudge_left",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT,
            CATEGORY
    );

    public static KeyMapping nudgeRight = new KeyMapping(
            "key.effortlessbuilding.nudge_right",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT,
            CATEGORY
    );

    public static KeyMapping nudgeUp = new KeyMapping(
            "key.effortlessbuilding.nudge_up",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_PAGE_UP,
            CATEGORY
    );

    public static KeyMapping nudgeDown = new KeyMapping(
            "key.effortlessbuilding.nudge_down",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_PAGE_DOWN,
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
        // GLFW logs an error for every query of a key that does not exist, so skip unbound keys.
        if (key.equals(InputConstants.UNKNOWN)) return false;

        var window = Minecraft.getInstance().getWindow();
        if (key.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window.handle(), key.getValue()) == GLFW.GLFW_PRESS;
        }
        return InputConstants.isKeyDown(window, key.getValue());
    }
}
