package emirslav.zonehud.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

public class GuiHudConfig {
    public static ForgeConfigSpec.BooleanValue SHOW_WORLD_OUTLINES;
    public static ForgeConfigSpec.DoubleValue HUD_SCALE;
    public static ForgeConfigSpec.DoubleValue HUD_OPACITY;

    public static void register() {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("hud");
        HUD_SCALE = b.comment("HUD scale").defineInRange("scale", 1.0, 0.5, 2.0);
        HUD_OPACITY = b.comment("HUD opacity").defineInRange("opacity", 0.90, 0.2, 1.0);
        SHOW_WORLD_OUTLINES = b.comment("Show world overlays if provided by Core").define("showWorldOutlines", true);
        b.pop();
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, b.build());
    }
}
