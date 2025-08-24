package emirslav.zonehud.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class TeamSelectionScreen extends Screen {
    public TeamSelectionScreen() { super(Component.literal("Choose Team")); }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;
        addRenderableWidget(Button.builder(Component.literal("Blue"), b -> {
            // Integration point: send C→S ChooseTeamMessage via Core
            this.onClose();
        }).pos(cx - 110, cy - 10).size(100, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Red"), b -> {
            // Integration point
            this.onClose();
        }).pos(cx + 10, cy - 10).size(100, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(this.font, "Select a team (Core handles the action)", this.width/2, this.height/2 - 40, 0xFFFFFF);
    }
}
