package ghost;

import java.util.List;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class ClickGui extends Screen {
    private static final List<String> CATS = List.of("Combat", "Base", "Utility");
    public ClickGui() { super(Text.literal("Ghost")); }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        for (int c = 0; c < CATS.size(); c++) {
            int x = 20 + c * 110, y = 40;
            ctx.fill(x, y - 16, x + 100, y, 0xFF0E7490);
            ctx.drawTextWithShadow(textRenderer, CATS.get(c), x + 5, y - 12, 0xFFFFFFFF);
            for (Module m : Modules.ALL) if (m.category.equals(CATS.get(c))) {
                ctx.fill(x, y, x + 100, y + 16, m.enabled ? 0xE0155E75 : 0xE0111111);
                ctx.drawTextWithShadow(textRenderer, m.name, x + 5, y + 4, 0xFFFFFFFF);
                y += 16;
            }
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        for (int c = 0; c < CATS.size(); c++) {
            int x = 20 + c * 110, y = 40;
            for (Module m : Modules.ALL) if (m.category.equals(CATS.get(c))) {
                if (click.x() >= x && click.x() < x + 100 && click.y() >= y && click.y() < y + 16) {
                    m.toggle();
                    return true;
                }
                y += 16;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean shouldPause() { return false; }
}
