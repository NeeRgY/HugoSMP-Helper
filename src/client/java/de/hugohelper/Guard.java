package de.hugohelper;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.OptionalDouble;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Fragt vor hohen Zahlungen und teuren Kaeufen nach: erst ein zweiter Versuch geht durch. */
public final class Guard {
	private Guard() {}

	private static final Pattern PAY = Pattern.compile("(?i)^pay\\s+(\\S+)\\s+(\\S+).*$");
	private static final long PAY_WINDOW = 15_000;
	private static final long BUY_WINDOW = 5_000;
	/** So lange zaehlt ein weiterer Klick noch nicht, damit ein Doppelklick nichts kauft. */
	private static final long BUY_DELAY = 600;

	private static String pendingPay;
	private static long pendingPayTime;
	private static String pendingBuy;
	private static long pendingBuyTime;
	private static String warning;

	/** false haelt den Befehl zurueck. */
	public static boolean allowCommand(String command) {
		Config c = Config.INSTANCE;
		if (!c.payGuard || !HugoHelper.active()) return true;
		Matcher m = PAY.matcher(command.strip());
		if (!m.matches()) return true;
		OptionalDouble amount = Money.parse(m.group(2));
		// Unlesbare Betraege sicherheitshalber auch nachfragen.
		if (amount.isPresent() && amount.getAsDouble() < c.payLimit) return true;

		long now = System.currentTimeMillis();
		if (command.equals(pendingPay) && now - pendingPayTime <= PAY_WINDOW) {
			pendingPay = null;
			return true;
		}
		pendingPay = command;
		pendingPayTime = now;
		String sum = amount.isPresent() ? Money.format(amount.getAsDouble()) : m.group(2);
		say("Pay-Schutz: Du willst " + sum + " an " + m.group(1) + " zahlen. Nicht gesendet. "
				+ "Zum Bestätigen denselben Befehl innerhalb von 15 Sekunden noch einmal senden (Pfeil-hoch).");
		return false;
	}

	/** false verschluckt den Klick auf ein Angebot im Auktionshaus. */
	public static boolean allowClick(Slot slot) {
		Config c = Config.INSTANCE;
		if (!c.buyGuard || slot == null || slot.container instanceof Inventory || !HugoHelper.active()) return true;
		ItemStack stack = slot.getItem();
		if (!Market.isAuction(stack)) return true;
		OptionalDouble unit = Values.unitPrice(stack);
		if (unit.isEmpty()) return true;
		double total = unit.getAsDouble() * stack.getCount();

		String reason = null;
		OptionalDouble cheapest = Market.stackPrice(stack, false);
		if (total >= c.buyLimit) {
			reason = "Kauf über " + Money.format(c.buyLimit);
		} else if (c.overpriceFactor > 0 && cheapest.isPresent() && total > cheapest.getAsDouble() * c.overpriceFactor) {
			reason = String.format("%.1f-mal so teuer wie das günstigste Angebot", total / cheapest.getAsDouble());
		}
		if (reason == null) return true;

		String key = slot.index + ":" + BuiltInRegistries.ITEM.getKey(stack.getItem()) + ":" + stack.getCount() + ":" + total;
		long now = System.currentTimeMillis();
		if (key.equals(pendingBuy) && now - pendingBuyTime <= BUY_WINDOW) {
			if (now - pendingBuyTime < BUY_DELAY) return false;
			pendingBuy = null;
			return true;
		}
		pendingBuy = key;
		pendingBuyTime = now;
		warning = "Kauf-Schutz: " + Money.format(total) + " (" + reason + "). Zum Kaufen noch einmal klicken.";
		say(warning);
		return false;
	}

	/** Hinweistext fuer das offene Fenster, solange die Bestaetigung laeuft. */
	static String warning() {
		return pendingBuy != null && System.currentTimeMillis() - pendingBuyTime <= BUY_WINDOW ? warning : null;
	}

	private static void say(String text) {
		var player = Minecraft.getInstance().player;
		if (player != null) player.sendSystemMessage(Component.literal("[HugoSMP Helper] " + text).withStyle(ChatFormatting.RED));
	}
}
