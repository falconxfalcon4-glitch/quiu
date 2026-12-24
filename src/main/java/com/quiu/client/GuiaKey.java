package com.quiu.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** Tecla (G por defecto, se cambia en Controles) que abre la guia de Quiu. */
public final class GuiaKey {
    private GuiaKey() {}

    public static final KeyBinding TECLA = new KeyBinding("key.quiu.guia",
            InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.quiu");

    public static void register() {
        KeyBindingHelper.registerKeyBinding(TECLA);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (TECLA.wasPressed()) {
                if (client.world != null && client.currentScreen == null) client.setScreen(new GuiaScreen());
            }
        });
    }
}
