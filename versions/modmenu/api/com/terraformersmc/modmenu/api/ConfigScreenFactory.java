// Compile-only signature. Mod Menu supplies the runtime interface.
package com.terraformersmc.modmenu.api;

import net.minecraft.client.gui.screens.Screen;

public interface ConfigScreenFactory<S extends Screen> {
    S create(Screen parent);
}
