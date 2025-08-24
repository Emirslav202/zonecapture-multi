package emirslav.zonehud.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class HelpScreen extends Screen {
    public HelpScreen() { super(Component.literal("Zone HUD — Help")); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        int x = 20, y = 20;
        g.drawString(this.font, "HUD modes: STANDARD, KOTH, TUG, CONQUEST, RESOURCE, INFECTED", x, y, 0xFFFFFF);
        g.drawString(this.font, "This HUD reads snapshots/deltas from Core via ZoneHudBridge.", x, y+12, 0xAAAAAA);
    }
}
