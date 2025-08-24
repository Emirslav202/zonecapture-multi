package emirslav.zonecore.events;

import emirslav.zonecore.manager.ZoneManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ServerEvents {

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent e) {
        emirslav.zonecore.commands.ZoneCommands.register(e.getDispatcher());
    }

    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent e) {
        if (!(e.level instanceof ServerLevel level)) return;
        if (e.phase != TickEvent.Phase.END) return;
        ZoneManager.get(level).tick(level, 1.0f/20.0f);
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity().level() instanceof ServerLevel level)) return;
        var mgr = ZoneManager.get(level);
        // Send an initial snapshot immediately
        emirslav.zonecore.net.CoreNet.sendToPlayer((net.minecraft.server.level.ServerPlayer)e.getEntity(),
                new emirslav.zonecore.net.msg.SyncZoneDataMessage(mgr.collectSnapshot()));
    }
}
