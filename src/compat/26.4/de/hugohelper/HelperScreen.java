package de.hugohelper;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Basis der eigenen Fenster; Fassung fuer Minecraft 26.4. */
abstract class HelperScreen extends Screen {
	HelperScreen(Component title) {
		super(title);
	}

	/** Abdunklung hinter dem Fenster (ARGB). */
	protected abstract int dim();

	protected abstract void draw(GuiGraphicsExtractor g, int mx, int my);

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		g.fill(0, 0, width, height, dim());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		draw(g, g.mouseX(), g.mouseY());
	}
}
