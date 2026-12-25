package com.ciallo.util;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/**
 * Key bindings for HudBro. The key can be changed in Options -> Controls.
 */
public final class KeyBinds {
    public static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("hudbro", "main"));

    /** Opens the HudBro main screen (theme / scale / opacity / blur). Default: H. */
    public static final KeyMapping OPEN_MENU = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.hudbro.open_menu",
            InputConstants.KEY_H,
            CATEGORY
    ));

    /**
     * Opens the HUD editor (element list + drag + settings). Default: J. Right Shift used to be the
     * default, but several other mods bind it too, so it is only kept for existing, non-conflicting
     * options; see the migration in {@code HudBro}.
     */
    public static final KeyMapping OPEN_EDITOR = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.hudbro.open_editor",
            InputConstants.KEY_J,
            CATEGORY
    ));

    /** Toggles the automatic sprint module. Default: M. */
    public static final KeyMapping TOGGLE_SPRINT = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.hudbro.toggle_sprint",
            InputConstants.KEY_M,
            CATEGORY
    ));

    /** Toggles the automatic sneak module. Default: N. */
    public static final KeyMapping TOGGLE_SNEAK = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.hudbro.toggle_sneak",
            InputConstants.KEY_N,
            CATEGORY
    ));

    /** The old default editor key, kept so binding conflicts can be migrated. */
    public static final String LEGACY_OPEN_EDITOR_KEY =
            InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_RSHIFT).getName();

    /** Keys tried, in order, when the default editor key is already taken by another mod. */
    public static final int[] EDITOR_FALLBACK_KEYS = {
            InputConstants.KEY_J,
            InputConstants.KEY_M,
            InputConstants.KEY_F8,
            InputConstants.KEY_F9,
            InputConstants.KEY_F10,
            InputConstants.KEY_F7,
            InputConstants.KEY_END,
            InputConstants.KEY_PAGEUP,
            InputConstants.KEY_HOME,
            InputConstants.KEY_INSERT
    };

    /**
     * Starts FreeLook using the perspective configured in the module settings. Default: unbound, the
     * player picks a key in Options -> Controls.
     */
    public static final KeyMapping FREE_LOOK = unbound("key.hudbro.free_look");

    /** Starts FreeLook directly in first person. Default: unbound. */
    public static final KeyMapping FREE_LOOK_FIRST_PERSON = unbound("key.hudbro.free_look_first");

    /** Starts FreeLook directly in the front facing third person view. Default: unbound. */
    public static final KeyMapping FREE_LOOK_SECOND_PERSON = unbound("key.hudbro.free_look_second");

    /** Starts FreeLook directly in the back facing third person view. Default: unbound. */
    public static final KeyMapping FREE_LOOK_THIRD_PERSON = unbound("key.hudbro.free_look_third");

    private KeyBinds() {
    }

    /** Registers a key that starts out unbound. */
    private static KeyMapping unbound(String name) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(
                name,
                InputConstants.UNKNOWN.getValue(),
                CATEGORY
        ));
    }

    /**
     * Must be called from the client initializer: key bindings have to be registered before the
     * game options are created, so the class cannot be initialised lazily on first key press.
     */
    public static void init() {
    }
}
