package emirslav.zonecore.common.model;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

public class CaptureZone {
    public int id;
    public Component name = Component.literal("Zone");
    public CaptureMode mode = CaptureMode.POINTS;
    public ZoneShape shape = ZoneShape.CUBOID;
    // Geometry (for MVP, use cuboid only)
    public BlockPos min = BlockPos.ZERO;
    public BlockPos max = BlockPos.ZERO;

    public float progress = 0f; // -1..+1
    public byte owner = -1;     // -1 none / 0 blue / 1 red
    public boolean contested = false;
    public byte flags = 0;

    public CompoundTag params = new CompoundTag(); // mode-specific

    public boolean contains(BlockPos p) {
        return p.getX() >= min.getX() && p.getX() <= max.getX()
            && p.getY() >= min.getY() && p.getY() <= max.getY()
            && p.getZ() >= min.getZ() && p.getZ() <= max.getZ();
    }

    public CompoundTag saveNbt() {
        CompoundTag t = new CompoundTag();
        t.putInt("id", id);
        t.putString("name", Component.Serializer.toJson(name));
        t.putString("mode", mode.name());
        t.putString("shape", shape.name());
        CompoundTag g = new CompoundTag();
        g.putInt("minX", min.getX()); g.putInt("minY", min.getY()); g.putInt("minZ", min.getZ());
        g.putInt("maxX", max.getX()); g.putInt("maxY", max.getY()); g.putInt("maxZ", max.getZ());
        t.put("geom", g);
        t.putFloat("progress", progress);
        t.putByte("owner", owner);
        t.putBoolean("contested", contested);
        t.putByte("flags", flags);
        t.put("params", params.copy());
        return t;
    }

    public static CaptureZone loadNbt(CompoundTag t) {
        CaptureZone z = new CaptureZone();
        z.id = t.getInt("id");
        z.name = Component.Serializer.fromJson(t.getString("name"));
        try { z.mode = CaptureMode.valueOf(t.getString("mode")); } catch (Exception e){ z.mode = CaptureMode.POINTS; }
        try { z.shape = ZoneShape.valueOf(t.getString("shape")); } catch (Exception e){ z.shape = ZoneShape.CUBOID; }
        CompoundTag g = t.getCompound("geom");
        z.min = new net.minecraft.core.BlockPos(g.getInt("minX"), g.getInt("minY"), g.getInt("minZ"));
        z.max = new net.minecraft.core.BlockPos(g.getInt("maxX"), g.getInt("maxY"), g.getInt("maxZ"));
        z.progress = t.getFloat("progress");
        z.owner = t.getByte("owner");
        z.contested = t.getBoolean("contested");
        z.flags = t.getByte("flags");
        z.params = t.getCompound("params").copy();
        return z;
    }
}
