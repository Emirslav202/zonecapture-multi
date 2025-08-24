package emirslav.zonecore.net;

import net.minecraft.nbt.CompoundTag;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.UUID;

/**
 * Client-side hooks and simple HUD timer utilities.
 *
 * ZoneHudMod ожидает, что сюда можно будет присвоить ссылки на методы:
 *   ClientHooks.onSyncSnapshot = ZoneHudBridge::onSyncZoneData;
 *   ClientHooks.onSyncDelta    = ZoneHudBridge::onZoneDelta;
 *   ClientHooks.onOpenScreen   = emirslav.zonehud.net.ClientScreenOpener::open;
 *
 * Используй handleSyncSnapshot / handleSyncDelta / handleOpenScreen чтобы
 * безопасно вызывать зарегистрированные обработчики (проверяет null).
 */
public final class ClientHooks {
    // ---- HUD timer state (простая, потокобезопасная реализация) ----
    private static volatile long hudTimerLeftMs = 0L;
    private static volatile boolean hudTimerRunning = false;

    private ClientHooks() { /* no instantiation */ }

    // getters used by HudOverlay
    public static long getHudTimerLeftMs() {
        return hudTimerLeftMs;
    }

    public static boolean isHudTimerRunning() {
        return hudTimerRunning;
    }

    // control
    public static void startHudTimer(long ms) {
        if (ms < 0) ms = 0;
        hudTimerLeftMs = ms;
        hudTimerRunning = ms > 0;
    }

    public static void stopHudTimer() {
        hudTimerRunning = false;
        hudTimerLeftMs = 0L;
    }

    /**
     * Вызывается из client tick (или другого таймера) для обновления оставшегося времени.
     * @param dtMs миллисекунд, прошедших с предыдущего вызова
     */
    public static void tickHudTimer(long dtMs) {
        if (!hudTimerRunning) return;
        long left = hudTimerLeftMs - dtMs;
        if (left <= 0L) {
            hudTimerLeftMs = 0L;
            hudTimerRunning = false;
        } else {
            hudTimerLeftMs = left;
        }
    }

    // ---- Callback hooks (публичные статические поля) ----
    // ZoneHudMod ожидает возможность присвоить ссылку на статический метод:
    //   ClientHooks.onSyncSnapshot = ZoneHudBridge::onSyncZoneData;
    // Предполагаем, что синхронизационный пакет у вас представлен CompoundTag.
    public static volatile Consumer<CompoundTag> onSyncSnapshot = null;
    public static volatile Consumer<CompoundTag> onSyncDelta = null;

    /**
     * Открытие экрана — предполагается, что сервер посылает id экрана + CompoundTag с параметрами.
     * Соответствует ссылке типа: emirslav.zonehud.net.ClientScreenOpener::open
     */
    public static volatile BiConsumer<Integer, CompoundTag> onOpenScreen = null;

    // ---- Safe invokers (проверяют на null) ----
    public static void handleSyncSnapshot(CompoundTag tag) {
        Consumer<CompoundTag> c = onSyncSnapshot;
        if (c != null) {
            try { c.accept(tag); } catch (Throwable t) { t.printStackTrace(); }
        }
    }

    public static void handleSyncDelta(CompoundTag tag) {
        Consumer<CompoundTag> c = onSyncDelta;
        if (c != null) {
            try { c.accept(tag); } catch (Throwable t) { t.printStackTrace(); }
        }
    }

    public static void handleOpenScreen(int id, CompoundTag tag) {
        BiConsumer<Integer, CompoundTag> b = onOpenScreen;
        if (b != null) {
            try { b.accept(id, tag); } catch (Throwable t) { t.printStackTrace(); }
        }
    }

    // Дополнительные утилиты для работы с позициями (если понадобятся).
    // Эти методы не обязательны, но пригодны если в коде используются setPos1/setPos2
    // и ожидается глобальное хранилище в клиенте.
    private static final java.util.Map<UUID, net.minecraft.core.BlockPos> selPos1 = new java.util.HashMap<>();
    private static final java.util.Map<UUID, net.minecraft.core.BlockPos> selPos2 = new java.util.HashMap<>();

    public static void setClientPos1(UUID player, net.minecraft.core.BlockPos pos) {
        if (player == null || pos == null) return;
        selPos1.put(player, pos);
    }

    public static void setClientPos2(UUID player, net.minecraft.core.BlockPos pos) {
        if (player == null || pos == null) return;
        selPos2.put(player, pos);
    }

    public static net.minecraft.core.BlockPos getClientPos1(UUID player) { return selPos1.get(player); }
    public static net.minecraft.core.BlockPos getClientPos2(UUID player) { return selPos2.get(player); }
}
