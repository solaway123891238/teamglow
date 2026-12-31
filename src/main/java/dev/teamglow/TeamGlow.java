package dev.teamglow;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class TeamGlow implements ClientModInitializer {
    static final Map<String, Integer> COLORS = new LinkedHashMap<>();
    // lowercase player name -> RGB
    static final Map<String, Integer> GLOWING = new LinkedHashMap<>();
    // lowercase player name -> name as typed or seen
    static final Map<String, String> NAMES = new LinkedHashMap<>();
    // lowercase player name -> where the client last saw them in this world
    static final Map<String, BlockPos> LAST_SEEN = new HashMap<>();
    static boolean showBox = true;
    static boolean showName = true;
    private static ClientLevel lastLevel;
    private static boolean openScreen;

    static {
        COLORS.put("black", 0x000000);
        COLORS.put("dark_blue", 0x0000AA);
        COLORS.put("dark_green", 0x00AA00);
        COLORS.put("dark_aqua", 0x00AAAA);
        COLORS.put("dark_red", 0xAA0000);
        COLORS.put("dark_purple", 0xAA00AA);
        COLORS.put("gold", 0xFFAA00);
        COLORS.put("gray", 0xAAAAAA);
        COLORS.put("dark_gray", 0x555555);
        COLORS.put("blue", 0x5555FF);
        COLORS.put("green", 0x55FF55);
        COLORS.put("aqua", 0x55FFFF);
        COLORS.put("red", 0xFF5555);
        COLORS.put("light_purple", 0xFF55FF);
        COLORS.put("yellow", 0xFFFF55);
        COLORS.put("white", 0xFFFFFF);
        COLORS.put("orange", 0xFF8800);
        COLORS.put("pink", 0xFF99CC);
        COLORS.put("purple", 0x9933FF);
    }

    /** Returns the chosen color for this entity, or null if it should not glow. */
    public static Integer colorFor(Entity entity) {
        if (GLOWING.isEmpty() || !(entity instanceof Player player)) return null;
        return GLOWING.get(player.getScoreboardName().toLowerCase(Locale.ROOT));
    }

    @Override
    public void onInitializeClient() {
        Updater.start();
        KeyMapping menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.teamglow.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K,
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("teamglow", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level != lastLevel) {
                lastLevel = client.level;
                LAST_SEEN.clear();
            }
            if (client.level != null) {
                for (Player other : client.level.players()) {
                    LAST_SEEN.put(other.getScoreboardName().toLowerCase(Locale.ROOT), other.blockPosition());
                }
            }
            while (menuKey.consumeClick()) openScreen = true;
            // Opened a tick later so the closing chat box does not replace it.
            if (openScreen && client.player != null) {
                openScreen = false;
                client.gui.setScreen(new GlowScreen());
            }
        });

        // Our own always-on-top drawing. It does not depend on the glow effect or
        // on the player model being drawn.
        LevelRenderEvents.BEFORE_GIZMOS.register(context -> drawThroughWalls());

        // "/team" is a vanilla command, so only "team glow" is intercepted.
        // Every other /team command still goes to the server.
        ClientSendMessageEvents.ALLOW_COMMAND.register(command -> {
            String[] parts = command.trim().split("\\s+");
            if (parts.length < 2 || !parts[0].equalsIgnoreCase("team") || !parts[1].equalsIgnoreCase("glow")) {
                return true;
            }
            if (parts.length == 3 && parts[2].equalsIgnoreCase("clear")) {
                clear();
            } else if (parts.length == 3 && parts[2].equalsIgnoreCase("list")) {
                openScreen = true;
            } else if (parts.length == 4) {
                set(parts[2], parts[3]);
            } else {
                say("Usage: /team glow <player> <color|#RRGGBB|off>  or  /team glow <list|clear>");
            }
            return false;
        });

        // /teamglow does the same thing, with tab completion.
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
            ClientCommands.literal("teamglow")
                .then(ClientCommands.literal("list").executes(context -> {
                    openScreen = true;
                    return 1;
                }))
                .then(ClientCommands.literal("clear").executes(context -> {
                    clear();
                    return 1;
                }))
                .then(ClientCommands.argument("player", StringArgumentType.word())
                    .suggests((context, builder) -> {
                        var connection = context.getSource().getClient().getConnection();
                        if (connection != null) {
                            String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
                            for (var info : connection.getOnlinePlayers()) {
                                String name = info.getProfile().name();
                                if (name.toLowerCase(Locale.ROOT).startsWith(typed)) builder.suggest(name);
                            }
                        }
                        return builder.buildFuture();
                    })
                    .then(ClientCommands.argument("color", StringArgumentType.greedyString())
                        .suggests((context, builder) -> {
                            String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
                            for (String color : COLORS.keySet()) {
                                if (color.startsWith(typed)) builder.suggest(color);
                            }
                            if ("off".startsWith(typed)) builder.suggest("off");
                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            set(StringArgumentType.getString(context, "player"),
                                StringArgumentType.getString(context, "color"));
                            return 1;
                        })))));
    }

    private static void drawThroughWalls() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || GLOWING.isEmpty() || (!showBox && !showName)) return;
        float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (Player other : client.level.players()) {
            Integer rgb = colorFor(other);
            if (other == client.player || rgb == null) continue;
            int argb = 0xFF000000 | rgb;
            Vec3 now = other.getPosition(partial);
            if (showBox) {
                AABB box = other.getBoundingBox().move(now.subtract(other.position()));
                Gizmos.cuboid(box, GizmoStyle.stroke(argb, 2.5f)).setAlwaysOnTop();
            }
            if (showName) {
                Gizmos.billboardText(other.getScoreboardName(), now.add(0, other.getBbHeight() + 0.7, 0),
                    TextGizmo.Style.forColorAndCentered(argb)).setAlwaysOnTop();
            }
        }
    }

    static void set(String player, String color) {
        String key = player.toLowerCase(Locale.ROOT);
        String value = color.trim().toLowerCase(Locale.ROOT);
        if (value.equals("off") || value.equals("none")) {
            say(GLOWING.remove(key) != null ? "Stopped glowing " + player : player + " was not glowing");
            return;
        }
        Integer rgb = COLORS.get(value);
        if (rgb == null && value.matches("#[0-9a-f]{6}")) rgb = Integer.parseInt(value.substring(1), 16);
        if (rgb == null) {
            say("Unknown color. Use: " + String.join(", ", COLORS.keySet()) + ", or #RRGGBB");
            return;
        }
        GLOWING.put(key, rgb);
        NAMES.put(key, player);
        say(player + " now glows " + value);
    }

    private static void clear() {
        GLOWING.clear();
        say("Cleared all glows");
    }

    private static void say(String message) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendSystemMessage(Component.literal("[TeamGlow] " + message));
    }
}
