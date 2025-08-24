package emirslav.zonecore.common.model;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Teams {
    public Map<Byte, Component> displayName = new HashMap<>();
    public Map<UUID, Byte> byPlayer = new HashMap<>();

    public Teams() {
        displayName.put((byte)0, Component.literal("Blue"));
        displayName.put((byte)1, Component.literal("Red"));
    }

    public CompoundTag saveNbt() {
        CompoundTag t = new CompoundTag();
        CompoundTag names = new CompoundTag();
        for (var e : displayName.entrySet()) {
            names.putString(Byte.toString(e.getKey()), Component.Serializer.toJson(e.getValue()));
        }
        t.put("names", names);
        // players mapping
        ListTag players = new ListTag();
        for (var e : byPlayer.entrySet()) {
            CompoundTag p = new CompoundTag();
            p.putUUID("uuid", e.getKey());
            p.putByte("team", e.getValue());
            players.add(p);
        }
        t.put("players", players);
        return t;
    }

    public static Teams loadNbt(CompoundTag t) {
        Teams tm = new Teams();
        tm.displayName.clear();
        CompoundTag names = t.getCompound("names");
        for (String k : names.getAllKeys()) {
            byte key = Byte.parseByte(k);
            tm.displayName.put(key, Component.Serializer.fromJson(names.getString(k)));
        }
        ListTag players = t.getList("players", Tag.TAG_COMPOUND);
        for (int i=0;i<players.size();i++) {
            CompoundTag p = players.getCompound(i);
            tm.byPlayer.put(p.getUUID("uuid"), p.getByte("team"));
        }
        return tm;
    }
}
