package emirslav.zonehud.net;

import emirslav.zonehud.state.ClientSyncData;
import net.minecraft.nbt.CompoundTag;

public final class ZoneHudBridge {
    private ZoneHudBridge() {}

    public static void onSyncZoneData(CompoundTag snapshotRoot) {
        ClientSyncData.INSTANCE.resetFromSnapshot(snapshotRoot);
    }

    public static void onZoneDelta(CompoundTag delta) {
        ClientSyncData.INSTANCE.applyDelta(delta);
    }
}
