package ghost;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public abstract class Module {
    protected static final MinecraftClient mc = MinecraftClient.getInstance();
    public final String name, category;
    public boolean enabled;

    protected Module(String name, String category) { this.name = name; this.category = category; }
    public void toggle() {
        enabled = !enabled;
        if (!enabled && mc.player != null) onDisable();
    }
    public void tick() {}
    protected void onDisable() {}
    protected void msg(String s) { mc.player.sendMessage(Text.literal("§8[§bGhost§8]§r " + s), false); }
}
