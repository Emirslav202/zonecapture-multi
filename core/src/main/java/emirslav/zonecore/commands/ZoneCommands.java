package emirslav.zonecore.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import emirslav.zonecore.manager.ZoneManager;
import emirslav.zonecore.common.model.CaptureMode;
import emirslav.zonecore.common.model.CaptureZone;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;

/**
 * Clean, structured ZoneCommands. Subcommands built separately to avoid deep nesting
 * and mismatched parentheses/errors.
 */
public class ZoneCommands {

    private static final com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack> MODE_SUGGESTIONS = (ctx, builder) -> {
        for (emirslav.zonecore.common.model.CaptureMode v : emirslav.zonecore.common.model.CaptureMode.values()) {
            builder.suggest(v.name().toLowerCase());
        }
        return builder.buildFuture();
    };

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("zone")
                .requires(src -> src.hasPermission(2));

        root.then(buildList());
        root.then(buildCreate());
        root.then(buildRemove());
        root.then(buildSetMode());
        root.then(buildInfo());
        root.then(buildStart());
        root.then(buildStop());
        root.then(buildInterval());
        root.then(buildProgress());
        root.then(buildAutoRestart());
        root.then(buildPos1());
        root.then(buildPos2());
        root.then(buildRate());
        root.then(buildHelp());

        d.register(root);

        // country alias (non-op)
        d.register(Commands.literal("country")
                .requires(src -> src.getEntity() instanceof ServerPlayer)
                .executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    emirslav.zonecore.net.CoreNet.sendToPlayer(sp, new emirslav.zonecore.net.msg.OpenScreenMessage(1, new CompoundTag()));
                    ctx.getSource().sendSuccess(() -> Component.literal("Opening help screen"), false);
                    return 1;
                })
                .then(Commands.literal("rename").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    emirslav.zonecore.net.CoreNet.sendToPlayer(sp, new emirslav.zonecore.net.msg.OpenScreenMessage(3, new CompoundTag()));
                    ctx.getSource().sendSuccess(() -> Component.literal("Opening rename screen"), false);
                    return 1;
                }))
        );
    }

    // -------------------------
    // Subcommand builders
    // -------------------------

    private static LiteralArgumentBuilder<CommandSourceStack> buildList() {
        return Commands.literal("list").executes(ctx -> {
            CommandSourceStack src = ctx.getSource();
            var zones = ZoneManager.get(src.getLevel()).getAll();
            src.sendSuccess(() -> Component.literal("Zones: " + zones.size()), false);
            for (CaptureZone z : zones) {
                src.sendSuccess(() -> Component.literal("- #" + z.id + " " + (z.name == null ? "<unnamed>" : z.name.getString())), false);
            }
            return 1;
        });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildCreate() {
        RequiredArgumentBuilder<CommandSourceStack, String> nameArg = Commands.argument("name", StringArgumentType.string());
        nameArg.executes(ctx -> {
            CommandSourceStack src = ctx.getSource();
            if (!(src.getEntity() instanceof ServerPlayer sp)) {
                src.sendFailure(Component.literal("Player-only command"));
                return 0;
            }
            CaptureZone z = ZoneManager.get(sp.serverLevel())
                    .createCuboidZone(StringArgumentType.getString(ctx, "name"), sp.blockPosition());
            src.sendSuccess(() -> Component.literal("Created zone #" + z.id + " at " + z.min + " .. " + z.max), true);
            return 1;
        });
        return Commands.literal("create").then(nameArg);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildRemove() {
        RequiredArgumentBuilder<CommandSourceStack, Integer> idArg = Commands.argument("id", IntegerArgumentType.integer(1));
        idArg.executes(ctx -> {
            CommandSourceStack src = ctx.getSource();
            int id = IntegerArgumentType.getInteger(ctx, "id");
            var mgr = ZoneManager.get(src.getLevel());
            var removed = mgr.removeZone(id);
            if (removed != null) {
                src.sendSuccess(() -> Component.literal("Removed zone #" + id), true);
                return 1;
            } else {
                src.sendFailure(Component.literal("No zone with id " + id));
                return 0;
            }
        });
        return Commands.literal("remove").then(idArg);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildSetMode() {
        RequiredArgumentBuilder<CommandSourceStack, Integer> idArg = Commands.argument("id", IntegerArgumentType.integer(1));
        RequiredArgumentBuilder<CommandSourceStack, String> modeArg =
                Commands.argument("mode", StringArgumentType.word())
                        .suggests(MODE_SUGGESTIONS);

        modeArg.executes(ctx -> {
            CommandSourceStack src = ctx.getSource();
            int id = IntegerArgumentType.getInteger(ctx, "id");
            String m = StringArgumentType.getString(ctx, "mode").toUpperCase();
            var mgr = ZoneManager.get(src.getLevel());
            CaptureZone zone = mgr.getZone(id);
            if (zone == null) {
                src.sendFailure(Component.literal("No zone with id " + id));
                return 0;
            }
            try {
                zone.mode = CaptureMode.valueOf(m);
                zone.progress = 0f;
                zone.owner = -1;
                mgr.setDirty();
                src.sendSuccess(() -> Component.literal("Zone #" + id + " mode set to " + m), true);
                return 1;
            } catch (IllegalArgumentException ex) {
                src.sendFailure(Component.literal("Unknown mode: " + m));
                return 0;
            }
        });

        return Commands.literal("setmode").then(idArg.then(modeArg));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildInfo() {
        RequiredArgumentBuilder<CommandSourceStack, Integer> idArg = Commands.argument("id", IntegerArgumentType.integer(1));
        idArg.executes(ctx -> {
            CommandSourceStack src = ctx.getSource();
            int id = IntegerArgumentType.getInteger(ctx, "id");
            var mgr = ZoneManager.get(src.getLevel());
            CaptureZone z = mgr.getZone(id);
            if (z == null) {
                src.sendFailure(Component.literal("No zone with id " + id));
                return 0;
            }
            src.sendSuccess(() -> Component.literal("Zone #" + z.id + " '" + (z.name == null ? "<unnamed>" : z.name.getString()) + "'"), false);
            src.sendSuccess(() -> Component.literal("  Mode: " + z.mode), false);
            src.sendSuccess(() -> Component.literal("  Shape: " + z.shape + " Geom: " + z.min + " .. " + z.max), false);
            src.sendSuccess(() -> Component.literal("  Progress: " + String.format("%.3f", z.progress) + " Owner: " + z.owner), false);
            return 1;
        });
        return Commands.literal("info").then(idArg);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildStart() {
        RequiredArgumentBuilder<CommandSourceStack, String> idOrNameArg = Commands.argument("idOrName", StringArgumentType.word());
        RequiredArgumentBuilder<CommandSourceStack, String> modeArg =
                Commands.argument("mode", StringArgumentType.word()).suggests(MODE_SUGGESTIONS);
        RequiredArgumentBuilder<CommandSourceStack, String> timeArg = Commands.argument("time", StringArgumentType.word());

        timeArg.executes(ctx -> {
            CommandSourceStack src = ctx.getSource();
            var mgr = ZoneManager.get(src.getLevel());

            String idOrName = StringArgumentType.getString(ctx, "idOrName");
            String modeStr = StringArgumentType.getString(ctx, "mode");
            String time = StringArgumentType.getString(ctx, "time");

            CaptureZone z = resolveZoneByIdOrName(mgr, idOrName);
            if (z == null) {
                src.sendFailure(Component.literal("Zone not found: " + idOrName));
                return 0;
            }
            try {
                z.mode = parseMode(modeStr);
            } catch (IllegalArgumentException ex) {
                src.sendFailure(Component.literal("Unknown mode: " + modeStr));
                return 0;
            }
            int seconds = parseDurationSeconds(time);
            if (seconds <= 0) {
                src.sendFailure(Component.literal("Invalid time: " + time));
                return 0;
            }
            if (z.params == null) z.params = new CompoundTag();
            z.params.putLong("timerEndMs", System.currentTimeMillis() + (long) seconds * 1000L);
            z.params.putBoolean("timerRunning", true);
            mgr.setDirty();
            src.sendSuccess(() -> Component.literal("Started zone '" + (z.name == null ? "<unnamed>" : z.name.getString()) + "' (" + z.id + ") for " + seconds + "s"), true);
            return 1;
        });

        return Commands.literal("start").then(idOrNameArg.then(modeArg.then(timeArg)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildStop() {
        RequiredArgumentBuilder<CommandSourceStack, String> idOrNameArg = Commands.argument("idOrName", StringArgumentType.word());

        LiteralArgumentBuilder<CommandSourceStack> stopLiteral = Commands.literal("stop");
        stopLiteral.executes(ctx -> {
            CommandSourceStack src = ctx.getSource();
            var mgr = ZoneManager.get(src.getLevel());
            boolean any = false;
            for (CaptureZone z : mgr.getAll()) {
                if (z.params != null && z.params.contains("timerRunning") && z.params.getBoolean("timerRunning")) {
                    z.params.putBoolean("timerRunning", false);
                    any = true;
                }
            }
            mgr.setDirty();
            final String msg = any ? "Stopped all timers" : "No active timers";
            src.sendSuccess(() -> Component.literal(msg), true);
            return 1;
        });

        idOrNameArg.executes(ctx -> {
            CommandSourceStack src = ctx.getSource();
            var mgr = ZoneManager.get(src.getLevel());
            String idOrName = StringArgumentType.getString(ctx, "idOrName");
            CaptureZone z = resolveZoneByIdOrName(mgr, idOrName);
            if (z == null) {
                src.sendFailure(Component.literal("Zone not found: " + idOrName));
                return 0;
            }
            if (z.params == null) z.params = new CompoundTag();
            z.params.putBoolean("timerRunning", false);
            mgr.setDirty();
            src.sendSuccess(() -> Component.literal("Stopped zone '" + (z.name == null ? "<unnamed>" : z.name.getString()) + "' (" + z.id + ")"), true);
            return 1;
        });

        stopLiteral.then(idOrNameArg);
        return stopLiteral;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildInterval() {
        RequiredArgumentBuilder<CommandSourceStack, String> secsArg = Commands.argument("seconds", StringArgumentType.word());
        secsArg.executes(ctx -> {
            CommandSourceStack src = ctx.getSource();
            int secs = parseIntSafe(StringArgumentType.getString(ctx, "seconds"));
            if (secs < 1) secs = 1;
            var mgr = ZoneManager.get(src.getLevel());
            for (CaptureZone z : mgr.getAll()) {
                if (z.params == null) z.params = new CompoundTag();
                z.params.putInt("intervalSeconds", secs);
            }
            mgr.setDirty();
            final String outMsg = "Set intervalSeconds=" + secs;
            src.sendSuccess(() -> Component.literal(outMsg), true);
            return 1;
        });
        return Commands.literal("interval").then(secsArg);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildProgress() {
        // /zone progress <idOrName> <blue> <red>
        RequiredArgumentBuilder<CommandSourceStack, String> idOrNameArg = Commands.argument("idOrName", StringArgumentType.word());
        RequiredArgumentBuilder<CommandSourceStack, String> blueArg = Commands.argument("blue", StringArgumentType.word());
        RequiredArgumentBuilder<CommandSourceStack, String> redArg = Commands.argument("red", StringArgumentType.word());

        redArg.executes(ctx -> {
            CommandSourceStack src = ctx.getSource();
            var mgr = ZoneManager.get(src.getLevel());
            String idOrName = StringArgumentType.getString(ctx, "idOrName");
            String blue = StringArgumentType.getString(ctx, "blue");
            String red = StringArgumentType.getString(ctx, "red");

            CaptureZone z = resolveZoneByIdOrName(mgr, idOrName);
            if (z == null) {
                src.sendFailure(Component.literal("Zone not found: " + idOrName));
                return 0;
            }
            if (z.mode == null || !isTugMode(z.mode)) {
                src.sendFailure(Component.literal("Zone is not TUG type: " + (z.name == null ? "<unnamed>" : z.name.getString())));
                return 0;
            }
            if (z.params == null) z.params = new CompoundTag();
            z.params.putFloat("blueProgress", parsePercentFrac(blue));
            z.params.putFloat("redProgress", parsePercentFrac(red));
            ZoneManager.get(src.getLevel()).setDirty();
            src.sendSuccess(() -> Component.literal("[" + (z.name == null ? "<unnamed>" : z.name.getString()) + "] progress set: blue=" + blue + " red=" + red), true);
            return 1;
        });

        // Another variant: /zone progress <blue> <red> (set on active TUG)
        RequiredArgumentBuilder<CommandSourceStack, String> blueArgOnly = Commands.argument("blue", StringArgumentType.word());
        RequiredArgumentBuilder<CommandSourceStack, String> redArgOnly = Commands.argument("red", StringArgumentType.word());

        redArgOnly.executes(ctx -> {
            CommandSourceStack src = ctx.getSource();
            var mgr = ZoneManager.get(src.getLevel());
            CaptureZone active = mgr.getAll().stream()
                    .filter(z -> z != null && isTugMode(z.mode)
                            && z.params != null && z.params.contains("timerRunning") && z.params.getBoolean("timerRunning"))
                    .findFirst().orElse(null);
            if (active == null) {
                src.sendFailure(Component.literal("No active TUG zone"));
                return 0;
            }
            String blue = StringArgumentType.getString(ctx, "blue");
            String red = StringArgumentType.getString(ctx, "red");
            if (active.params == null) active.params = new CompoundTag();
            active.params.putFloat("blueProgress", parsePercentFrac(blue));
            active.params.putFloat("redProgress", parsePercentFrac(red));
            mgr.setDirty();
            src.sendSuccess(() -> Component.literal("Progress set on active zone: blue=" + blue + " red=" + red), true);
            return 1;
        });

        // Build progress root with both variants attached
        LiteralArgumentBuilder<CommandSourceStack> progressRoot = Commands.literal("progress");
        progressRoot.then(idOrNameArg.then(blueArg.then(redArg)));
        progressRoot.then(blueArgOnly.then(redArgOnly));
        return progressRoot;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildAutoRestart() {
        RequiredArgumentBuilder<CommandSourceStack, String> idOrNameArg = Commands.argument("idOrName", StringArgumentType.word());
        RequiredArgumentBuilder<CommandSourceStack, String> timeArg = Commands.argument("time", StringArgumentType.word());

        timeArg.executes(ctx -> {
            CommandSourceStack src = ctx.getSource();
            var mgr = ZoneManager.get(src.getLevel());
            String idOrName = StringArgumentType.getString(ctx, "idOrName");
            int seconds = parseDurationSeconds(StringArgumentType.getString(ctx, "time"));
            CaptureZone z = resolveZoneByIdOrName(mgr, idOrName);
            if (z == null) {
                src.sendFailure(Component.literal("Zone not found: " + idOrName));
                return 0;
            }
            if (z.params == null) z.params = new CompoundTag();
            z.params.putInt("autorestartSeconds", seconds);
            mgr.setDirty();
            src.sendSuccess(() -> Component.literal("[" + (z.name == null ? "<unnamed>" : z.name.getString()) + "] autorestart = " + seconds + "s"), true);
            return 1;
        });

        return Commands.literal("autorestart").then(idOrNameArg.then(timeArg));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildPos1() {
        return Commands.literal("pos1").executes(ctx -> {
            CommandSourceStack src = ctx.getSource();
            if (src.getEntity() instanceof ServerPlayer sp) {
                sp.getPersistentData().putLong("zone_pos1", sp.blockPosition().asLong());
                src.sendSuccess(() -> Component.literal("pos1 set to " + sp.blockPosition()), false);
                return 1;
            }
            src.sendFailure(Component.literal("Player-only"));
            return 0;
        });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildPos2() {
        return Commands.literal("pos2").executes(ctx -> {
            CommandSourceStack src = ctx.getSource();
            if (src.getEntity() instanceof ServerPlayer sp) {
                sp.getPersistentData().putLong("zone_pos2", sp.blockPosition().asLong());
                src.sendSuccess(() -> Component.literal("pos2 set to " + sp.blockPosition()), false);
                return 1;
            }
            src.sendFailure(Component.literal("Player-only"));
            return 0;
        });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildRate() {
        RequiredArgumentBuilder<CommandSourceStack, String> idOrNameArg = Commands.argument("idOrName", StringArgumentType.word());
        RequiredArgumentBuilder<CommandSourceStack, String> capArg = Commands.argument("cap", StringArgumentType.word());
        RequiredArgumentBuilder<CommandSourceStack, String> decapArg = Commands.argument("decap", StringArgumentType.word());
        RequiredArgumentBuilder<CommandSourceStack, String> bleedArg = Commands.argument("bleed", StringArgumentType.word());

        bleedArg.executes(ctx -> {
            CommandSourceStack src = ctx.getSource();
            var mgr = ZoneManager.get(src.getLevel());
            CaptureZone z = resolveZoneByIdOrName(mgr, StringArgumentType.getString(ctx, "idOrName"));
            if (z == null || !isTugMode(z.mode)) {
                src.sendFailure(Component.literal("Zone not found or not TUG"));
                return 0;
            }
            float cap = parsePercentFrac(StringArgumentType.getString(ctx, "cap"));
            float decap = parsePercentFrac(StringArgumentType.getString(ctx, "decap"));
            float bleed = parsePercentFrac(StringArgumentType.getString(ctx, "bleed"));
            if (z.params == null) z.params = new CompoundTag();
            z.params.putFloat("capRate", cap);
            z.params.putFloat("decapRate", decap);
            z.params.putFloat("bleedRate", bleed);
            mgr.setDirty();
            src.sendSuccess(() -> Component.literal("[" + (z.name == null ? "<unnamed>" : z.name.getString()) + "] rates: cap=" + (cap * 100) + "% decap=" + (decap * 100) + "% bleed=" + (bleed * 100) + "%"), true);
            return 1;
        });

        return Commands.literal("rate").then(idOrNameArg.then(capArg.then(decapArg.then(bleedArg))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildHelp() {
        return Commands.literal("help").executes(ctx -> {
            CommandSourceStack src = ctx.getSource();
            if (src.getEntity() instanceof ServerPlayer sp) {
                emirslav.zonecore.net.CoreNet.sendToPlayer(sp, new emirslav.zonecore.net.msg.OpenScreenMessage(4, new CompoundTag()));
                src.sendSuccess(() -> Component.literal("Opening admin GUI"), false);
                return 1;
            }
            return 0;
        });
    }

    // -------------------------
    // Helpers
    // -------------------------
    private static int parseDurationSeconds(String s) {
        if (s == null) return 0;
        s = s.trim().toLowerCase();
        try {
            if (s.endsWith("s")) return Integer.parseInt(s.substring(0, s.length() - 1));
            if (s.endsWith("m")) return Integer.parseInt(s.substring(0, s.length() - 1)) * 60;
            if (s.endsWith("h")) return Integer.parseInt(s.substring(0, s.length() - 1)) * 3600;
            return Integer.parseInt(s);
        } catch (Exception e) {
            return 0;
        }
    }

    private static float parsePercentFrac(String s) {
        if (s == null) return 0f;
        s = s.trim();
        if (s.endsWith("%")) s = s.substring(0, s.length() - 1).trim();
        try {
            return Float.parseFloat(s) / 100f;
        } catch (Exception e) {
            return 0f;
        }
    }

    private static int parseIntSafe(String s) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return 0;
        }
    }

    private static CaptureZone resolveZoneByIdOrName(ZoneManager mgr, String idOrName) {
        if (idOrName == null) return null;
        try {
            int id = Integer.parseInt(idOrName);
            CaptureZone z = mgr.getZone(id);
            if (z != null) return z;
        } catch (NumberFormatException ignored) {}
        for (CaptureZone z : mgr.getAll()) {
            if (z != null && z.name != null && idOrName.equalsIgnoreCase(z.name.getString())) return z;
        }
        return null;
    }

    private static boolean isTugMode(CaptureMode mode) {
        return mode == CaptureMode.TUG_TRANSFER || mode == CaptureMode.TUG_DRAIN;
    }

    private static CaptureMode parseMode(String s) {
        if (s == null) throw new IllegalArgumentException("mode null");
        s = s.trim().toLowerCase();
        return switch (s) {
            case "tug", "tug_transfer" -> CaptureMode.TUG_TRANSFER;
            case "tug_drain" -> CaptureMode.TUG_DRAIN;
            case "koth" -> CaptureMode.KOTH;
            case "points" -> CaptureMode.POINTS;
            case "conquest" -> CaptureMode.CONQUEST;
            case "resource", "resource_control" -> CaptureMode.RESOURCE_CONTROL;
            case "infected" -> CaptureMode.INFECTED;
            default -> {
                try {
                    yield CaptureMode.valueOf(s.toUpperCase());
                } catch (Exception e) {
                    throw new IllegalArgumentException("Unknown mode: " + s);
                }
            }
        };
    }
}
