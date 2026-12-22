package de.hugohelper;

import de.hugohelper.mixin.ContainerScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/** Zeigt Gesamtwerte an und markiert im Auktionshaus das guenstigste Angebot je Item. Klickt nichts an. */
public final class ContainerOverlay {
	private ContainerOverlay() {}

	private record Best(Slot slot, double price, int offers) {}

	/** Ein Fenster mit Angebotspreisen, egal wie sein Titel geschrieben ist. */
	private static boolean hasPrices(AbstractContainerScreen<?> screen) {
		for (Slot slot : screen.getMenu().slots) {
			if (!(slot.container instanceof Inventory) && Values.unitPrice(slot.getItem()).isPresent()) return true;
		}
		return false;
	}

	public static void draw(AbstractContainerScreen<?> screen, GuiGraphicsExtractor g) {
		if (!HugoHelper.active()) return;
		Config c = Config.INSTANCE;
		ContainerScreenAccessor pos = (ContainerScreenAccessor) screen;
		boolean auction = hasPrices(screen);

		if (auction) {
			Map<Item, Best> best = new HashMap<>();
			for (Slot slot : screen.getMenu().slots) {
				if (slot.container instanceof Inventory) continue;
				if (Market.isOrder(slot.getItem()) ? !c.orderHelper : !c.ahHelper) continue;
				OptionalDouble price = Values.unitPrice(slot.getItem());
				if (price.isEmpty()) continue;
				best.merge(slot.getItem().getItem(), new Best(slot, price.getAsDouble(), 1), (a, b) ->
						(Market.isOrder(a.slot.getItem()) ? a.price >= b.price : a.price <= b.price) ? new Best(a.slot, a.price, a.offers + b.offers)
								: new Best(b.slot, b.price, a.offers + b.offers));
			}
			for (Best b : best.values()) {
				if (b.offers < 2) continue;
				int x = pos.hugohelper$leftPos() + b.slot.x;
				int y = pos.hugohelper$topPos() + b.slot.y;
				boolean order = Market.isOrder(b.slot.getItem());
				mark(g, x, y, order ? c.orderColor : c.auctionColor, order ? c.orderStyle : c.auctionStyle);
			}
		}

		String warning = Guard.warning();
		if (warning != null) {
			var font = Minecraft.getInstance().font;
			int x = Math.max(2, (screen.width - font.width(warning)) / 2);
			g.fill(x - 4, 3, x + font.width(warning) + 4, 17, 0xE0600000);
			g.text(font, warning, x, 6, 0xFFFFFFFF);
		}

		if (!auction) {
			List<Slot> inside = new ArrayList<>();
			List<Slot> own = new ArrayList<>();
			for (Slot slot : screen.getMenu().slots) {
				(slot.container instanceof Inventory ? own : inside).add(slot);
			}
			var font = Minecraft.getInstance().font;
			int x = pos.hugohelper$leftPos();
			int y = Math.max(2, pos.hugohelper$topPos() - 22);
			total(g, "Inhalt", inside, x, y, 0xFF55FF55);
			total(g, "Inventar", own, x, y + 10, 0xFFFFFF55);
		}
	}

	static void mark(GuiGraphicsExtractor g, int x, int y, int color, int style) {
		if (style != 1) g.fill(x, y, x + 16, y + 16, 0x60000000 | color);
		if (style != 2) g.outline(x - 1, y - 1, 18, 18, 0xFF000000 | color);
	}

	/** Eine Zeile mit Verkaufswert, AH- und Order-Summe, soweit bekannt. */
	private static void total(GuiGraphicsExtractor g, String label, List<Slot> slots, int x, int y, int color) {
		Config c = Config.INSTANCE;
		double value = 0;
		double auction = 0;
		double order = 0;
		for (Slot slot : slots) {
			if (c.containerValue) value += Values.stackValue(slot.getItem()).orElse(0);
			if (c.containerAuction) auction += Market.stackPrice(slot.getItem(), false).orElse(0);
			if (c.containerOrder) order += Market.stackPrice(slot.getItem(), true).orElse(0);
		}
		var font = Minecraft.getInstance().font;
		int cx = x;
		if (value > 0 || auction > 0 || order > 0) {
			g.text(font, label + ":", cx, y, color);
			cx += font.width(label + ": ");
		}
		if (value > 0) cx = part(g, Money.format(value), cx, y, color);
		if (auction > 0) cx = part(g, "AH " + Money.format(auction), cx, y, 0xFF000000 | c.auctionColor);
		if (order > 0) part(g, "Order " + Money.format(order), cx, y, 0xFF000000 | c.orderColor);
	}

	private static int part(GuiGraphicsExtractor g, String text, int x, int y, int color) {
		var font = Minecraft.getInstance().font;
		g.text(font, text, x, y, color);
		return x + font.width(text) + 8;
	}
}
