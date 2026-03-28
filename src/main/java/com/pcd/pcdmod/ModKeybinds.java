package com.pcd.pcdmod;

import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;

public class ModKeybinds {

    // Default key: R — players can rebind this in Options → Controls.
    public static KeyBinding rerollKey;

    public static void register() {
        rerollKey = new KeyBinding(
                "key.tradereroller.reroll",   // translation key (localisation-friendly)
                Keyboard.KEY_R,
                "key.categories.tradereroller" // separate category in the Controls screen
        );
        ClientRegistry.registerKeyBinding(rerollKey);
    }
}
