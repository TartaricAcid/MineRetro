package com.github.tartaricacid.mineretro.client.screen;

import com.github.tartaricacid.mineretro.client.network.ClientPacketHandlers;
import com.github.tartaricacid.mineretro.network.InputPacket;
import com.github.tartaricacid.mineretro.network.LeaveGamePacket;
import com.github.tartaricacid.mineretro.network.MineretroNetwork;
import com.github.tartaricacid.mineretro.network.OpenGamePacket;
import com.github.tartaricacid.mineretro.network.VideoFramePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class RemoteGameScreen extends Screen {
    private final OpenGamePacket session;
    private final RemoteVideoRenderer videoRenderer;
    private final RemoteInput input;
    private boolean sendLeave = true;
    private boolean hasMousePosition;
    private double lastMouseX;
    private double lastMouseY;

    public RemoteGameScreen(OpenGamePacket session) {
        super(Component.literal(session.title()));
        this.session = session;
        this.videoRenderer = new RemoteVideoRenderer(session.rotation(), session.aspectRatio(), session.screenShaders());
        this.input = new RemoteInput();
    }

    public long sessionId() {
        return session.sessionId();
    }

    public void acceptFrame(VideoFramePacket packet) {
        if (packet.sessionId() == session.sessionId()) {
            videoRenderer.accept(packet);
        }
    }

    @Override
    public void tick() {
        super.tick();
        int buttons = input.readButtons();
        MineretroNetwork.CHANNEL.sendToServer(new InputPacket(session.sessionId(), buttons, input.takeMouseDeltaX(),
                input.takeMouseDeltaY(), input.takeMouseWheel(), input.readMouseButtons()));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        videoRenderer.render(graphics, width, height);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        input.keyPressed(keyCode, scanCode);
        return true;
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        input.keyReleased(keyCode, scanCode);
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        input.mouseButton(button, true);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        input.mouseButton(button, false);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        input.mouseScrolled(delta);
        return true;
    }

    @Override
    protected void init() {
        super.init();
        hasMousePosition = false;
        GLFW.glfwSetInputMode(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_DISABLED);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        if (hasMousePosition) {
            double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
            input.mouseMoved((mouseX - lastMouseX) * guiScale, (mouseY - lastMouseY) * guiScale);
        }
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        hasMousePosition = true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (sendLeave) {
            MineretroNetwork.CHANNEL.sendToServer(new LeaveGamePacket(session.sessionId()));
            sendLeave = false;
        }
        videoRenderer.close();
        ClientPacketHandlers.clear(this);
        GLFW.glfwSetInputMode(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
        super.onClose();
    }

    public void closeWithoutNetworkMessage() {
        sendLeave = false;
        videoRenderer.close();
        ClientPacketHandlers.clear(this);
        GLFW.glfwSetInputMode(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
    }
}
