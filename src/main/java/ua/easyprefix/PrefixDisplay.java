package ua.easyprefix;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
/** Initial nameplate display integration; TAB/team formatting is not implemented yet. */
public final class PrefixDisplay {
 private PrefixDisplay(){}
 public static void apply(ServerPlayer player,String prefix){
  player.setCustomName(Component.literal(prefix+player.getGameProfile().name())); player.setCustomNameVisible(true);
 }
}
