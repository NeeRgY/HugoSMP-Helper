package de.hugohelper;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Zeichenhilfen und Farben fuer das eigene Design. */
final class Ui {
	private Ui() {}

	static final int PANEL = 0xF0141420;
	static final int SIDEBAR = 0xFF1B1B2A;
	static final int ROW = 0xFF222234;
	static final int ROW_HOVER = 0xFF2C2C44;
	static final int ACCENT = 0xFFFFB020;
	static final int TEXT = 0xFFEDEDF5;
	static final int MUTED = 0xFF8C8CA8;
	static final int OFF = 0xFF4A4A62;

	/** Rechteck mit abgerundeten Ecken. */
	static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		g.fill(x + 2, y, x + w - 2, y + 1, color);
		g.fill(x + 1, y + 1, x + w - 1, y + 2, color);
		g.fill(x, y + 2, x + w, y + h - 2, color);
		g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
		g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
	}

	static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
