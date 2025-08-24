package emirslav.zonehud;

import emirslav.zonehud.net.ZoneHudBridge;
import emirslav.zonehud.state.ClientSyncData;
import net.minecraftforge.fml.common.Mod;

// если у тебя есть ZoneCore с ClientHooks — подключай, иначе try/catch просто проглотит
import emirslav.zonecore.net.ClientHooks;

@Mod(ZoneHudMod.MODID)
public class ZoneHudMod {
    public static final String MODID = "zonehud";

    public ZoneHudMod() {
        ClientSyncData.init();
        try {
            ClientHooks.onSyncSnapshot = ZoneHudBridge::onSyncZoneData;
            ClientHooks.onSyncDelta    = ZoneHudBridge::onZoneDelta;
            System.out.println("[zonehud] ClientHooks wired.");
        } catch (Throwable t) {
            System.out.println("[zonehud] ZoneCore ClientHooks not present; HUD will use local state only.");
        }
    }
}
