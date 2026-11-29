package ua.easyprefix.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.server.permissions.Permissions;

public final class EasyPrefixClient implements ClientModInitializer {
    private static KeyMapping openMenu;

    @Override
    public void onInitializeClient() {
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) ->
            !GroupsScreen.handleServerMessage(message.getString()));

        openMenu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.easyprefix.open",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_RSHIFT,
            KeyMapping.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            while (openMenu.consumeClick()) {
                if (minecraft.player != null
                    && minecraft.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                    minecraft.gui.setScreen(new EasyPrefixScreen());
                }
            }
        });
    }
}
