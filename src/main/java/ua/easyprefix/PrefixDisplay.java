package ua.easyprefix;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Applies the current prefix to a player's visible nameplate. */
public final class PrefixDisplay {
    private PrefixDisplay() {}

    public static void apply(ServerPlayer player, String prefix) {
        if (prefix == null || prefix.isEmpty()) {
            player.setCustomName(null);
            player.setCustomNameVisible(false);
            return;
        }
        player.setCustomName(Component.literal(prefix + player.getGameProfile().name()));
        player.setCustomNameVisible(true);
    }
}
