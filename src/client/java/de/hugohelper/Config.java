package de.hugohelper;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public final class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("hugohelper.json");
	private static final Map<String, Pattern> CACHE = new java.util.HashMap<>();

	public static Config INSTANCE = new Config();

	public boolean onlyOnHugoSmp = true;

	public boolean tooltipValue = true;
	public boolean containerValue = true;
	/** true: der Wert in der Item-Beschreibung gilt fuer den ganzen Stapel. */
	public boolean loreValueIsPerStack = true;

	public boolean hud = false;
	public boolean hudMoney = false;
	public boolean hudPerHour = false;
	public boolean hudSessionTime = false;
	public boolean hudStopwatch = false;
	public boolean hudFps = false;
	public boolean hudClock = false;
	public boolean hudTps = false;
	public boolean hudPing = false;
	public Map<String, double[]> hudPositions = new LinkedHashMap<>();
	public boolean hudBackground = true;
	public int hudBackgroundColor = 0x000000;
	public double hudOpacity = 0.5;
	public boolean hudBorder = false;
	public int hudBorderColor = 0xFFB020;
	public int hudTextColor = 0xFFFFFF;
	public double hudScale = 1.0;

	public boolean ahHelper = true;

	public boolean hidePlayerChat = false;
	public boolean hidePrivate = false;
	public boolean hideClan = false;
	public boolean hideTpa = false;
	public boolean hideRtp = false;
	public boolean hideAds = false;
	public boolean hideGiveaways = false;
	public boolean hideInfo = false;

	// Suchmuster (Regex). Gruppe 1 = Betrag. Anpassbar in config/hugohelper.json.
	public String worthPattern = "(?i)(?:wert|worth|verkaufswert)\\D*?([\\d.,]+\\s?[kmbt]?)(?![a-z])";
	public String pricePattern = "(?i)(?:preis|price)\\D*?([\\d.,]+\\s?[kmbt]?)(?![a-z])";
	public String balancePattern = "(?i)(?:geld|money|kontostand|guthaben|balance|\\$)\\D*?([\\d.,]+\\s?[kmbt]?)(?![a-z])";
	public String privatePattern = "(?i)^(\\[?(msg|pn|dm)\\]?\\b|.{0,40}(->|→) ?(dir|mir|du)\\b)";
	public String clanPattern = "(?i)^\\[?clan(-?chat)?\\]? ?[|»:>]";

	/** Vom Server gelesene Verkaufswerte pro Stueck. */
	public Map<String, Double> learnedValues = new LinkedHashMap<>();
	/** Guenstigster gesehener Angebotspreis pro Stueck: {Preis, Zeitpunkt}. */
	public Map<String, double[]> auctionPrices = new LinkedHashMap<>();

	/** Hoechste gesehene Order pro Stueck: {Preis, Zeitpunkt}. */
	public Map<String, double[]> orderPrices = new LinkedHashMap<>();

	public boolean containerAuction = true;
	public boolean containerOrder = true;

	/** Item-IDs, die Autosell verkaufen darf. */
	public java.util.List<String> autoSellItems = new java.util.ArrayList<>();
	public boolean autoSellEverything = false;
	public int autoSellInterval = 300;
	public int autoSellDelay = 4;
	public boolean autoSellOrderMode = false;
	public boolean autoSellProtectHotbar = true;
	public boolean autoSellMessages = true;
	public boolean hudAutoSell = false;

	public boolean payGuard = true;
	public double payLimit = 100_000;
	public boolean buyGuard = true;
	public double buyLimit = 100_000;
	/** 0 = aus, sonst ab dem Wievielfachen des guenstigsten Angebots nachgefragt wird. */
	public int overpriceFactor = 3;

	public boolean orderHelper = true;
	public int auctionColor = 0xFFB020;
	public int orderColor = 0xFF55FF;
	/** 0 = Flaeche und Rahmen, 1 = nur Rahmen, 2 = nur Flaeche. */
	public int auctionStyle = 0;
	public int orderStyle = 0;

	/** Eigene Preisliste pro Item, z. B. "minecraft:diamond": 100 */
	public Map<String, Double> prices = new LinkedHashMap<>();

	public static Pattern pattern(String regex) {
		return CACHE.computeIfAbsent(regex, r -> {
			try {
				return Pattern.compile(r);
			} catch (PatternSyntaxException e) {
				HugoHelper.LOG.warn("Ungueltiges Muster in der Konfiguration: {}", r);
				return Pattern.compile("(?!)");
			}
		});
	}

	public static void load() {
		if (!Files.exists(FILE)) {
			save();
			return;
		}
		try {
			Config c = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), Config.class);
			if (c != null) {
				if (c.prices == null) c.prices = new LinkedHashMap<>();
				if (c.hudPositions == null) c.hudPositions = new LinkedHashMap<>();
				if (c.learnedValues == null) c.learnedValues = new LinkedHashMap<>();
				if (c.auctionPrices == null) c.auctionPrices = new LinkedHashMap<>();
				if (c.orderPrices == null) c.orderPrices = new LinkedHashMap<>();
				if (c.autoSellItems == null) c.autoSellItems = new java.util.ArrayList<>();
				INSTANCE = c;
			}
		} catch (IOException | RuntimeException e) {
			HugoHelper.LOG.warn("Konfiguration konnte nicht gelesen werden, Standardwerte werden genutzt", e);
		}
	}

	public static void save() {
		try {
			Files.writeString(FILE, GSON.toJson(INSTANCE), StandardCharsets.UTF_8);
		} catch (IOException e) {
			HugoHelper.LOG.warn("Konfiguration konnte nicht gespeichert werden", e);
		}
	}
}
