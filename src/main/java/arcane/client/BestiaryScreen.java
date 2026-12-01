package arcane.client;

import arcane.data.Bestiary;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

/** Бестиарий: сколько кого убито, следующий порог и постоянный бонус. */
public class BestiaryScreen extends Screen {
	private final Bestiary data;

	public BestiaryScreen(List<Integer> kills) {
		super(Text.translatable("screen.arcane.bestiary"));
		this.data = new Bestiary(kills);
	}

	@Override
	protected void init() {
		this.addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), b -> this.close())
				.dimensions(this.width / 2 - 50, this.height - 28, 100, 20).build());
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		int cx = this.width / 2;
		int left = cx - 170;
		context.drawCenteredTextWithShadow(this.textRenderer, this.title, cx, 10, 0xFFFFFF);
		for (int i = 0; i < Bestiary.COUNT; i++) {
			int y = 30 + i * 32;
			int kills = data.kills(i);
			int tier = Bestiary.tier(i, kills);
			int next = Bestiary.nextThreshold(i, kills);
			int color = tier > 0 ? 0xFF8CFF8C : 0xFFFFFFFF;
			context.drawTextWithShadow(this.textRenderer, Text.translatable("bestiary.arcane." + i), left, y, color);
			Text progress = next < 0
					? Text.translatable("screen.arcane.bestiary_max", kills)
					: Text.translatable("screen.arcane.bestiary_next", kills, next);
			context.drawTextWithShadow(this.textRenderer, progress, left + 200, y, 0xFFFFD966);
			context.drawTextWithShadow(this.textRenderer, Text.translatable("bestiary.arcane.perk." + i), left, y + 11,
					tier > 0 ? 0xFFB0FFB0 : 0xFF999999);
		}
	}
}
