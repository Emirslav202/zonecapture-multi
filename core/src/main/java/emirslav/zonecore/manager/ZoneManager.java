package emirslav.zonecore.manager;

import emirslav.zonecore.common.model.CaptureZone;
import emirslav.zonecore.common.model.CaptureMode;
import emirslav.zonecore.common.model.ZoneShape;
import emirslav.zonecore.common.model.Teams;
import emirslav.zonecore.logic.CaptureCalculator;
import emirslav.zonecore.logic.PresenceIndex;
import emirslav.zonecore.net.CoreNet;
import emirslav.zonecore.net.msg.SyncZoneDataMessage;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

public class ZoneManager extends SavedData {
    /**
     * All registered capture zones indexed by their identifier.
     */
    final Map<Integer, CaptureZone> zones = new LinkedHashMap<>();
    public final Teams teams = new Teams();
    private int idCounter = 1;

    // selection positions for players (used by pos1/pos2)
    private final Map<UUID, BlockPos> selPos1 = new HashMap<>();
    private final Map<UUID, BlockPos> selPos2 = new HashMap<>();

    /**
     * Previous state cache for delta computation.
     */
    final Map<Integer, Short> prevProgress = new HashMap<>();
    final Map<Integer, Byte> prevOwner = new HashMap<>();
    final Map<Integer, Boolean> prevContested = new HashMap<>();
    final Map<Integer, Byte> prevFlags = new HashMap<>();

    /**
     * Delta/snapshot cooldowns and constants
     */
    private static final int DELTA_PERIOD_TICKS = 5;
    private int deltaCooldown = DELTA_PERIOD_TICKS;

    private static final int SNAPSHOT_PERIOD_TICKS = 40; // 2 seconds @20tps
    private int snapshotCooldown = SNAPSHOT_PERIOD_TICKS;

    public static ZoneManager get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(ZoneManager::load, ZoneManager::new, "zonecore_manager");
    }

    public static ZoneManager load(CompoundTag nbt) {
        ZoneManager m = new ZoneManager();
        m.idCounter = nbt.getInt("idCounter");
        if (nbt.contains("teams")) {
            m.teams.displayName.clear();
            Teams loaded = Teams.loadNbt(nbt.getCompound("teams"));
            m.teams.displayName.putAll(loaded.displayName);
            m.teams.byPlayer.putAll(loaded.byPlayer);
        }
        ListTag list = nbt.getList("zones", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CaptureZone z = CaptureZone.loadNbt(list.getCompound(i));
            m.zones.put(z.id, z);
        }
        return m;
    }

    @Override
    public CompoundTag save(CompoundTag nbt) {
        nbt.putInt("idCounter", idCounter);
        nbt.put("teams", teams.saveNbt());
        ListTag list = new ListTag();
        for (CaptureZone z : zones.values()) list.add(z.saveNbt());
        nbt.put("zones", list);
        return nbt;
    }

    public List<CaptureZone> getAll() {
        return new ArrayList<>(zones.values());
    }

    public CaptureZone getZone(int id) {
        return zones.get(id);
    }

    public CaptureZone createCuboidZone(String name, BlockPos center) {
        CaptureZone z = new CaptureZone();
        z.id = idCounter++;
        z.name = net.minecraft.network.chat.Component.literal(name);
        z.mode = CaptureMode.POINTS;
        z.shape = ZoneShape.CUBOID;
        BlockPos min = center.offset(-2, -1, -2);
        BlockPos max = center.offset(2, 2, 2);
        // normalize
        z.min = new BlockPos(Math.min(min.getX(), max.getX()), Math.min(min.getY(), max.getY()), Math.min(min.getZ(), max.getZ()));
        z.max = new BlockPos(Math.max(min.getX(), max.getX()), Math.max(min.getY(), max.getY()), Math.max(min.getZ(), max.getZ()));
        z.progress = 0f;
        z.owner = -1;
        z.flags = 0;
        z.contested = false;
        z.params = new CompoundTag();
        zones.put(z.id, z);
        // initialise previous state so the first delta will include this zone
        short p16 = 0;
        prevProgress.put(z.id, p16);
        prevOwner.put(z.id, z.owner);
        prevContested.put(z.id, z.contested);
        prevFlags.put(z.id, z.flags);
        setDirty();
        return z;
    }

    /**
     * Remove a zone by id and clean up associated cached state.
     * Returns the removed zone or {@code null} if no zone with the given id existed.
     */
    public CaptureZone removeZone(int id) {
        CaptureZone removed = zones.remove(id);
        if (removed != null) {
            prevProgress.remove(id);
            prevOwner.remove(id);
            prevContested.remove(id);
            prevFlags.remove(id);
            setDirty();
        }
        return removed;
    }

    public void tick(ServerLevel level, float dtSec) {
        // Update simulation for each zone
        for (CaptureZone z : zones.values()) {
            PresenceIndex.Presence pres = PresenceIndex.countPlayersByTeam(z, level);
            CaptureCalculator.tickZone(z, pres, dtSec);
        }

        // Build incremental change list
        deltaCooldown--;
        java.util.List<CompoundTag> changeList = new java.util.ArrayList<>();
        for (CaptureZone z : zones.values()) {
            int p16 = Math.round(z.progress * 1000f);
            if (p16 < -1000) p16 = -1000;
            if (p16 > 1000) p16 = 1000;
            short sp = (short) p16;
            short lastP = prevProgress.getOrDefault(z.id, sp);
            byte lastOwner = prevOwner.getOrDefault(z.id, z.owner);
            boolean lastCont = prevContested.getOrDefault(z.id, z.contested);
            byte lastFlags = prevFlags.getOrDefault(z.id, z.flags);
            byte flags = 0;
            if (sp != lastP) flags |= 1;
            if (z.owner != lastOwner) flags |= 2;
            if (z.contested != lastCont) flags |= 4;
            if (z.flags != lastFlags) flags |= 8;
            if (flags != 0) {
                CompoundTag entry = new CompoundTag();
                entry.putInt("id", z.id);
                entry.putByte("flags", flags);
                if ((flags & 1) != 0) entry.putShort("progress", sp);
                if ((flags & 2) != 0) entry.putByte("owner", z.owner);
                if ((flags & 4) != 0) entry.putBoolean("contested", z.contested);
                if ((flags & 8) != 0) entry.putByte("zoneFlags", z.flags);
                changeList.add(entry);
                if ((flags & 1) != 0) prevProgress.put(z.id, sp);
                if ((flags & 2) != 0) prevOwner.put(z.id, z.owner);
                if ((flags & 4) != 0) prevContested.put(z.id, z.contested);
                if ((flags & 8) != 0) prevFlags.put(z.id, z.flags);
            }
        }

        if (deltaCooldown <= 0 && !changeList.isEmpty()) {
            deltaCooldown = DELTA_PERIOD_TICKS;
            CompoundTag root = new CompoundTag();
            root.putInt("schemaVersion", 1);
            root.putInt("tick", (int) level.getServer().getTickCount());
            net.minecraft.nbt.ListTag changesTag = new net.minecraft.nbt.ListTag();
            for (CompoundTag e : changeList) changesTag.add(e);
            root.put("changes", changesTag);
            root.putBoolean("fullSnapshot", false);
            for (Player p : level.players()) {
                CoreNet.sendToPlayer((net.minecraft.server.level.ServerPlayer) p, new emirslav.zonecore.net.msg.ZoneDeltaMessage(root));
            }
        }

        snapshotCooldown--;
        if (snapshotCooldown <= 0) {
            snapshotCooldown = SNAPSHOT_PERIOD_TICKS;
            for (Player p : level.players()) {
                CoreNet.sendToPlayer((net.minecraft.server.level.ServerPlayer) p, new SyncZoneDataMessage(collectSnapshot()));
            }
        }
    }

    public CompoundTag collectSnapshot() {
        CompoundTag root = new CompoundTag();
        root.putInt("schemaVersion", 1);
        CompoundTag teamsTag = new CompoundTag();
        for (Map.Entry<Byte, net.minecraft.network.chat.Component> e : teams.displayName.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putString("name", net.minecraft.network.chat.Component.Serializer.toJson(e.getValue()));
            teamsTag.put(Integer.toString(e.getKey()), t);
        }
        root.put("teams", teamsTag);
        ListTag arr = new ListTag();
        for (CaptureZone z : zones.values()) {
            CompoundTag it = new CompoundTag();
            it.putInt("id", z.id);
            it.putString("name", net.minecraft.network.chat.Component.Serializer.toJson(z.name));
            it.putByte("mode", (byte) z.mode.ordinal());
            it.putByte("shape", (byte) z.shape.ordinal());
            CompoundTag g = new CompoundTag();
            g.putInt("minX", z.min.getX());
            g.putInt("minY", z.min.getY());
            g.putInt("minZ", z.min.getZ());
            g.putInt("maxX", z.max.getX());
            g.putInt("maxY", z.max.getY());
            g.putInt("maxZ", z.max.getZ());
            it.put("geom", g);
            int p16 = Math.round(z.progress * 1000f);
            if (p16 < -1000) p16 = -1000;
            if (p16 > 1000) p16 = 1000;
            it.putShort("progress", (short) p16);
            it.putByte("owner", z.owner);
            byte f = z.flags;
            if (z.contested) f = (byte) (f | 1);
            else f = (byte) (f & ~1);
            it.putByte("flags", f);
            arr.add(it);
        }
        root.put("zones", arr);
        root.putBoolean("fullSnapshot", true);
        return root;
    }

    // ------------------------------
    // Methods that previously caused compile errors - fixed
    // ------------------------------

    /**
     * Find existing zone by name (case-insensitive) or create a new one.
     * New zone uses next idCounter, default POINTS mode and empty geometry (caller should set bounds).
     */
    public CaptureZone getOrCreateZone(String name) {
        if (name == null) return null;
        // try find by name (case-insensitive)
        for (CaptureZone z : zones.values()) {
            if (z != null && z.name != null && name.equalsIgnoreCase(z.name.getString())) return z;
        }
        // not found -> create minimal zone
        CaptureZone z = new CaptureZone();
        z.id = idCounter++;
        z.name = net.minecraft.network.chat.Component.literal(name);
        z.mode = CaptureMode.POINTS;
        z.shape = ZoneShape.CUBOID;
        // default tiny box at origin; admins should set proper bounds
        z.min = new BlockPos(0, 0, 0);
        z.max = new BlockPos(0, 0, 0);
        z.progress = 0f;
        z.owner = -1;
        z.flags = 0;
        z.contested = false;
        z.params = new CompoundTag();
        zones.put(z.id, z);
        // ensure caches contain initial values
        prevProgress.put(z.id, (short) 0);
        prevOwner.put(z.id, z.owner);
        prevContested.put(z.id, z.contested);
        prevFlags.put(z.id, z.flags);
        setDirty();
        return z;
    }

    /**
     * Lookup zone by name (case-insensitive). Overload of getZone.
     */
    public CaptureZone getZone(String name) {
        if (name == null) return null;
        for (CaptureZone z : zones.values()) {
            if (z != null && z.name != null && name.equalsIgnoreCase(z.name.getString())) return z;
        }
        return null;
    }

    /**
     * Store player's selection pos1/pos2
     */
    public void setPos1(UUID player, BlockPos pos) {
        if (player == null || pos == null) return;
        selPos1.put(player, pos);
    }

    public void setPos2(UUID player, BlockPos pos) {
        if (player == null || pos == null) return;
        selPos2.put(player, pos);
    }

    /**
     * Return the first active TUG zone (one with timerRunning=true).
     */
    public CaptureZone getActiveTugZone() {
        for (CaptureZone z : zones.values()) {
            if (z == null) continue;
            if (z.mode == null) continue;
            if ((z.mode == CaptureMode.TUG_TRANSFER || z.mode == CaptureMode.TUG_DRAIN)
                    && z.params != null && z.params.contains("timerRunning") && z.params.getBoolean("timerRunning")) {
                return z;
            }
        }
        return null;
    }
}
