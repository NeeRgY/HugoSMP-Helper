package de.hugohelper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

/** Kontostand aus der Seitenleiste, Verdienst pro Stunde, Spielzeit und Stoppuhr. */
public final class Hud {
	private Hud() {}

	private static long sessionStart = System.currentTimeMillis();
	private static OptionalDouble startBalance = OptionalDouble.empty();
	private static long startBalanceTime;
	private static OptionalDouble balance = OptionalDouble.empty();
	private static long stopwatchStart;
	private static long stopwatchStopped;
	private static int ticks;

	public static void reset() {
		sessionStart = System.currentTimeMillis();
		startBalance = OptionalDouble.empty();
		balance = OptionalDouble.empty();
	}

	public static boolean stopwatchRunning() {
		return stopwatchStart != 0 && stopwatchStopped == 0;
	}

	public static void resetStopwatch() {
		stopwatchStart = 0;
		stopwatchStopped = 0;
	}

	public static void toggleStopwatch() {
		long now = System.currentTimeMillis();
		if (stopwatchStart != 0 && stopwatchStopped == 0) {
			stopwatchStopped = now;
		} else {
			stopwatchStart = now;
			stopwatchStopped = 0;
		}
	}

	public static List<String> sidebar() {
		List<String> lines = new ArrayList<>();
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return lines;
		Scoreboard board = mc.level.getScoreboard();
		Objective objective = board.getDisplayObjective(DisplaySlot.SIDEBAR);
		if (objective == null) return lines;
		lines.add(HugoHelper.plain(objective.getDisplayName()));
		for (PlayerScoreEntry entry : board.listPlayerScores(objective)) {
			PlayerTeam team = board.getPlayersTeam(entry.owner());
			lines.add(HugoHelper.plain(PlayerTeam.formatNameForTeam(team, entry.ownerName())));
		}
		return lines;
	}

	public static void tick() {
		if (++ticks % 20 != 0 || !HugoHelper.active()) return;
		for (String line : sidebar()) {
			OptionalDouble v = Money.find(Config.pattern(Config.INSTANCE.balancePattern), line);
			if (v.isPresent()) {
				balance = v;
				if (startBalance.isEmpty()) {
					startBalance = v;
					startBalanceTime = System.currentTimeMillis();
				}
				return;
			}
		}
	}

	private static String time(long millis) {
		long s = millis / 1000;
		return String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
	}

	public enum Element {
		MONEY, PER_HOUR, SESSION, STOPWATCH, FPS, CLOCK, AUTOSELL, TPS, PING;

		boolean enabled() {
			Config c = Config.INSTANCE;
			return switch (this) {
				case MONEY -> c.hudMoney;
				case PER_HOUR -> c.hudPerHour;
				case SESSION -> c.hudSessionTime;
				case STOPWATCH -> c.hudStopwatch;
				case FPS -> c.hudFps;
				case CLOCK -> c.hudClock;
				case AUTOSELL -> c.hudAutoSell;
				case TPS -> c.hudTps;
				case PING -> c.hudPing;
			};
		}
	}

	public record Box(String text, int x, int y, int w, int h, float scale) {}

	/** Text eines Elements; null = gerade nichts anzuzeigen. Im Editor gibt es immer ein Beispiel. */
	static String text(Element element, boolean editor) {
		long now = System.currentTimeMillis();
		return switch (element) {
			case MONEY -> balance.isPresent() ? "Geld: " + Money.format(balance.getAsDouble())
					: editor ? "Geld: " + Money.format(1_250_000) : null;
			case PER_HOUR -> {
				if (balance.isPresent() && startBalance.isPresent() && now - startBalanceTime > 60_000) {
					double perHour = (balance.getAsDouble() - startBalance.getAsDouble()) * 3_600_000 / (now - startBalanceTime);
					yield "Pro Stunde: " + Money.format(perHour);
				}
				yield editor ? "Pro Stunde: " + Money.format(250_000) : null;
			}
			case SESSION -> "Spielzeit: " + time(now - sessionStart);
			case STOPWATCH -> stopwatchStart != 0 ? "Stoppuhr: " + time((stopwatchStopped != 0 ? stopwatchStopped : now) - stopwatchStart)
					: editor ? "Stoppuhr: 0:00:00" : null;
			case AUTOSELL -> AutoSell.hudText(editor);
			case TPS -> ServerStats.tpsText();
			case PING -> ServerStats.pingText();
			case FPS -> "FPS: " + Minecraft.getInstance().getFps();
			case CLOCK -> "Uhrzeit: " + java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
		};
	}

	/** Positionen sind als Anteil des freien Platzes gespeichert und passen so zu jeder Fenstergroesse. */
	static Box box(Element element, String text, int screenW, int screenH) {
		float scale = (float) Config.INSTANCE.hudScale;
		int w = (int) Math.ceil((Minecraft.getInstance().font.width(text) + 8) * scale);
		int h = (int) Math.ceil(15 * scale);
		double[] pos = Config.INSTANCE.hudPositions.get(element.name());
		int x = pos == null ? 4 : (int) Math.round(pos[0] * (screenW - w));
		int y = pos == null ? 4 + element.ordinal() * (h + 2) : (int) Math.round(pos[1] * (screenH - h));
		return new Box(text, x, y, w, h, scale);
	}

	static void move(Element element, double x, double y, int screenW, int screenH) {
		Box box = box(element, text(element, true), screenW, screenH);
		double freeW = Math.max(1, screenW - box.w());
		double freeH = Math.max(1, screenH - box.h());
		Config.INSTANCE.hudPositions.put(element.name(),
				new double[] {Math.clamp(x / freeW, 0, 1), Math.clamp(y / freeH, 0, 1)});
	}

	static void drawBox(GuiGraphicsExtractor g, Box box) {
		Config c = Config.INSTANCE;
		var font = Minecraft.getInstance().font;
		int w = font.width(box.text()) + 8;
		g.pose().pushMatrix();
		g.pose().translate(box.x(), box.y());
		g.pose().scale(box.scale(), box.scale());
		if (c.hudBackground) {
			int alpha = (int) Math.round(Math.clamp(c.hudOpacity, 0, 1) * 255);
			Ui.round(g, 0, 0, w, 15, alpha << 24 | c.hudBackgroundColor);
		}
		if (c.hudBorder) g.outline(0, 0, w, 15, 0xFF000000 | c.hudBorderColor);
		g.text(font, box.text(), 4, 4, 0xFF000000 | c.hudTextColor);
		g.pose().popMatrix();
	}

	public static void draw(GuiGraphicsExtractor g) {
		if (!Config.INSTANCE.hud || !HugoHelper.active()) return;
		if (Minecraft.getInstance().gui.screen() instanceof HudEditorScreen) return;
		for (Element element : Element.values()) {
			if (!element.enabled()) continue;
			String text = text(element, false);
			if (text != null) drawBox(g, box(element, text, g.guiWidth(), g.guiHeight()));
		}
	}
}
