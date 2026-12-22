package de.hugohelper;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** HUD-Elemente mit der Maus verschieben. */
public final class HudEditorScreen extends HelperScreen {
	private final Screen parent;
	private Hud.Element dragging;
	private double grabX;
	private double grabY;

	public HudEditorScreen(Screen parent) {
		super(Component.literal("HUD bearbeiten"));
		this.parent = parent;
	}

	private int buttonY() { return height / 2 + 6; }

	@Override
	protected int dim() {
		return 0x50000000;
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, int mx, int my) {
		g.centeredText(font, "Elemente mit der linken Maustaste ziehen", width / 2, height / 2 - 14, Ui.TEXT);
		int bx = width / 2;
		button(g, "Zurücksetzen", bx - 104, mx, my);
		button(g, "Fertig", bx + 4, mx, my);
		for (Hud.Element e : Hud.Element.values()) {
			if (!e.enabled()) continue;
			Hud.Box box = Hud.box(e, Hud.text(e, true), width, height);
			Hud.drawBox(g, box);
			boolean hover = dragging == e || dragging == null && Ui.inside(mx, my, box.x(), box.y(), box.w(), box.h());
			g.outline(box.x() - 1, box.y() - 1, box.w() + 2, box.h() + 2, hover ? Ui.ACCENT : 0x80FFFFFF);
		}
	}

	private void button(GuiGraphicsExtractor g, String label, int x, int mx, int my) {
		Ui.round(g, x, buttonY(), 100, 20, Ui.inside(mx, my, x, buttonY(), 100, 20) ? Ui.ROW_HOVER : Ui.PANEL);
		g.centeredText(font, label, x + 50, buttonY() + 6, Ui.TEXT);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
		double mx = event.x();
		double my = event.y();
		Hud.Element[] all = Hud.Element.values();
		// Rueckwaerts: das zuletzt gezeichnete Element liegt oben.
		for (int i = all.length - 1; i >= 0; i--) {
			if (!all[i].enabled()) continue;
			Hud.Box box = Hud.box(all[i], Hud.text(all[i], true), width, height);
			if (Ui.inside(mx, my, box.x(), box.y(), box.w(), box.h())) {
				dragging = all[i];
				grabX = mx - box.x();
				grabY = my - box.y();
				return true;
			}
		}
		if (Ui.inside(mx, my, width / 2 - 104, buttonY(), 100, 20)) {
			Config.INSTANCE.hudPositions.clear();
			return true;
		}
		if (Ui.inside(mx, my, width / 2 + 4, buttonY(), 100, 20)) {
			onClose();
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging == null) return false;
		Hud.move(dragging, event.x() - grabX, event.y() - grabY, width, height);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = null;
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		Config.save();
		Minecraft.getInstance().gui.setScreen(parent);
	}
}
