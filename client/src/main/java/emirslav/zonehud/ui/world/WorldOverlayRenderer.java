package emirslav.zonehud.ui.world;

import net.minecraft.world.phys.AABB;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.LevelRenderer;

public class WorldOverlayRenderer {

    @SubscribeEvent
    public void onRenderWorld(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;

        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        var pose = e.getPoseStack();

        Vec3 p = mc.player.position();
        AABB box = new AABB(p.x - 0.2, p.y, p.z - 0.2, p.x + 0.2, p.y + 0.4, p.z + 0.2);

        MultiBufferSource.BufferSource buffer = Minecraft.getInstance().renderBuffers().bufferSource();
        pose.pushPose();
        LevelRenderer.renderLineBox(pose, buffer.getBuffer(RenderType.lines()), box, 0.1f, 0.6f, 1.0f, 0.8f);
        pose.popPose();
    }
}
