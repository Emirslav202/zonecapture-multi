package emirslav.zonehud.net;

import emirslav.zonehud.ClientHooks;
import emirslav.zonehud.screens.AdminZoneConfigScreen;
import emirslav.zonehud.screens.HelpScreen;
import emirslav.zonehud.screens.RenameTeamsScreen;
import emirslav.zonehud.screens.TeamSelectionScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

/**
 * Utility for opening HUD/GUI screens on the client based on a simple
 * numeric identifier. The core mod sends an {@link emirslav.zonecore.net.msg.OpenScreenMessage}
 * with a screen ID, which is forwarded to this opener via
 * {@link ClientHooks#deliverOpenScreen}. Each id
 * corresponds to one of the screens defined in zonehud.
 */
public final class ClientScreenOpener {
    private ClientScreenOpener() {}

    // Screen identifiers. Keep these in sync with the server-side commands.
    public static final int HELP = 1;
    public static final int TEAM_SELECTION = 2;
    public static final int RENAME_TEAMS = 3;
    public static final int ADMIN_ZONE_CONFIG = 4;

    /**
     * Open the appropriate GUI for the given id. Arguments are currently
     * unused but allow future extensions.
     *
     * @param id   identifier for the screen
     * @param args optional argument tag (may be null)
     */
    public static void open(int id, CompoundTag args) {
        Minecraft mc = Minecraft.getInstance();
        switch (id) {
            case HELP -> mc.setScreen(new HelpScreen());
            case TEAM_SELECTION -> mc.setScreen(new TeamSelectionScreen());
            case RENAME_TEAMS -> mc.setScreen(new RenameTeamsScreen());
            case ADMIN_ZONE_CONFIG -> mc.setScreen(new AdminZoneConfigScreen());
            default -> {
                // unknown id, ignore
            }
        }
    }
}