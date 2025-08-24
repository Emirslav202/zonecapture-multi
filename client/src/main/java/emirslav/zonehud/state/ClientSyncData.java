package emirslav.zonehud.state;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ClientSyncData {

    public static final ClientSyncData INSTANCE = new ClientSyncData();
    public static void init() { /* reserved */ }

    public static class TeamInfo {
        public byte key;
        public String name;
        public Integer argb; // nullable
    }

    public static class ClientZone {
        public int id;
        public String name;     // уже человеческая строка (из Component)
        public byte mode;       // u8
        public byte shape;      // u8
        public short progressI16; // [-1000..1000]
        public float progress;    // [-1..1]
        public byte owner;        // -1/0/1 (в байте)
        public boolean contested; // флаг
        public boolean active;    // НОВОЕ: активна ли зона
        public byte flags;
        public CompoundTag params; // mode-specific params

        // интерполяция
        public float interpFrom, interpTo;
        public long  interpStartMs;
        public long  interpDurMs = 300;

        public void retargetProgress(short newI16) {
            this.progressI16 = newI16;
            float target = newI16 / 1000f;
            this.interpFrom = this.progress;
            this.interpTo   = target;
            this.interpStartMs = System.currentTimeMillis();
        }

        public void tickInterpolation() {
            long t = System.currentTimeMillis() - interpStartMs;
            if (t <= 0) return;
            float x = Math.min(1f, t / (float)Math.max(1L, interpDurMs));
            float u = 1f - (float)Math.pow(1f - x, 3);
            this.progress = interpFrom + (interpTo - interpFrom) * u;
        }
    }

    // принятые биты (если Core шлёт по-другому — легко поменять здесь)
    private static final int FLAG_CONTESTED = 0x01;
    private static final int FLAG_ACTIVE    = 0x02;

    private final Map<Integer, ClientZone> zones = new ConcurrentHashMap<>();
    private final Map<Byte, TeamInfo> teams = new ConcurrentHashMap<>();
    private volatile int snapshotSchema = 1;

    public Collection<ClientZone> getZones() { return zones.values(); }
    public Map<Byte, TeamInfo> getTeams() { return teams; }

    public void resetFromSnapshot(CompoundTag root) {
        zones.clear();
        teams.clear();
        if (root == null) return;

        this.snapshotSchema = root.getInt("schemaVersion");

        // teams
        CompoundTag teamsTag = root.getCompound("teams");
        for (String keyStr : teamsTag.getAllKeys()) {
            CompoundTag ent = teamsTag.getCompound(keyStr);
            TeamInfo t = new TeamInfo();
            t.key = (byte) Integer.parseInt(keyStr);
            t.name = ent.getString("name");
            if (ent.contains("color")) t.argb = ent.getInt("color");
            teams.put(t.key, t);
        }

        // zones
        ListTag zonesList = root.getList("zones", Tag.TAG_COMPOUND);
        for (int i = 0; i < zonesList.size(); i++) {
            CompoundTag zt = zonesList.getCompound(i);
            ClientZone z = new ClientZone();
            z.id    = zt.getInt("id");
            z.name  = readNiceName(zt); // <-- нормализуем имя
            z.mode  = (byte) zt.getInt("mode");
            z.shape = (byte) zt.getInt("shape");

            z.progressI16 = (short) zt.getInt("progress");
            z.progress    = z.progressI16 / 1000f;

            z.owner = (byte) zt.getInt("owner");
            z.flags = (byte) zt.getInt("flags");
            z.contested = (z.flags & FLAG_CONTESTED) != 0;
            z.active    = (z.flags & FLAG_ACTIVE)    != 0;

            if (zt.contains("params")) z.params = zt.getCompound("params");

            z.interpFrom = z.progress;
            z.interpTo   = z.progress;
            z.interpStartMs = System.currentTimeMillis();

            zones.put(z.id, z);
        }
        System.out.println("[zonehud] snapshot applied: zones=" + zones.size() + ", teams=" + teams.size());
    }

    public void applyDelta(CompoundTag delta) {
        if (delta == null) return;
        ListTag changes = delta.getList("changes", Tag.TAG_COMPOUND);
        for (int i = 0; i < changes.size(); i++) {
            CompoundTag ct = changes.getCompound(i);
            int id = ct.getInt("id");
            ClientZone z = zones.get(id);
            if (z == null) continue;

            if (ct.contains("flags")) {
                int f = ct.getInt("flags");
                z.flags     = (byte) f;
                z.contested = (f & FLAG_CONTESTED) != 0;
                z.active    = (f & FLAG_ACTIVE)    != 0;
            }
            if (ct.contains("progress")) {
                short p = (short) ct.getInt("progress");
                z.retargetProgress(p);
            }
            if (ct.contains("owner"))     z.owner     = (byte) ct.getInt("owner");
            if (ct.contains("contested")) z.contested = ct.getBoolean("contested"); // на случай, если Core шлёт отдельным полем
            if (ct.contains("active"))    z.active    = ct.getBoolean("active");
        }
    }

    public void clientTick() {
        for (ClientZone z : zones.values()) z.tickInterpolation();
    }

    /** имя может приходить как JSON-компонент; конвертируем в обычную строку */
    private static String readNiceName(CompoundTag zt) {
        if (zt.contains("nameJson")) {
            try {
                Component c = Component.Serializer.fromJson(zt.getString("nameJson"));
                return c == null ? "" : c.getString();
            } catch (Exception ignored) {}
        }
        String raw = zt.getString("name");
        if (raw != null && !raw.isEmpty() && raw.charAt(0) == '{') {
            try {
                Component c = Component.Serializer.fromJson(raw);
                if (c != null) return c.getString();
            } catch (Exception ignored) {}
        }
        return raw;
    }
}
