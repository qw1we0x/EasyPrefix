package ua.easyprefix.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class GroupsScreen extends Screen {
    private static GroupsScreen active;
    private final Screen parent;
    private final List<GroupEntry> groups=new ArrayList<>();
    private final List<String> members=new ArrayList<>();
    private String selectedGroup;
    private String selectedPrefix="";
    private String editingOldName="";
    private EditBox nameField,prefixField,playerField;
    private String status="Завантаження груп...";
    private int groupPage,memberPage;
    private record GroupEntry(String name,String prefix) {}

    public GroupsScreen(Screen parent) {
        super(Component.literal("EasyPrefix — групи"));
        this.parent=parent; active=this;
        sendCommand("groups");
    }
    public static boolean handleServerMessage(String message) {
        if(active==null || !message.startsWith("EP_DATA:")) return false;
        active.acceptData(message); return true;
    }
    private void acceptData(String message) {
        try {
            if(message.startsWith("EP_DATA:GROUPS:")) {
                JsonArray array=JsonParser.parseString(decode(message.substring("EP_DATA:GROUPS:".length()))).getAsJsonArray();
                groups.clear();
                for(int i=0;i<array.size();i++){
                    JsonObject item=array.get(i).getAsJsonObject();
                    groups.add(new GroupEntry(item.get("name").getAsString(),item.get("prefix").getAsString()));
                }
                groups.sort(Comparator.comparing(GroupEntry::name,String.CASE_INSENSITIVE_ORDER));
                status="Груп: "+groups.size();
                if(selectedGroup!=null){
                    GroupEntry entry=findGroup(selectedGroup);
                    if(entry==null) selectedGroup=null; else selectedPrefix=entry.prefix();
                }
                rebuild();
            } else if(message.startsWith("EP_DATA:MEMBERS:")) {
                String rest=message.substring("EP_DATA:MEMBERS:".length());
                int split=rest.indexOf(':'); if(split<0)return;
                if(!decode(rest.substring(0,split)).equals(selectedGroup))return;
                JsonArray array=JsonParser.parseString(decode(rest.substring(split+1))).getAsJsonArray();
                members.clear();
                for(int i=0;i<array.size();i++)members.add(array.get(i).getAsString());
                members.sort(String.CASE_INSENSITIVE_ORDER);
                status="Учасників: "+members.size(); rebuild();
            }
        } catch(RuntimeException e) { status="Не вдалося прочитати відповідь сервера."; rebuild(); }
    }
    private static String decode(String value) {
        return new String(Base64.getUrlDecoder().decode(value),StandardCharsets.UTF_8);
    }
    @Override protected void init() {
        int left=width/2-160, top=Math.max(12,height/2-145);
        if(selectedGroup==null) {
            nameField=new EditBox(font,left,top+46,320,20,Component.literal("Назва групи"));
            nameField.setMaxLength(32); nameField.setHint(Component.literal("Назва групи")); addRenderableWidget(nameField);
            prefixField=new EditBox(font,left,top+74,320,20,Component.literal("Префікс групи"));
            prefixField.setMaxLength(64); prefixField.setHint(Component.literal("Префікс: &7[Модератор] &6")); addRenderableWidget(prefixField);
            addRenderableWidget(Button.builder(Component.literal("Створити групу"),b->createGroup()).bounds(left,top+102,154,20).build());
            addRenderableWidget(Button.builder(Component.literal("Оновити список"),b->requestGroups()).bounds(left+162,top+102,158,20).build());
            int rows=Math.min(6,Math.max(1,(height-top-160)/24));
            int start=groupPage*rows,end=Math.min(groups.size(),start+rows);
            for(int i=start;i<end;i++){
                GroupEntry group=groups.get(i); int y=top+132+(i-start)*24;
                String label=group.name()+"  |  "+(group.prefix().isBlank()?"(без префікса)":group.prefix());
                addRenderableWidget(Button.builder(Component.literal(label),b->openGroup(group)).bounds(left,y,320,21).build());
            }
            int py=top+132+rows*24;
            addRenderableWidget(Button.builder(Component.literal("←"),b->{groupPage=Math.max(0,groupPage-1);rebuild();}).bounds(left,py,60,20).build());
            addRenderableWidget(Button.builder(Component.literal("→"),b->{groupPage=Math.min(Math.max(0,(groups.size()-1)/rows),groupPage+1);rebuild();}).bounds(left+68,py,60,20).build());
        } else {
            nameField=new EditBox(font,left,top+46,320,20,Component.literal("Назва групи"));
            nameField.setMaxLength(32); nameField.setValue(selectedGroup); addRenderableWidget(nameField);
            prefixField=new EditBox(font,left,top+74,320,20,Component.literal("Префікс групи"));
            prefixField.setMaxLength(64); prefixField.setValue(selectedPrefix); addRenderableWidget(prefixField);
            addRenderableWidget(Button.builder(Component.literal("Зберегти зміни"),b->saveGroup()).bounds(left,top+102,154,20).build());
            addRenderableWidget(Button.builder(Component.literal("Видалити групу"),b->deleteGroup()).bounds(left+162,top+102,158,20).build());
            playerField=new EditBox(font,left,top+132,220,20,Component.literal("Нік гравця"));
            playerField.setMaxLength(16); playerField.setHint(Component.literal("Нік для додавання")); addRenderableWidget(playerField);
            addRenderableWidget(Button.builder(Component.literal("Додати"),b->addPlayer()).bounds(left+226,top+132,94,20).build());
            int rows=Math.min(5,Math.max(1,(height-top-205)/23));
            int start=memberPage*rows,end=Math.min(members.size(),start+rows);
            for(int i=start;i<end;i++){
                String member=members.get(i); int y=top+162+(i-start)*23;
                addRenderableWidget(Button.builder(Component.literal(member),b->{}).bounds(left,y,220,20).build());
                addRenderableWidget(Button.builder(Component.literal("Видалити"),b->removePlayer(member)).bounds(left+226,y,94,20).build());
            }
            int py=top+162+rows*23;
            addRenderableWidget(Button.builder(Component.literal("←"),b->{memberPage=Math.max(0,memberPage-1);rebuild();}).bounds(left,py,60,20).build());
            addRenderableWidget(Button.builder(Component.literal("→"),b->{memberPage=Math.min(Math.max(0,(members.size()-1)/rows),memberPage+1);rebuild();}).bounds(left+68,py,60,20).build());
            addRenderableWidget(Button.builder(Component.literal("Назад до груп"),b->{selectedGroup=null;requestGroups();rebuild();}).bounds(left+140,py,180,20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Закрити"),b->onClose()).bounds(left,height-28,320,20).build());
    }
    private GroupEntry findGroup(String name) {
        for(GroupEntry group:groups)if(group.name().equals(name))return group; return null;
    }
    private void openGroup(GroupEntry group) {
        selectedGroup=group.name(); editingOldName=group.name(); selectedPrefix=group.prefix();
        members.clear(); memberPage=0; rebuild(); sendCommand("groupmembers "+selectedGroup);
    }
    private void createGroup() {
        String name=nameField.getValue().trim(),prefix=prefixField.getValue();
        if(!validName(name)||prefix.isBlank()){status="Вкажи назву групи та префікс.";return;}
        sendCommand("groupcreate "+name+" "+prefix);
    }
    private void saveGroup() {
        String name=nameField.getValue().trim(),prefix=prefixField.getValue();
        if(!validName(name)){status="Назва групи має бути одним словом.";return;}
        sendCommand("grouprename "+editingOldName+" "+name+" "+prefix);
        selectedGroup=name; editingOldName=name; selectedPrefix=prefix;
    }
    private void deleteGroup() {
        sendCommand("groupdelete "+selectedGroup); selectedGroup=null; members.clear(); requestGroups(); rebuild();
    }
    private void addPlayer() {
        String player=playerField.getValue().trim();
        if(player.isBlank()||player.contains(" ")){status="Введи нік гравця.";return;}
        sendCommand("groupadd "+player+" "+selectedGroup); playerField.setValue("");
    }
    private void removePlayer(String player) { sendCommand("groupremove "+player); }
    private boolean validName(String name) { return !name.isBlank()&&!name.contains(" "); }
    private void requestGroups() { sendCommand("groups"); }
    private void sendCommand(String command) {
        Minecraft client=Minecraft.getInstance();
        if(client.player==null||client.getConnection()==null){status="Немає підключення до сервера.";return;}
        client.getConnection().sendCommand("easyprefix "+command); status="Команду надіслано...";
    }
    private void rebuild() { clearWidgets(); init(); }
    @Override public void extractRenderState(GuiGraphicsExtractor graphics,int mouseX,int mouseY,float partialTick) {
        super.extractRenderState(graphics,mouseX,mouseY,partialTick);
        int center=width/2,top=Math.max(12,height/2-145);
        graphics.centeredText(font,Component.literal(selectedGroup==null?"Групи":"Група: "+selectedGroup),center,top+5,0xFFFFFFFF);
        graphics.centeredText(font,Component.literal(status),center,Math.min(height-42,top+22),0xFFE0E0E0);
    }
    @Override public void onClose() { active=null; Minecraft.getInstance().gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
