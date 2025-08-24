package emirslav.zonehud.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class RenameTeamsScreen extends Screen {
    private EditBox blue;
    private EditBox red;

    public RenameTeamsScreen() { super(Component.literal("Rename Teams")); }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;
        blue = new EditBox(this.font, cx - 120, cy - 40, 240, 20, Component.literal("Blue"));
        red  = new EditBox(this.font, cx - 120, cy - 10, 240, 20, Component.literal("Red"));
        addRenderableWidget(blue);
        addRenderableWidget(red);

        addRenderableWidget(Button.builder(Component.literal("Apply"), b -> {
            // Integration point: send C→S RenameTeamsMessage via Core
            this.onClose();
        }).pos(cx - 40, cy + 20).size(80, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(this.font, "Core validates and applies names", this.width/2, this.height/2 - 70, 0xFFFFFF);
    }
}
