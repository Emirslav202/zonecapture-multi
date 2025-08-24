package emirslav.zonecore.net.msg;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;

/**
 * Сообщение, которое клиент отправляет серверу при выборе команды (BLUE/RED).
 * Значения: 0 — BLUE, 1 — RED; отрицательное значение — выход из команды.
 */
public class SelectTeamMessage {
    public byte team;

    public SelectTeamMessage() {}
    public SelectTeamMessage(byte team) { this.team = team; }

    /** Запись пакета в буфер. */
    public static void encode(SelectTeamMessage msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.team);
    }

    /** Чтение пакета из буфера. */
    public static SelectTeamMessage decode(FriendlyByteBuf buf) {
        SelectTeamMessage m = new SelectTeamMessage();
        m.team = buf.readByte();
        return m;
    }

    /** Обработка на сервере: обновляем таблицу команд в ZoneManager. */
    public static void handle(SelectTeamMessage msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;
            // В 1.20.1 у ServerPlayer нет getLevel(), используем serverLevel()
            var lvl = sp.serverLevel();
            var mgr = emirslav.zonecore.manager.ZoneManager.get(lvl);
            var uuid = sp.getUUID();
            if (msg.team < 0) {
                // убрать игрока из команды
                mgr.teams.byPlayer.remove(uuid);
            } else {
                // принимать только 0 (BLUE) и 1 (RED)
                if (msg.team == 0 || msg.team == 1) {
                    mgr.teams.byPlayer.put(uuid, msg.team);
                }
            }
            mgr.setDirty();
            // при необходимости можно разослать обновление клиентам
        });
        ctx.get().setPacketHandled(true);
    }
}
