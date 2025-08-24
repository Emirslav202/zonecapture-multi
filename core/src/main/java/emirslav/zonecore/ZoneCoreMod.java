package emirslav.zonecore;

import emirslav.zonecore.net.CoreNet;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;

@Mod(ZoneCoreMod.MODID)
public class ZoneCoreMod {
    public static final String MODID = "zonecore";

    public ZoneCoreMod() {
        // Register networking & global events
        CoreNet.init();
        MinecraftForge.EVENT_BUS.register(new emirslav.zonecore.events.ServerEvents());
    }
}
