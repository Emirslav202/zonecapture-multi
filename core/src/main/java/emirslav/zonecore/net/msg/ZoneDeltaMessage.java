package emirslav.zonecore.net.msg;

import emirslav.zonecore.net.ClientHooks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server→Client delta update for zones. This message carries only the
 * incremental changes since the last snapshot or delta. Each change
 * entry uses a bit‑field to denote which fields are present. The
 * payload itself is represented as a {@link CompoundTag} to keep the
 * message simple and allow future extension without breaking
 * compatibility. The schema roughly follows the plan specified in
 * Zone_Core_Client_Detailed_Plan.md.
 */
public class ZoneDeltaMessage {
    /**
     * Root tag containing schemaVersion, tick and a list of changes.
     */
    public final CompoundTag root;

    public ZoneDeltaMessage(CompoundTag root) {
        this.root = root;
    }

    /**
     * Serialise the NBT tag into the buffer. NBT already contains all
     * necessary type information so no extra encoding is required.
     */
    public static void encode(ZoneDeltaMessage m, FriendlyByteBuf buf) {
        buf.writeNbt(m.root);
    }

    /**
     * Decode the message from the buffer back into a CompoundTag.
     */
    public static ZoneDeltaMessage decode(FriendlyByteBuf buf) {
        return new ZoneDeltaMessage(buf.readNbt());
    }

    /**
     * Handle the message on the correct side. When received on the
     * client, forward it through the client hook so the client mod can
     * update its local cache (ClientSyncData). Nothing happens when
     * received on the server.
     */
    public static void handle(ZoneDeltaMessage m, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            if (c.getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
                // Delegate to the client‑side consumer if installed.
                ClientHooks.deliverDelta(m.root);
            }
        });
        c.setPacketHandled(true);
    }
}