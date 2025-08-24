package emirslav.zonecore.net;

import emirslav.zonecore.ZoneCoreMod;
import emirslav.zonecore.net.msg.SyncZoneDataMessage;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class CoreNet {
    public static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ZoneCoreMod.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );

    public static void init() {
        int id = 0;
        CHANNEL.registerMessage(id++, SyncZoneDataMessage.class, SyncZoneDataMessage::encode, SyncZoneDataMessage::decode, SyncZoneDataMessage::handle);
        CHANNEL.registerMessage(id++, emirslav.zonecore.net.msg.ZoneDeltaMessage.class,
                emirslav.zonecore.net.msg.ZoneDeltaMessage::encode,
                emirslav.zonecore.net.msg.ZoneDeltaMessage::decode,
                emirslav.zonecore.net.msg.ZoneDeltaMessage::handle);

        // Register OpenScreenMessage: allows the server to instruct the client HUD to open a specific GUI.
        CHANNEL.registerMessage(id++, emirslav.zonecore.net.msg.OpenScreenMessage.class,
                emirslav.zonecore.net.msg.OpenScreenMessage::encode,
                emirslav.zonecore.net.msg.OpenScreenMessage::decode,
                emirslav.zonecore.net.msg.OpenScreenMessage::handle);
    }

    public static void sendToPlayer(net.minecraft.server.level.ServerPlayer sp, Object msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), msg);
    }
}
