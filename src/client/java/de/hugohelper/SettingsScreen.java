package de.hugohelper;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Eigenes Einstellungsmenue: Reiter links, Zeilen mit Schaltern, Reglern und Farbfeldern. */
public final class SettingsScreen extends HelperScreen {
	private enum Tab {
		VALUES("Werte"), HUD("HUD"), DESIGN("HUD-Design"), TIMER("Stoppuhr"), AH("Auktionshaus"), CHAT("Chatfilter"), GUARD("Schutz"), SELL("Autosell"), CREDITS("Credits");
		final String label;
		Tab(String label) { this.label = label; }
	}

	private static final int W = 312;
	private static final int H = 232;
	private static final int SIDE = 88;
	private static final int ROW_W = W - SIDE - 16;
	// Projektseiten fuer den Credits-Tab.
	private static final String MODRINTH_URL = "https://modrinth.com/project/hugosmp-helper";
	private static final String GITHUB_URL = "https://github.com/NeeRgY/HugoSMP-Helper";
	private static final String VERSION = FabricLoader.getInstance().getModContainer("hugohelper")
			.map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?");
	private static final double[] AMOUNTS = {1_000, 5_000, 10_000, 25_000, 50_000, 100_000, 250_000, 500_000,
			1_000_000, 2_500_000, 5_000_000, 10_000_000, 25_000_000, 50_000_000, 100_000_000};
	private static final int[] MARKS = {0x55FF55, 0xFFB020, 0x55FFFF, 0x5590FF, 0xFF5555, 0xFF55FF, 0xFFFFFF};
	private static final String[] STYLES = {"Fläche + Rahmen", "Nur Rahmen", "Nur Fläche"};
	private static final int[] INTERVALS = {10, 30, 60, 120, 180, 300, 600, 900, 1200, 1800, 3600};
	private static final int[] BACKGROUNDS = {0x000000, 0x1B1B2A, 0x0F2A4A, 0x0F3D2E, 0x4A1520, 0x3B1D5A, 0xFFFFFF};
	private static final int[] COLORS = {0xFFFFFF, 0xFFB020, 0x55FF55, 0x55FFFF, 0xFF6B6B, 0xD08CFF, 0x101018};

	private interface Row {
		void draw(GuiGraphicsExtractor g, int x, int y, int mx, int my);
		void click(double mx, int x);
		default void drag(double mx, int x) {}
	}

	private static Tab tab = Tab.VALUES;
	private final Screen parent;
	private final List<Row> rows = new ArrayList<>();
	private Row dragging;
	private boolean editList;

	public SettingsScreen(Screen parent) {
		super(Component.literal("HugoSMP Helper"));
		this.parent = parent;
	}

	private int left() { return (width - W) / 2; }
	private int top() { return (height - H) / 2; }
	private int rowX() { return left() + SIDE + 8; }
	private int rowY(int i) { return top() + 30 + i * 23; }

	@Override
	protected void init() {
		Config c = Config.INSTANCE;
		rows.clear();
		switch (tab) {
			case VALUES -> {
				toggle("Wert im Tooltip", () -> c.tooltipValue, v -> c.tooltipValue = v);
				toggle("Gesamtwert in Kisten", () -> c.containerValue, v -> c.containerValue = v);
				toggle("AH-Summe in Kisten", () -> c.containerAuction, v -> c.containerAuction = v);
				toggle("Order-Summe in Kisten", () -> c.containerOrder, v -> c.containerOrder = v);
				toggle("Server-Wert gilt pro Stapel", () -> c.loreValueIsPerStack, v -> c.loreValueIsPerStack = v);
				toggle("Nur auf HugoSMP aktiv", () -> c.onlyOnHugoSmp, v -> c.onlyOnHugoSmp = v);
			}
			case HUD -> {
				pair("HUD anzeigen", () -> c.hud, v -> c.hud = v, "Geld", () -> c.hudMoney, v -> { c.hudMoney = v; c.hud |= v; });
				pair("Pro Stunde", () -> c.hudPerHour, v -> { c.hudPerHour = v; c.hud |= v; }, "Spielzeit", () -> c.hudSessionTime, v -> { c.hudSessionTime = v; c.hud |= v; });
				pair("Stoppuhr", () -> c.hudStopwatch, v -> { c.hudStopwatch = v; c.hud |= v; }, "Uhrzeit", () -> c.hudClock, v -> { c.hudClock = v; c.hud |= v; });
				pair("FPS", () -> c.hudFps, v -> { c.hudFps = v; c.hud |= v; }, "TPS", () -> c.hudTps, v -> { c.hudTps = v; c.hud |= v; });
				pair("Ping", () -> c.hudPing, v -> { c.hudPing = v; c.hud |= v; }, "Autosell", () -> c.hudAutoSell, v -> { c.hudAutoSell = v; c.hud |= v; });
				button("Positionen mit der Maus ändern", () -> Minecraft.getInstance().gui.setScreen(new HudEditorScreen(this)));
			}
			case DESIGN -> {
				toggle("Hintergrund", () -> c.hudBackground, v -> c.hudBackground = v);
				colors("Farbe", BACKGROUNDS, () -> c.hudBackgroundColor, v -> c.hudBackgroundColor = v);
				slider("Deckkraft", 0.1, 1, () -> c.hudOpacity, v -> c.hudOpacity = v);
				toggle("Rahmen", () -> c.hudBorder, v -> c.hudBorder = v);
				colors("Rahmenfarbe", COLORS, () -> c.hudBorderColor, v -> c.hudBorderColor = v);
				colors("Textfarbe", COLORS, () -> c.hudTextColor, v -> c.hudTextColor = v);
				slider("Größe", 0.5, 2, () -> c.hudScale, v -> c.hudScale = v);
			}
			case TIMER -> {
				button((Hud.stopwatchRunning() ? "Stoppuhr anhalten" : "Stoppuhr starten") + "  (Taste " + HugoHelper.keyName(HugoHelper.timerKey) + ")", () -> {
					Hud.toggleStopwatch();
					init();
				});
				button("Zurücksetzen", () -> {
					Hud.resetStopwatch();
					init();
				});
			}
			case AH -> {
				toggle("Günstigstes im AH markieren", () -> c.ahHelper, v -> c.ahHelper = v);
				colors("AH-Farbe", MARKS, () -> c.auctionColor, v -> c.auctionColor = v);
				choice("AH-Design", () -> STYLES[Math.floorMod(c.auctionStyle, 3)], () -> c.auctionStyle = (c.auctionStyle + 1) % 3);
				toggle("Höchste Order markieren", () -> c.orderHelper, v -> c.orderHelper = v);
				colors("Order-Farbe", MARKS, () -> c.orderColor, v -> c.orderColor = v);
				choice("Order-Design", () -> STYLES[Math.floorMod(c.orderStyle, 3)], () -> c.orderStyle = (c.orderStyle + 1) % 3);
				preview();
			}
			case GUARD -> {
				toggle("Pay-Schutz", () -> c.payGuard, v -> c.payGuard = v);
				amount("Nachfragen ab", () -> c.payLimit, v -> c.payLimit = v);
				toggle("Kauf-Schutz (Auktionen)", () -> c.buyGuard, v -> c.buyGuard = v);
				amount("Nachfragen ab", () -> c.buyLimit, v -> c.buyLimit = v);
				choice("Überteuert ab", () -> c.overpriceFactor == 0 ? "aus" : c.overpriceFactor + "-fach", () -> {
					c.overpriceFactor = switch (c.overpriceFactor) {
						case 0 -> 2;
						case 2 -> 3;
						case 3 -> 5;
						case 5 -> 10;
						default -> 0;
					};
				});
				info("Bestätigen", "2. Versuch");
			}
			case SELL -> {
				if (editList) {
					sellList(c);
					break;
				}
				button((AutoSell.isActive() ? "Autosell stoppen" : "Autosell starten") + "  (Taste " + HugoHelper.keyName(HugoHelper.autoSellKey) + ")", () -> {
					AutoSell.toggle();
					init();
				});
				choice("Verkaufen über", () -> c.autoSellOrderMode ? "/order" : "/sell", () -> c.autoSellOrderMode = !c.autoSellOrderMode);
				choice("Abstand", () -> c.autoSellInterval < 60 ? c.autoSellInterval + " Sek" : c.autoSellInterval / 60 + " Min", () -> {
					int next = 0;
					while (next < INTERVALS.length - 1 && INTERVALS[next] <= c.autoSellInterval) next++;
					c.autoSellInterval = c.autoSellInterval >= INTERVALS[INTERVALS.length - 1] ? INTERVALS[0] : INTERVALS[next];
				});
				choice("Pause je Klick", () -> c.autoSellDelay * 50 + " ms",
						() -> c.autoSellDelay = c.autoSellDelay >= 20 ? 2 : c.autoSellDelay + 2);
				button("Verkaufsliste (" + (c.autoSellEverything ? "alles" : c.autoSellItems.size() + " Sorten") + ")", () -> {
					editList = true;
					init();
				});
				toggle("Hotbar schützen", () -> c.autoSellProtectHotbar, v -> c.autoSellProtectHotbar = v);
				toggle("Meldungen im Chat", () -> c.autoSellMessages, v -> c.autoSellMessages = v);
				toggle("Countdown im HUD", () -> c.hudAutoSell, v -> { c.hudAutoSell = v; c.hud |= v; });
			}
			case CREDITS -> {
				info("Mod", "HugoSMP Helper");
				info("Version", VERSION);
				info("Von", "NeRgY");
				link("Modrinth", MODRINTH_URL);
				link("GitHub", GITHUB_URL);
				text("Fragen, Ideen oder Wünsche?");
				button("Issue auf GitHub öffnen", () -> ConfirmLinkScreen.confirmLinkNow(this, java.net.URI.create(GITHUB_URL + "/issues")));
			}
			case CHAT -> {
				toggle("Spielerchat ausblenden", () -> c.hidePlayerChat, v -> c.hidePlayerChat = v);
				toggle("TPA-Anfragen ausblenden", () -> c.hideTpa, v -> c.hideTpa = v);
				toggle("RTP-Suche ausblenden", () -> c.hideRtp, v -> c.hideRtp = v);
				toggle("Werbung ausblenden", () -> c.hideAds, v -> c.hideAds = v);
				toggle("Verlosungen ausblenden", () -> c.hideGiveaways, v -> c.hideGiveaways = v);
				toggle("[Info] ausblenden", () -> c.hideInfo, v -> c.hideInfo = v);
				toggle("Privatchat ausblenden", () -> c.hidePrivate, v -> c.hidePrivate = v);
				toggle("Clanchat ausblenden", () -> c.hideClan, v -> c.hideClan = v);
			}
		}
	}

	private void base(GuiGraphicsExtractor g, String name, int x, int y, int mx, int my) {
		Ui.round(g, x, y, ROW_W, 21, Ui.inside(mx, my, x, y, ROW_W, 21) ? Ui.ROW_HOVER : Ui.ROW);
		g.text(font, name, x + 8, y + 7, Ui.TEXT, false);
	}

	private void toggle(String name, BooleanSupplier get, Consumer<Boolean> set) {
		rows.add(new Row() {
			public void draw(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
				base(g, name, x, y, mx, my);
				boolean on = get.getAsBoolean();
				int sx = x + ROW_W - 30;
				Ui.round(g, sx, y + 5, 22, 11, on ? Ui.ACCENT : Ui.OFF);
				Ui.round(g, on ? sx + 12 : sx + 1, y + 6, 9, 9, 0xFFFFFFFF);
			}
			public void click(double mx, int x) { set.accept(!get.getAsBoolean()); }
		});
	}

	private void button(String name, Runnable action) {
		rows.add(new Row() {
			public void draw(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
				Ui.round(g, x, y, ROW_W, 21, Ui.inside(mx, my, x, y, ROW_W, 21) ? 0xFFFFC452 : Ui.ACCENT);
				g.text(font, name, x + (ROW_W - font.width(name)) / 2, y + 7, 0xFF141420, false);
			}
			public void click(double mx, int x) { action.run(); }
		});
	}

	private void sellList(Config c) {
		button("Item in deiner Hand hinzufügen", () -> {
			var player = Minecraft.getInstance().player;
			if (player == null || player.getMainHandItem().isEmpty()) return;
			String id = AutoSell.itemId(player.getMainHandItem().getItem());
			if (!c.autoSellItems.contains(id)) c.autoSellItems.add(id);
			init();
		});
		toggle("Alles verkaufen", () -> c.autoSellEverything, v -> c.autoSellEverything = v);
		// Die zuletzt hinzugefuegten Eintraege zuerst; ein Klick entfernt.
		int shown = Math.min(4, c.autoSellItems.size());
		for (int i = 0; i < shown; i++) {
			String id = c.autoSellItems.get(c.autoSellItems.size() - 1 - i);
			choice(id.replace("minecraft:", ""), () -> "entfernen", () -> {
				c.autoSellItems.remove(id);
				init();
			});
		}
		if (c.autoSellItems.size() > shown) info("Weitere Einträge", "+" + (c.autoSellItems.size() - shown));
		else if (shown == 0) info("Liste ist leer", "");
		button("Zurück", () -> {
			editList = false;
			init();
		});
	}

	/** Zeile, deren Wert sich per Klick weiterschaltet. */
	private void choice(String name, java.util.function.Supplier<String> value, Runnable next) {
		rows.add(new Row() {
			public void draw(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
				base(g, name, x, y, mx, my);
				String v = value.get();
				g.text(font, v, x + ROW_W - 8 - font.width(v), y + 7, Ui.ACCENT, false);
			}
			public void click(double mx, int x) { next.run(); }
		});
	}

	private void info(String name, String value) {
		choice(name, () -> value, () -> {});
	}

	private void link(String name, String url) {
		if (url.isEmpty()) info(name, "Link folgt");
		else choice(name, () -> "Öffnen", () -> ConfirmLinkScreen.confirmLinkNow(this, java.net.URI.create(url)));
	}

	/** Betrag in festen Stufen: linke Haelfte verringert, rechte erhoeht. */
	private void amount(String name, DoubleSupplier get, DoubleConsumer set) {
		rows.add(new Row() {
			public void draw(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
				base(g, name, x, y, mx, my);
				String v = "<  " + Money.format(get.getAsDouble()) + "  >";
				g.text(font, v, x + ROW_W - 8 - font.width(v), y + 7, Ui.ACCENT, false);
			}
			public void click(double mx, int x) {
				String v = "<  " + Money.format(get.getAsDouble()) + "  >";
				boolean up = mx >= x + ROW_W - 8 - font.width(v) / 2.0;
				double next = get.getAsDouble();
				if (up) {
					for (double step : AMOUNTS) {
						if (step > next) { next = step; break; }
					}
				} else {
					for (int i = AMOUNTS.length - 1; i >= 0; i--) {
						if (AMOUNTS[i] < next) { next = AMOUNTS[i]; break; }
					}
				}
				set.accept(next);
			}
		});
	}

	/** Zeigt, wie die Markierungen und Preistexte aussehen. */
	private void preview() {
		rows.add(new Row() {
			public void draw(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
				Config c = Config.INSTANCE;
				base(g, "Vorschau", x, y, -1, -1);
				sample(g, x + 66, y + 2, "AH $625", c.ahHelper, c.auctionColor, c.auctionStyle);
				sample(g, x + 132, y + 2, "$272", c.orderHelper, c.orderColor, c.orderStyle);
			}
			public void click(double mx, int x) {}
		});
	}

	private void sample(GuiGraphicsExtractor g, int x, int y, String text, boolean on, int color, int style) {
		g.fill(x, y + 1, x + 16, y + 17, 0xFF8B8B8B);
		if (Minecraft.getInstance().level != null) g.item(new ItemStack(Items.SAND), x, y + 1);
		else g.fill(x + 3, y + 4, x + 13, y + 14, 0xFFDBCB8F);
		if (on) ContainerOverlay.mark(g, x, y + 1, color, style);
		g.text(font, text, x + 20, y + 5, on ? 0xFF000000 | color : Ui.MUTED, false);
	}

	/** Zwei schmale Schalter nebeneinander. */
	private void pair(String left, BooleanSupplier getLeft, Consumer<Boolean> setLeft,
			String right, BooleanSupplier getRight, Consumer<Boolean> setRight) {
		int half = (ROW_W - 4) / 2;
		rows.add(new Row() {
			public void draw(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
				cell(g, left, getLeft.getAsBoolean(), x, y, mx, my);
				cell(g, right, getRight.getAsBoolean(), x + half + 4, y, mx, my);
			}
			private void cell(GuiGraphicsExtractor g, String name, boolean on, int x, int y, int mx, int my) {
				Ui.round(g, x, y, half, 21, Ui.inside(mx, my, x, y, half, 21) ? Ui.ROW_HOVER : Ui.ROW);
				g.text(font, name, x + 6, y + 7, Ui.TEXT, false);
				int sx = x + half - 27;
				Ui.round(g, sx, y + 5, 22, 11, on ? Ui.ACCENT : Ui.OFF);
				Ui.round(g, on ? sx + 12 : sx + 1, y + 6, 9, 9, 0xFFFFFFFF);
			}
			public void click(double mx, int x) {
				if (mx < x + half + 2) setLeft.accept(!getLeft.getAsBoolean());
				else setRight.accept(!getRight.getAsBoolean());
			}
		});
	}

	/** Zeile mit reinem Hinweistext. */
	private void text(String message) {
		rows.add(new Row() {
			public void draw(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
				g.text(font, message, x + (ROW_W - font.width(message)) / 2, y + 11, Ui.MUTED, false);
			}
			public void click(double mx, int x) {}
		});
	}

	private void slider(String name, double min, double max, DoubleSupplier get, DoubleConsumer set) {
		rows.add(new Row() {
			public void draw(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
				base(g, name, x, y, mx, my);
				int tx = x + 78;
				int filled = (int) Math.round((get.getAsDouble() - min) / (max - min) * 92);
				g.fill(tx, y + 9, tx + 92, y + 12, Ui.OFF);
				g.fill(tx, y + 9, tx + filled, y + 12, Ui.ACCENT);
				Ui.round(g, tx + filled - 3, y + 5, 6, 11, 0xFFFFFFFF);
				String value = Math.round(get.getAsDouble() * 100) + "%";
				g.text(font, value, x + ROW_W - 6 - font.width(value), y + 7, Ui.MUTED, false);
			}
			public void click(double mx, int x) { drag(mx, x); }
			public void drag(double mx, int x) {
				double t = Math.clamp((mx - x - 78) / 92, 0, 1);
				set.accept(Math.round((min + t * (max - min)) * 20) / 20.0);
			}
		});
	}

	private void colors(String name, int[] palette, IntSupplier get, IntConsumer set) {
		rows.add(new Row() {
			public void draw(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
				base(g, name, x, y, mx, my);
				for (int i = 0; i < palette.length; i++) {
					int sx = x + ROW_W - 6 - (palette.length - i) * 17;
					if (palette[i] == get.getAsInt()) Ui.round(g, sx - 1, y + 3, 15, 15, Ui.ACCENT);
					Ui.round(g, sx + 1, y + 5, 11, 11, 0xFF000000 | palette[i]);
				}
			}
			public void click(double mx, int x) {
				int i = (int) Math.floor((mx - (x + ROW_W - 6 - palette.length * 17)) / 17);
				if (i >= 0 && i < palette.length) set.accept(palette[i]);
			}
		});
	}

	@Override
	protected int dim() {
		return 0x80000000;
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, int mx, int my) {
		int x = left();
		int y = top();
		Ui.round(g, x, y, W, H, Ui.PANEL);
		g.fill(x, y + 2, x + SIDE, y + H - 2, Ui.SIDEBAR);
		g.text(font, "§lHugoSMP", x + 10, y + 7, Ui.ACCENT, false);
		g.text(font, "§lHelper", x + 10, y + 17, Ui.ACCENT, false);
		Tab[] tabs = Tab.values();
		for (int i = 0; i < tabs.length; i++) {
			int ty = y + 30 + i * 22;
			boolean selected = tabs[i] == tab;
			if (selected || Ui.inside(mx, my, x + 4, ty, SIDE - 8, 19)) Ui.round(g, x + 4, ty, SIDE - 8, 19, selected ? Ui.ROW_HOVER : Ui.ROW);
			if (selected) g.fill(x + 4, ty + 3, x + 6, ty + 16, Ui.ACCENT);
			g.text(font, tabs[i].label, x + 11, ty + 6, selected ? Ui.TEXT : Ui.MUTED, false);
		}
		g.text(font, tab.label, rowX(), y + 12, Ui.TEXT, false);
		g.text(font, "✕", x + W - 14, y + 10, Ui.inside(mx, my, x + W - 18, y + 6, 14, 14) ? Ui.ACCENT : Ui.MUTED, false);
		for (int i = 0; i < rows.size(); i++) rows.get(i).draw(g, rowX(), rowY(i), mx, my);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
		double mx = event.x();
		double my = event.y();
		if (Ui.inside(mx, my, left() + W - 18, top() + 6, 14, 14)) {
			onClose();
			return true;
		}
		for (Tab t : Tab.values()) {
			if (Ui.inside(mx, my, left() + 4, top() + 30 + t.ordinal() * 22, SIDE - 8, 19)) {
				tab = t;
				editList = false;
				init();
				return true;
			}
		}
		for (int i = 0; i < rows.size(); i++) {
			if (Ui.inside(mx, my, rowX(), rowY(i), ROW_W, 21)) {
				dragging = rows.get(i);
				dragging.click(mx, rowX());
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging == null) return false;
		dragging.drag(event.x(), rowX());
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
