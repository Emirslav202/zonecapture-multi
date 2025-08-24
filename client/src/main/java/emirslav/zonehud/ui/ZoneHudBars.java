package emirslav.zonehud.ui;

import net.minecraft.client.gui.GuiGraphics;

public final class ZoneHudBars {
    private ZoneHudBars() {}

    public static void drawBidirectional(GuiGraphics g, int x, int y, int w, int h,
                                         float pMinus1to1, int colLeft, int colRight, int colBg) {
        g.fill(x, y, x + w, y + h, colBg);
        int mid = x + w / 2;
        int leftW  = (int)(w * 0.5f * Math.max(0f, -pMinus1to1));
        int rightW = (int)(w * 0.5f * Math.max(0f,  pMinus1to1));
        if (leftW  > 0) g.fill(mid - leftW,  y, mid,           y + h, colLeft);
        if (rightW > 0) g.fill(mid,         y, mid + rightW,  y + h, colRight);
        g.fill(mid - 1, y, mid + 1, y + h, 0xFF000000);
    }
}
