package emirslav.zonehud.ui;

import emirslav.zonehud.state.ClientSyncData;
import emirslav.zonehud.state.ClientSyncData.ClientZone;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public final class ZoneHudDataSource {
    private ZoneHudDataSource() {}

    public static List<ClientZone> zonesTopN(int n) {
        try {
            var list = ClientSyncData.INSTANCE.getZones();
            if (list == null || list.isEmpty()) return Collections.emptyList();
            return list.stream()
                    .filter(z -> z != null)
                    .sorted(Comparator.comparingInt(z -> -Math.round(Math.abs(safeProgress(z)) * 1000)))
                    .limit(Math.max(1, n))
                    .collect(Collectors.toList());
        } catch (Throwable t) {
            return Collections.emptyList();
        }
    }

    public static long timerLeftMsSafe() {
        try {
            return emirslav.zonehud.ClientHooks.getHudTimerLeftMs();
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    public static boolean timerRunningSafe() {
        try {
            return emirslav.zonehud.ClientHooks.isHudTimerRunning();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static float safeProgress(ClientZone z) {
        if (z == null) return 0f;
        float p = z.progress;
        if (!Float.isFinite(p)) p = 0f;
        if (p < -1f) p = -1f; else if (p > 1f) p = 1f;
        return p;
    }

    public static String safeName(ClientZone z) {
        return (z == null || z.name == null || z.name.isBlank()) ? "<unnamed>" : z.name;
    }
}
