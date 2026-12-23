package uz.bloody;

import java.util.ArrayDeque;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public class BloodyVisual implements ClientModInitializer {
    private static final int RED = 0xFFFF3344, WHITE = 0xFFFFFFFF, BG = 0x90000000;
    private final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private boolean wasLeft, wasRight, visible = true;
    private double bps;

    @Override
    public void onInitializeClient() {
        KeyBinding toggle = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("Bloody HUD", GLFW.GLFW_KEY_RIGHT_SHIFT, "BloodyVisual"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggle.wasPressed()) visible = !visible;
            if (mc.player != null)
                bps = Math.hypot(mc.player.getX() - mc.player.prevX, mc.player.getZ() - mc.player.prevZ) * 20;
        });
        HudRenderCallback.EVENT.register((ctx, tick) -> render(ctx));
    }

    private void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!visible || mc.player == null || mc.options.hudHidden
                || mc.inGameHud.getDebugHud().shouldShowDebugHud()) return;
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();

        PlayerListEntry me = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        text(ctx, "BloodyVisual", 4, 4, RED);
        text(ctx, "FPS: " + mc.getCurrentFps() + "  Ping: " + (me == null ? 0 : me.getLatency()) + " ms", 4, 16, WHITE);
        text(ctx, String.format("XYZ: %.0f %.0f %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ()), 4, 28, WHITE);
        text(ctx, String.format("BPS: %.2f", bps), 4, 40, WHITE);

        // Potions
        int y = 56;
        for (StatusEffectInstance e : mc.player.getStatusEffects()) {
            String time = e.isInfinite() ? "∞" : String.format("%d:%02d", e.getDuration() / 1200, e.getDuration() / 20 % 60);
            text(ctx, e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1) + "  " + time, 4, y, WHITE);
            y += 12;
        }

        // Armor (bosh tepada)
        int ay = h / 2 - 36;
        for (int i = 3; i >= 0; i--) {
            ItemStack s = mc.player.getInventory().armor.get(i);
            if (s.isEmpty()) continue;
            ctx.drawItem(s, w - 22, ay);
            ctx.drawItemInSlot(mc.textRenderer, s, w - 22, ay);
            ay += 18;
        }

        // Keystrokes + CPS
        long win = mc.getWindow().getHandle();
        boolean l = GLFW.glfwGetMouseButton(win, 0) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(win, 1) == GLFW.GLFW_PRESS;
        long now = System.currentTimeMillis();
        if (l && !wasLeft && mc.currentScreen == null) left.add(now);
        if (r && !wasRight && mc.currentScreen == null) right.add(now);
        wasLeft = l;
        wasRight = r;
        while (!left.isEmpty() && now - left.peek() > 1000) left.poll();
        while (!right.isEmpty() && now - right.peek() > 1000) right.poll();

        int x = w - 70, ky = h - 70;
        key(ctx, "W", x + 22, ky, 20, mc.options.forwardKey.isPressed());
        key(ctx, "A", x, ky + 22, 20, mc.options.leftKey.isPressed());
        key(ctx, "S", x + 22, ky + 22, 20, mc.options.backKey.isPressed());
        key(ctx, "D", x + 44, ky + 22, 20, mc.options.rightKey.isPressed());
        key(ctx, "L " + left.size(), x, ky + 44, 31, l);
        key(ctx, "R " + right.size(), x + 33, ky + 44, 31, r);
    }

    private void text(DrawContext ctx, String s, int x, int y, int color) {
        ctx.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, s, x, y, color);
    }

    private void key(DrawContext ctx, String s, int x, int y, int width, boolean down) {
        ctx.fill(x, y, x + width, y + 20, down ? RED : BG);
        ctx.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, s, x + width / 2, y + 6, WHITE);
    }
}
