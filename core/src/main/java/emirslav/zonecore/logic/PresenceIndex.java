package emirslav.zonecore.logic;

import emirslav.zonecore.common.model.CaptureZone;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

public class PresenceIndex {
    public static class Presence { public int blue=0; public int red=0; }

    // MVP: placeholder (no team system yet); can be wired to Teams.byPlayer
    public static Presence countPlayersByTeam(CaptureZone z, ServerLevel level) {
        Presence p = new Presence();
        for (Player pl : level.players()) {
            if (z.contains(pl.blockPosition())) {
                // naive split by hash to make the bar move a bit when testing
                if ((pl.getUUID().getLeastSignificantBits() & 1L) == 0L) p.blue++;
                else p.red++;
            }
        }
        return p;
    }
}
