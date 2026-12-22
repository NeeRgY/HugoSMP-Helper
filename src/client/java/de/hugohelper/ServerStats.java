package de.hugohelper;

import net.minecraft.client.Minecraft;

import java.util.Locale;

/** TPS (geschaetzt aus den Zeitpaketen des Servers) und Ping. */
public final class ServerStats {
	private ServerStats() {}

	private static long lastGameTime = -1;
	private static long lastReceived;
	private static double tps = -1;

	public static void onServerTime(long gameTime) {
		long now = System.nanoTime();
		long ticks = gameTime - lastGameTime;
		double seconds = (now - lastReceived) / 1e9;
		// Spruenge (Weltwechsel) und doppelte Pakete nicht werten.
		if (lastGameTime >= 0 && ticks > 0 && ticks <= 200 && seconds > 0.2) {
			double value = Math.min(20, ticks / seconds);
			tps = tps < 0 ? value : tps * 0.8 + value * 0.2;
		}
		lastGameTime = gameTime;
		lastReceived = now;
	}

	static void reset() {
		lastGameTime = -1;
		tps = -1;
	}

	static String tpsText() {
		return "TPS: " + (tps < 0 ? "--" : String.format(Locale.GERMANY, "%.1f", tps));
	}

	static String pingText() {
		var mc = Minecraft.getInstance();
		var connection = mc.getConnection();
		var info = connection == null || mc.player == null ? null : connection.getPlayerInfo(mc.player.getUUID());
		return "Ping: " + (info == null || info.getLatency() <= 0 ? "--" : info.getLatency()) + " ms";
	}
}
