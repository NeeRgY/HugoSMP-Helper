package de.hugohelper;

import net.minecraft.client.Minecraft;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ChatFilter {
	private ChatFilter() {}

	// Format laut Server-Chat: "[CLAN] PREMIUM Name: Nachricht", Clan und Rang sind optional.
	private static final Pattern PLAYER = Pattern.compile("^(?:\\[[^\\]]{1,12}\\] )?(?:[A-Z+]{2,10} )?(\\.?[A-Za-z0-9_]{3,24}): (.*)$");
	private static final Pattern TPA = Pattern.compile("(?i)\\btp(a|ahere|aauto)?\\b");
	private static final Pattern ADS = Pattern.compile("(?i)twitch|youtube|tiktok|\\blive\\b");
	private static final Pattern GIVEAWAY = Pattern.compile("(?i)\\bverlost\\b|verlosung");
	private static final Pattern RTP = Pattern.compile("sucht einen 1vs1-RTP-Gegner");

	public static boolean hide(String message) {
		Config c = Config.INSTANCE;
		String s = message.strip();
		if (c.hideRtp && RTP.matcher(s).find()) return true;
		if (c.hideInfo && s.startsWith("[Info]")) return true;
		if (c.hidePrivate && Config.pattern(c.privatePattern).matcher(s).find()) return true;
		if (c.hideClan && Config.pattern(c.clanPattern).matcher(s).find()) return true;

		Matcher m = PLAYER.matcher(s);
		if (!m.matches()) return false;
		var player = Minecraft.getInstance().player;
		if (player != null) {
			String own = player.getGameProfile().name();
			// Eigene Nachrichten und Erwaehnungen bleiben sichtbar.
			if (m.group(1).equals(own) || m.group(2).contains("@" + own)) return false;
		}
		String text = m.group(2);
		return c.hidePlayerChat
				|| c.hideTpa && TPA.matcher(text).find()
				|| c.hideAds && ADS.matcher(text).find()
				|| c.hideGiveaways && GIVEAWAY.matcher(text).find();
	}
}
