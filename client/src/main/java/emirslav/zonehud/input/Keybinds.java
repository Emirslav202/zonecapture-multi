package emirslav.zonehud.input;

import emirslav.zonehud.screens.TeamSelectionScreen;
import emirslav.zonehud.state.ClientSyncData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

// Note: this class no longer registers itself on the MOD event bus. Key mappings are registered via ZoneHudMod, and tick handling is registered on the Forge event bus.
public class Keybinds {

    private static KeyMapping OPEN_COUNTRY;
    private static KeyMapping DEMO_DATA;

    public static void register() {
        // no-op: registration occurs via MOD bus listener
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent e) {
        OPEN_COUNTRY = new KeyMapping("key.zonehud.team_selection", GLFW.GLFW_KEY_M, "key.categories.misc");
        DEMO_DATA   = new KeyMapping("key.zonehud.load_demo", GLFW.GLFW_KEY_O, "key.categories.misc");
        e.register(OPEN_COUNTRY);
        e.register(DEMO_DATA);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        var mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.player == null) return;

        if (OPEN_COUNTRY != null && OPEN_COUNTRY.consumeClick()) {
            mc.setScreen(new TeamSelectionScreen());
        }
        if (DEMO_DATA != null && DEMO_DATA.consumeClick()) {
            // Inject tiny demo snapshot to see HUD instantly (no Core needed)
            net.minecraft.nbt.CompoundTag root = new net.minecraft.nbt.CompoundTag();
            root.putInt("schemaVersion", 1);
            net.minecraft.nbt.CompoundTag teams = new net.minecraft.nbt.CompoundTag();
            net.minecraft.nbt.CompoundTag blue = new net.minecraft.nbt.CompoundTag();
            blue.putString("name", "Blue");
            blue.putInt("color", 0xFF2EA0FF);
            teams.put("0", blue);
            net.minecraft.nbt.CompoundTag red = new net.minecraft.nbt.CompoundTag();
            red.putString("name", "Red");
            red.putInt("color", 0xFFFF5050);
            teams.put("1", red);
            root.put("teams", teams);
            net.minecraft.nbt.ListTag zones = new net.minecraft.nbt.ListTag();
            for (int i=0;i<3;i++) {
                net.minecraft.nbt.CompoundTag z = new net.minecraft.nbt.CompoundTag();
                z.putInt("id", i+1);
                z.putString("name", "Zone " + (i+1));
                z.putInt("mode", i);
                z.putInt("shape", 0);
                z.putInt("progress", (i-1)*300); // [-300,0,300]
                z.putInt("owner", i==0?0:(i==2?1:-1));
                z.putInt("flags", 0);
                zones.add(z);
            }
            root.put("zones", zones);
            emirslav.zonehud.net.ZoneHudBridge.onSyncZoneData(root);
        }
    }
}
