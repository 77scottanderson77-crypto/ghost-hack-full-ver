package ghost;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class Ghost implements ClientModInitializer {
    private boolean held;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean down = InputUtil.isKeyPressed(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
            if (down && !held && mc.currentScreen == null) mc.setScreen(new ClickGui());
            held = down;
            if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
            for (Module m : Modules.ALL) if (m.enabled) m.tick();
        });
        HudElementRegistry.addLast(Identifier.of("ghost", "hud"), (ctx, delta) -> {
            var mc = Module.mc;
            if (mc.player == null) return;
            ctx.drawTextWithShadow(mc.textRenderer, "Ghost Client", 4, 4, 0xFF55FFFF);
            int y = 16;
            for (Module m : Modules.ALL) if (m.enabled) {
                ctx.drawTextWithShadow(mc.textRenderer, m.name, 4, y, 0xFFFFFFFF);
                y += 10;
            }
        });
    }
}
