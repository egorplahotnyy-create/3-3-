package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

public final class Hud {
    private static final int BG = 0xA0121218;
    private static final int WHITE = 0xFFFFFFFF;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private static final Deque<Long> LEFT = new ArrayDeque<>();
    private static final Deque<Long> RIGHT = new ArrayDeque<>();
    private static boolean leftDown, rightDown;

    public static void render(DrawContext ctx, RenderTickCounter counter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        trackClicks(mc);
        if (mc.player == null || mc.options.hudHidden) return;
        if (Module.WINTER.enabled) Winter.render(ctx);
        if (mc.getDebugHud().shouldShowDebugHud()) return;
        for (Module m : Module.values()) {
            if (m.category == Module.Category.HUD && m.enabled) draw(ctx, mc, m);
        }
    }

    private static void draw(DrawContext ctx, MinecraftClient mc, Module m) {
        ClientPlayerEntity p = mc.player;
        switch (m) {
            case WATERMARK -> text(ctx, mc, m, Brand.first(), " " + Brand.second());
            case FPS -> text(ctx, mc, m, "FPS ", String.valueOf(mc.getCurrentFps()));
            case PING -> {
                PlayerListEntry entry = mc.getNetworkHandler() == null ? null
                        : mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
                text(ctx, mc, m, "Ping ", (entry == null ? 0 : entry.getLatency()) + " ms");
            }
            case COORDS -> text(ctx, mc, m, "XYZ ",
                    String.format("%d %d %d", p.getBlockX(), p.getBlockY(), p.getBlockZ()));
            case DIRECTION -> text(ctx, mc, m, "Facing ", p.getHorizontalFacing().asString());
            case CLOCK -> text(ctx, mc, m, "Time ", LocalTime.now().format(TIME));
            case CPS -> text(ctx, mc, m, "CPS ", LEFT.size() + " | " + RIGHT.size());
            case KEYSTROKES -> keystrokes(ctx, mc, m);
            case GPS -> gps(ctx, mc, m, p);
            case ARMOR -> armor(ctx, mc, m);
            case POTIONS -> potions(ctx, mc, m);
            case ARRAY_LIST -> arrayList(ctx, mc);
            default -> { }
        }
    }

    private static void text(DrawContext ctx, MinecraftClient mc, Module m, String label, String value) {
        int labelWidth = mc.textRenderer.getWidth(label);
        m.width = labelWidth + mc.textRenderer.getWidth(value) + 10;
        m.height = 14;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        Ui.round(ctx, x, y, m.width, m.height, BG);
        ctx.fill(x + 2, y + m.height - 1, x + m.width - 2, y + m.height, Config.accent());
        ctx.drawTextWithShadow(mc.textRenderer, label, x + 5, y + 3, Config.accent());
        ctx.drawTextWithShadow(mc.textRenderer, value, x + 5 + labelWidth, y + 3, WHITE);
    }

    private static void gps(DrawContext ctx, MinecraftClient mc, Module m, ClientPlayerEntity p) {
        if (!Gps.active) {
            m.width = 60;
            m.height = 14;
            return;
        }
        text(ctx, mc, m, "GPS " + Gps.arrow(p) + " ", Gps.distance(p) + " m");
        int cx = ctx.getScaledWindowWidth() / 2, y = 24, half = 70;
        Ui.round(ctx, cx - half, y, half * 2, 5, BG);
        ctx.fill(cx, y, cx + 1, y + 5, 0x80FFFFFF);
        float diff = Gps.diff(p);
        int off = (int) (Math.max(-90f, Math.min(90f, diff)) / 90f * (half - 3));
        int color = Math.abs(diff) > 90 ? Ui.alpha(Config.accent(), 0x80) : Config.accent();
        ctx.fill(cx + off - 2, y - 2, cx + off + 3, y + 7, color);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, Gps.distance(p) + " m", cx, y + 10, WHITE);
    }

    private static void keystrokes(DrawContext ctx, MinecraftClient mc, Module m) {
        m.width = 62;
        m.height = 62;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        key(ctx, mc, x + 21, y, 20, "W", mc.options.forwardKey);
        key(ctx, mc, x, y + 21, 20, "A", mc.options.leftKey);
        key(ctx, mc, x + 21, y + 21, 20, "S", mc.options.backKey);
        key(ctx, mc, x + 42, y + 21, 20, "D", mc.options.rightKey);
        key(ctx, mc, x, y + 42, 62, "SPACE", mc.options.jumpKey);
    }

    private static void key(DrawContext ctx, MinecraftClient mc, int x, int y, int w, String name, KeyBinding key) {
        boolean down = key.isPressed();
        Ui.round(ctx, x, y, w, 20, down ? Ui.alpha(Config.accent(), 0xD0) : BG);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, name, x + w / 2, y + 6, down ? 0xFF101015 : WHITE);
    }

    private static void armor(DrawContext ctx, MinecraftClient mc, Module m) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
        m.width = slots.length * 18;
        m.height = 18;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = mc.player.getEquippedStack(slots[i]);
            if (stack.isEmpty()) continue;
            ctx.drawItem(stack, x + i * 18 + 1, y + 1);
            ctx.drawStackOverlay(mc.textRenderer, stack, x + i * 18 + 1, y + 1);
        }
    }

    private static void potions(DrawContext ctx, MinecraftClient mc, Module m) {
        List<String> lines = new ArrayList<>();
        for (StatusEffectInstance e : mc.player.getStatusEffects()) {
            if (!e.shouldShowIcon()) continue;
            String time = e.isInfinite() ? "∞"
                    : String.format("%d:%02d", e.getDuration() / 1200, e.getDuration() / 20 % 60);
            lines.add(e.getEffectType().value().getName().getString()
                    + " " + (e.getAmplifier() + 1) + "  " + time);
        }
        m.width = 60;
        for (String line : lines) m.width = Math.max(m.width, mc.textRenderer.getWidth(line) + 10);
        m.height = Math.max(1, lines.size()) * 14;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        for (int i = 0; i < lines.size(); i++) {
            Ui.round(ctx, x, y + i * 14, m.width, 13, BG);
            ctx.fill(x + 1, y + i * 14 + 2, x + 2, y + i * 14 + 11, Config.accent());
            ctx.drawTextWithShadow(mc.textRenderer, lines.get(i), x + 5, y + i * 14 + 3, WHITE);
        }
    }

    private static void arrayList(DrawContext ctx, MinecraftClient mc) {
        List<String> names = new ArrayList<>();
        for (Module m : Module.values()) {
            if (m.enabled && m.category != Module.Category.HUD) names.add(m.title);
        }
        names.sort(Comparator.comparingInt((String s) -> mc.textRenderer.getWidth(s)).reversed());
        int y = 4;
        for (String name : names) {
            int w = mc.textRenderer.getWidth(name) + 10;
            int x = ctx.getScaledWindowWidth() - w - 3;
            Ui.round(ctx, x, y, w, 13, BG);
            ctx.fill(x + w - 1, y + 1, x + w, y + 12, Config.accent());
            ctx.drawTextWithShadow(mc.textRenderer, name, x + 5, y + 3, Config.accent());
            y += 14;
        }
    }

    public static void crosshair(DrawContext ctx) {
        int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
        int c = Config.accent();
        ctx.fill(cx - 6, cy, cx - 2, cy + 1, c);
        ctx.fill(cx + 3, cy, cx + 7, cy + 1, c);
        ctx.fill(cx, cy - 6, cx + 1, cy - 2, c);
        ctx.fill(cx, cy + 3, cx + 1, cy + 7, c);
        ctx.fill(cx, cy, cx + 1, cy + 1, c);
    }

    private static int clampX(DrawContext ctx, Module m) {
        return Math.max(0, Math.min(m.x, ctx.getScaledWindowWidth() - m.width));
    }

    private static int clampY(DrawContext ctx, Module m) {
        return Math.max(0, Math.min(m.y, ctx.getScaledWindowHeight() - m.height));
    }

    private static void trackClicks(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        long window = GLFW.glfwGetCurrentContext();
        boolean inGame = window != 0 && mc.currentScreen == null;
        boolean l = inGame && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = inGame && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (l && !leftDown) LEFT.add(now);
        if (r && !rightDown) RIGHT.add(now);
        leftDown = l;
        rightDown = r;
        while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
        while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
    }
}
