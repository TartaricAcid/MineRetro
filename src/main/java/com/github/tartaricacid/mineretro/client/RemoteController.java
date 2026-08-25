package com.github.tartaricacid.mineretro.client;

import com.github.tartaricacid.mineretro.Mineretro;
import com.github.tartaricacid.mineretro.common.item.ArcadeRemoteItem;
import com.github.tartaricacid.mineretro.network.InputPacket;
import com.github.tartaricacid.mineretro.network.LeaveGamePacket;
import com.github.tartaricacid.mineretro.network.MineretroNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = Mineretro.MOD_ID, value = Dist.CLIENT)
public final class RemoteController {
    private static long sessionId = -1L;
    private static final boolean[] pressedButtons = new boolean[ModKeyMappings.BUTTONS.length];
    private static int currentButtons;
    private static int keepAliveTicks;
    private static boolean exitRequested;

    private RemoteController() {
    }

    public static void activate(long newSessionId) {
        if (sessionId >= 0 && sessionId != newSessionId) deactivate();
        sessionId = newSessionId;
        currentButtons = 0;
        keepAliveTicks = 0;
        exitRequested = false;
    }

    public static void clear(long closedSessionId) {
        if (sessionId == closedSessionId) {
            sessionId = -1L;
            currentButtons = 0;
            java.util.Arrays.fill(pressedButtons, false);
            exitRequested = false;
        }
    }

    public static boolean isActive() {
        return sessionId >= 0;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || sessionId < 0 || Minecraft.getInstance().player == null) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (exitRequested || minecraft.screen != null || minecraft.player.isSpectator()
                || (!(minecraft.player.getMainHandItem().getItem() instanceof ArcadeRemoteItem)
                && !(minecraft.player.getOffhandItem().getItem() instanceof ArcadeRemoteItem))) {
            deactivate();
            return;
        }
        int buttons = 0;
        for (int index = 0; index < ModKeyMappings.BUTTONS.length; index++) {
            if (pressedButtons[index]) buttons |= 1 << index;
        }
        if (buttons != currentButtons || keepAliveTicks-- <= 0) {
            MineretroNetwork.CHANNEL.sendToServer(new InputPacket(sessionId, buttons, (short) 0, (short) 0, (short) 0, 0));
            currentButtons = buttons;
            keepAliveTicks = 5;
        }
    }

    @SubscribeEvent
    public static void captureKey(InputEvent.Key event) {
        if (sessionId < 0 || Minecraft.getInstance().screen != null) return;
        if (event.getKey() == GLFW.GLFW_KEY_ESCAPE && event.getAction() == InputConstants.PRESS) {
            exitRequested = true;
            KeyMapping.set(InputConstants.getKey(event.getKey(), event.getScanCode()), false);
            return;
        }
        for (int index = 0; index < ModKeyMappings.BUTTONS.length; index++) {
            if (!ModKeyMappings.BUTTONS[index].matches(event.getKey(), event.getScanCode())) continue;
            pressedButtons[index] = event.getAction() != InputConstants.RELEASE;
        }
        KeyMapping.set(InputConstants.getKey(event.getKey(), event.getScanCode()), false);
    }

    @SubscribeEvent
    public static void captureMouse(InputEvent.MouseButton.Pre event) {
        if (isActive()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void captureInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (!isActive()) return;
        event.getKeyMapping().setDown(false);
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void captureScroll(InputEvent.MouseScrollingEvent event) {
        if (isActive()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void preventPauseScreen(ScreenEvent.Opening event) {
        if (event.getNewScreen() instanceof PauseScreen && (isActive() || exitRequested)) {
            event.setCanceled(true);
            deactivate();
        }
    }

    @SubscribeEvent
    public static void renderStatus(RenderGuiOverlayEvent.Post event) {
        if (!isActive() || !event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) return;
        var graphics = event.getGuiGraphics();
        Component label = Component.translatable("hud.mineretro.remote_controller_active");
        float scale = 0.75F;
        int width = Minecraft.getInstance().font.width(label);
        int x = Math.round((event.getWindow().getGuiScaledWidth() - width * scale) / 2.0F);
        int y = event.getWindow().getGuiScaledHeight() - 54;
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.fill(-5, -3, width + 5, 11, 0xA0101010);
        graphics.drawString(Minecraft.getInstance().font, label, 0, 0, 0xFF70E090, false);
        graphics.pose().popPose();
    }

    private static void deactivate() {
        if (sessionId < 0) return;
        MineretroNetwork.CHANNEL.sendToServer(new InputPacket(sessionId, 0, (short) 0, (short) 0, (short) 0, 0));
        MineretroNetwork.CHANNEL.sendToServer(new LeaveGamePacket(sessionId));
        sessionId = -1L;
        currentButtons = 0;
        keepAliveTicks = 0;
        java.util.Arrays.fill(pressedButtons, false);
        exitRequested = false;
    }
}
