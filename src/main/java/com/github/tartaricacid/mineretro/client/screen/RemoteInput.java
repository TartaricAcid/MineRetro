package com.github.tartaricacid.mineretro.client.screen;

import com.github.tartaricacid.mineretro.client.ModKeyMappings;
final class RemoteInput {
    private final boolean[] buttons = new boolean[ModKeyMappings.BUTTONS.length];
    private int mouseDeltaX;
    private int mouseDeltaY;
    private int mouseWheel;
    private int mouseButtons;

    int readButtons() {
        int buttons = 0;
        for (int id = 0; id < this.buttons.length; id++) if (this.buttons[id]) buttons |= 1 << id;
        return buttons;
    }

    void keyPressed(int keyCode, int scanCode) { setKey(keyCode, scanCode, true); }

    void keyReleased(int keyCode, int scanCode) { setKey(keyCode, scanCode, false); }

    void mouseButton(int button, boolean pressed) {
        if (button < 0 || button > 30) return;
        int mask = 1 << button;
        mouseButtons = pressed ? mouseButtons | mask : mouseButtons & ~mask;
    }

    void mouseMoved(double deltaX, double deltaY) {
        mouseDeltaX = clamp(mouseDeltaX + (int) Math.round(deltaX));
        mouseDeltaY = clamp(mouseDeltaY + (int) Math.round(deltaY));
    }

    short takeMouseDeltaX() {
        short delta = (short) mouseDeltaX;
        mouseDeltaX = 0;
        return delta;
    }

    short takeMouseDeltaY() {
        short delta = (short) mouseDeltaY;
        mouseDeltaY = 0;
        return delta;
    }

    int readMouseButtons() {
        return mouseButtons;
    }

    void mouseScrolled(double delta) {
        mouseWheel = clamp(mouseWheel + (int) Math.round(delta));
    }

    short takeMouseWheel() {
        short delta = (short) mouseWheel;
        mouseWheel = 0;
        return delta;
    }

    private void setKey(int keyCode, int scanCode, boolean pressed) {
        for (int id = 0; id < ModKeyMappings.BUTTONS.length; id++) {
            if (ModKeyMappings.BUTTONS[id].matches(keyCode, scanCode)) buttons[id] = pressed;
        }
    }

    private static int clamp(int value) {
        return Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, value));
    }
}
