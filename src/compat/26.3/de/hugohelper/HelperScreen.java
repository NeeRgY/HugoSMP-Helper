package de.hugohelper;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Basis der eigenen Fenster; Fassung fuer Minecraft 26.3. */
abstract class HelperScreen extends Screen {
	HelperScreen(Component title) {
		super(title);
	}

	/** Abdunklung hinter dem Fenster (ARGB). */
	protected abstract int dim();

	protected abstract void draw(GuiGraphicsExtractor g, int mx, int my);

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, width, height, dim());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		draw(g, mouseX, mouseY);
	}
}
