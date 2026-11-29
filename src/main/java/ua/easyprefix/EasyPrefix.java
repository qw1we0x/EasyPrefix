package ua.easyprefix;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

public final class EasyPrefix implements ModInitializer {
    public static final String MOD_ID="easyprefix";
    private static final Gson GSON=new Gson();

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(PrefixStore::load);
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->{
            PrefixStore.rememberPlayer(server,handler.player.getUUID(),handler.player.getGameProfile().name());
            PrefixDisplay.apply(handler.player,PrefixStore.getEffectivePrefix(handler.player.getUUID()));
        });

        CommandRegistrationCallback.EVENT.register((dispatcher,registryAccess,environment)->
            dispatcher.register(Commands.literal("easyprefix")
                .requires(source->source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(Commands.literal("help").executes(ctx->{
                    ctx.getSource().sendSuccess(()->Component.literal("EasyPrefix: prefix, groupcreate, grouprename, groupdelete, groupadd, groupremove, groups"),false);
                    return 1;
                }))
                .then(Commands.literal("prefix")
                    .then(Commands.argument("player",StringArgumentType.word())
                        .then(Commands.argument("text",StringArgumentType.greedyString()).executes(ctx->{
                            ServerPlayer target=findPlayer(ctx.getSource(),StringArgumentType.getString(ctx,"player"));
                            if(target==null)return 0;
                            PrefixStore.setPrefix(ctx.getSource().getServer(),target.getUUID(),StringArgumentType.getString(ctx,"text"));
                            PrefixDisplay.apply(target,PrefixStore.getEffectivePrefix(target.getUUID()));
                            ctx.getSource().sendSuccess(()->Component.literal("Prefix updated for "+target.getGameProfile().name()),true);
                            return 1;
                        }))))
                .then(Commands.literal("groupcreate")
                    .then(Commands.argument("name",StringArgumentType.word())
                        .then(Commands.argument("prefix",StringArgumentType.greedyString()).executes(ctx->{
                            String name=StringArgumentType.getString(ctx,"name"), prefix=StringArgumentType.getString(ctx,"prefix");
                            if(!PrefixStore.createGroup(ctx.getSource().getServer(),name,prefix)){
                                ctx.getSource().sendFailure(Component.literal("Group already exists: "+name)); return 0;
                            }
                            ctx.getSource().sendSuccess(()->Component.literal("Group created: "+name),true);
                            sendGroups(ctx.getSource()); return 1;
                        }))))
                .then(Commands.literal("grouprename")
                    .then(Commands.argument("oldName",StringArgumentType.word())
                        .then(Commands.argument("newName",StringArgumentType.word())
                            .then(Commands.argument("prefix",StringArgumentType.greedyString()).executes(ctx->{
                                String oldName=StringArgumentType.getString(ctx,"oldName");
                                String newName=StringArgumentType.getString(ctx,"newName");
                                String prefix=StringArgumentType.getString(ctx,"prefix");
                                if(!PrefixStore.updateGroup(ctx.getSource().getServer(),oldName,newName,prefix)){
                                    ctx.getSource().sendFailure(Component.literal("Could not update group. Check its name.")); return 0;
                                }
                                refreshPlayers(ctx.getSource(),newName);
                                ctx.getSource().sendSuccess(()->Component.literal("Group updated: "+newName),true);
                                sendGroups(ctx.getSource()); sendMembers(ctx.getSource(),newName); return 1;
                            })))))
                .then(Commands.literal("groupdelete")
                    .then(Commands.argument("name",StringArgumentType.word()).executes(ctx->{
                        String name=StringArgumentType.getString(ctx,"name");
                        if(!PrefixStore.deleteGroup(ctx.getSource().getServer(),name)){
                            ctx.getSource().sendFailure(Component.literal("Unknown group: "+name)); return 0;
                        }
                        for(ServerPlayer player:ctx.getSource().getServer().getPlayerList().getPlayers())
                            PrefixDisplay.apply(player,PrefixStore.getEffectivePrefix(player.getUUID()));
                        ctx.getSource().sendSuccess(()->Component.literal("Group deleted: "+name),true);
                        sendGroups(ctx.getSource()); return 1;
                    })))
                .then(Commands.literal("groupadd")
                    .then(Commands.argument("player",StringArgumentType.word())
                        .then(Commands.argument("group",StringArgumentType.word()).executes(ctx->{
                            ServerPlayer target=findPlayer(ctx.getSource(),StringArgumentType.getString(ctx,"player"));
                            if(target==null)return 0;
                            String group=StringArgumentType.getString(ctx,"group");
                            if(!PrefixStore.hasGroup(group)){
                                ctx.getSource().sendFailure(Component.literal("Unknown group: "+group)); return 0;
                            }
                            PrefixStore.setGroup(ctx.getSource().getServer(),target.getUUID(),target.getGameProfile().name(),group);
                            PrefixDisplay.apply(target,PrefixStore.getEffectivePrefix(target.getUUID()));
                            ctx.getSource().sendSuccess(()->Component.literal(target.getGameProfile().name()+" added to "+group),true);
                            sendMembers(ctx.getSource(),group); return 1;
                        }))))
                .then(Commands.literal("groupremove")
                    .then(Commands.argument("player",StringArgumentType.word()).executes(ctx->{
                        String name=StringArgumentType.getString(ctx,"player");
                        ServerPlayer online=ctx.getSource().getServer().getPlayerList().getPlayerByName(name);
                        UUID id=online!=null?online.getUUID():PrefixStore.findPlayerIdByName(name);
                        if(id==null || PrefixStore.getGroup(id).isEmpty()){
                            ctx.getSource().sendFailure(Component.literal("Player is not in a group: "+name)); return 0;
                        }
                        String oldGroup=PrefixStore.getGroup(id);
                        PrefixStore.removeFromGroup(ctx.getSource().getServer(),id);
                        if(online!=null) PrefixDisplay.apply(online,PrefixStore.getPersonalPrefix(id));
                        ctx.getSource().sendSuccess(()->Component.literal(name+" removed from group"),true);
                        sendMembers(ctx.getSource(),oldGroup); return 1;
                    })))
                .then(Commands.literal("groups").executes(ctx->{sendGroups(ctx.getSource());return 1;}))
                .then(Commands.literal("groupmembers")
                    .then(Commands.argument("group",StringArgumentType.word()).executes(ctx->{
                        String group=StringArgumentType.getString(ctx,"group");
                        if(!PrefixStore.hasGroup(group)){
                            ctx.getSource().sendFailure(Component.literal("Unknown group: "+group)); return 0;
                        }
                        sendMembers(ctx.getSource(),group); return 1;
                    })))
            )
        );
    }

    private static ServerPlayer findPlayer(CommandSourceStack source,String name) {
        ServerPlayer player=source.getServer().getPlayerList().getPlayerByName(name);
        if(player==null) source.sendFailure(Component.literal("Player is not online: "+name));
        return player;
    }
    private static void refreshPlayers(CommandSourceStack source,String group) {
        for(ServerPlayer player:source.getServer().getPlayerList().getPlayers())
            if(PrefixStore.getGroup(player.getUUID()).equals(group))
                PrefixDisplay.apply(player,PrefixStore.getEffectivePrefix(player.getUUID()));
    }
    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
    private static void sendGroups(CommandSourceStack source) {
        JsonArray array=new JsonArray();
        for(Map.Entry<String,String> entry:PrefixStore.getGroups().entrySet()){
            JsonObject group=new JsonObject(); group.addProperty("name",entry.getKey()); group.addProperty("prefix",entry.getValue()); array.add(group);
        }
        source.sendSuccess(()->Component.literal("EP_DATA:GROUPS:"+encode(GSON.toJson(array))),false);
    }
    private static void sendMembers(CommandSourceStack source,String group) {
        JsonArray array=new JsonArray();
        for(String name:PrefixStore.getGroupMembers(group)) array.add(name);
        source.sendSuccess(()->Component.literal("EP_DATA:MEMBERS:"+encode(group)+":"+encode(GSON.toJson(array))),false);
    }
}
