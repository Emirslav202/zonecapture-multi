package emirslav.zonehud.ui;

import emirslav.zonehud.state.ClientSyncData;
import emirslav.zonehud.state.ClientSyncData.ClientZone;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.Comparator;

public final class HudOverlay {
    private HudOverlay() {}

    public static final IGuiOverlay OVERLAY = (gui, g, pt, sw, sh) -> {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;

        ClientSyncData.INSTANCE.clientTick();

        ClientZone z = pickActiveZone();   // <— только активные
        if (z == null) return;

        int cardW = 240, cardH = 68;
        int x = (sw - cardW) / 2;
        int y = Math.max(8, sh - cardH - 52);

        // фон
        g.fill(x, y, x + cardW, y + cardH, 0xAA101010);
        g.fill(x, y, x + cardW, y + 2,    0x22FFFFFF);
        g.fill(x, y + cardH - 2, x + cardW, y + cardH, 0x22000000);

        // заголовок: имя зоны
        drawText(g, z.name == null ? "" : z.name, x + 8, y + 6, 0xFFFFFFFF);

        // прогресс-бар [-1..1]
        drawProgressBar(g, x + 12, y + 26, cardW - 24, 12, z.progress, 0xFF2EA0FF, 0xFFFF5050, 0x66000000);

        // подпись
        String tail = (z.contested ? "Contested • " : "") + ownerText(z.owner);
        drawText(g, tail, x + 8, y + 44, 0xFFBBBBBB);
    };

    private static ClientZone pickActiveZone() {
        return ClientSyncData.INSTANCE.getZones().stream()
                .filter(z -> z.active) // <<< ГЛАВНЫЙ ФИЛЬТР
                .sorted(Comparator.<ClientZone>comparingInt(z -> z.contested ? 0 : 1)
                        .thenComparingDouble(z -> -Math.abs(z.progress))
                        .thenComparingInt(z -> z.id))
                .findFirst()
                .orElse(null);
    }

    private static String ownerText(byte o) {
        return o == 0 ? "Blue" : (o == 1 ? "Red" : "Neutral");
    }

    public static void drawText(GuiGraphics g, String s, int x, int y, int color) {
        Font f = Minecraft.getInstance().font;
        g.drawString(f, s, x, y, color, false);
    }

    /** progress ∈ [-1..1]; leftColor = blue, rightColor = red */
    public static void drawProgressBar(GuiGraphics g, int x, int y, int w, int h, float p,
                                       int leftColor, int rightColor, int bg) {
        g.fill(x, y, x + w, y + h, bg);
        float t = (p + 1f) * 0.5f; // 0..1
        int mid = x + Math.round(w * t);
        if (mid > x)     g.fill(x, y, mid, y + h, leftColor);
        if (mid < x + w) g.fill(mid, y, x + w, y + h, rightColor);
        g.fill(x + w / 2, y, x + w / 2 + 1, y + h, 0x33FFFFFF);
    }
}
