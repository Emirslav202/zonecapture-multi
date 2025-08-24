package emirslav.zonecore.net.msg;

import emirslav.zonecore.net.ClientHooks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncZoneDataMessage {
    public final CompoundTag root;

    public SyncZoneDataMessage(CompoundTag root) {
        this.root = root;
    }

    public static void encode(SyncZoneDataMessage m, FriendlyByteBuf buf) {
        buf.writeNbt(m.root);
    }

    public static SyncZoneDataMessage decode(FriendlyByteBuf buf) {
        return new SyncZoneDataMessage(buf.readNbt());
    }

    public static void handle(SyncZoneDataMessage m, Supplier<NetworkEvent.Context> ctx) {
        var c = ctx.get();
        c.enqueueWork(() -> {
            if (c.getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
                ClientHooks.deliverSnapshot(m.root);
            }
        });
        c.setPacketHandled(true);
    }
}
