package com.github.tartaricacid.mineretro.client;

import com.github.tartaricacid.mineretro.Mineretro;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = Mineretro.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ModKeyMappings {
    public static final KeyMapping[] BUTTONS = {
            mapping("b", GLFW.GLFW_KEY_Z), mapping("y", GLFW.GLFW_KEY_X), mapping("select", GLFW.GLFW_KEY_BACKSPACE),
            mapping("start", GLFW.GLFW_KEY_ENTER), mapping("up", GLFW.GLFW_KEY_UP), mapping("down", GLFW.GLFW_KEY_DOWN),
            mapping("left", GLFW.GLFW_KEY_LEFT), mapping("right", GLFW.GLFW_KEY_RIGHT), mapping("a", GLFW.GLFW_KEY_A),
            mapping("x", GLFW.GLFW_KEY_S), mapping("l", GLFW.GLFW_KEY_Q), mapping("r", GLFW.GLFW_KEY_W)
    };

    private ModKeyMappings() { }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        for (KeyMapping button : BUTTONS) event.register(button);
    }

    private static KeyMapping mapping(String button, int key) {
        return new KeyMapping("key.mineretro.controller." + button, key, "key.category.mineretro.controller");
    }
}
