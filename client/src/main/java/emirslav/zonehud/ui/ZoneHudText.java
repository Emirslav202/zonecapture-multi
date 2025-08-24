package emirslav.zonehud.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class ZoneHudText {
    private ZoneHudText() {}

    public static void draw(GuiGraphics g, String text, int x, int y, int color) {
        Font font = Minecraft.getInstance().font;
        g.drawString(font, text, x, y, color, false);
    }

    public static int measure(String text) {
        return Minecraft.getInstance().font.width(text);
    }

    public static int lineHeight() {
        return Minecraft.getInstance().font.lineHeight;
    }
}
