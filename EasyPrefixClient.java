package ua.easyprefix.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public final class EasyPrefixClient implements ClientModInitializer {
    private static KeyMapping openMenu;

    @Override
    public void onInitializeClient() {
        openMenu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "key.easyprefix.open", GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.consumeClick()) {
                if (client.player != null) client.setScreen(new EasyPrefixScreen());
            }
        });
    }

    private static final class EasyPrefixScreen extends Screen {
        protected EasyPrefixScreen() { super(Component.literal("EasyPrefix")); }
        @Override
        protected void init() {
            int cx = width / 2;
            int top = height / 2 - 60;
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal("Players"), b -> showInfo("Player list is loaded from the server in the next networking milestone."))
                .bounds(cx - 100, top, 200, 20).build());
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal("Edit prefixes"), b -> showInfo("Prefix editor is being connected to the server."))
                .bounds(cx - 100, top + 25, 200, 20).build());
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal("Groups"), b -> showInfo("Group management is being connected to the server."))
                .bounds(cx - 100, top + 50, 200, 20).build());
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal("Teleport"), b -> showInfo("Use /easyprefix tp <player> for now."))
                .bounds(cx - 100, top + 75, 200, 20).build());
            addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(cx - 100, top + 105, 200, 20).build());
        }
        private void showInfo(String message) {
            if (minecraft != null && minecraft.player != null) minecraft.player.displayClientMessage(Component.literal(message), false);
        }
        @Override public boolean isPauseScreen() { return false; }
    }
}
