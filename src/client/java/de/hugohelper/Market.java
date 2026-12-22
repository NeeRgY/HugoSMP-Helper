package de.hugohelper;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/** Merkt sich Werte und Preise, die der Spieler selbst gesehen hat. Sendet keine Befehle. */
public final class Market {
	private Market() {}

	private static final long FRESH = 10 * 60_000;
	private static boolean dirty;
	private static int ticks;

	/** Order-Angebote tragen "Preis pro Stück", Auktionen "Verkäufer". */
	static boolean isOrder(ItemStack stack) {
		return Values.lore(stack).stream().anyMatch(l -> l.startsWith("Preis pro Stück:"));
	}

	static boolean isAuction(ItemStack stack) {
		return Values.lore(stack).stream().anyMatch(l -> l.startsWith("Verkäufer:"));
	}

	/** Verzauberte, beschaedigte oder gefuellte Items sind nicht mit normalen vergleichbar. */
	static boolean comparable(ItemStack stack) {
		return !stack.isEnchanted() && !stack.isDamaged() && !stack.has(DataComponents.CONTAINER);
	}

	static void learn(String id, double unit) {
		Double old = Config.INSTANCE.learnedValues.put(id, unit);
		if (old == null || old != unit) dirty = true;
	}

	static void remember(AbstractContainerScreen<?> screen) {
		remember(screen.getMenu().slots.stream().filter(slot -> !(slot.container instanceof Inventory)).map(Slot::getItem).toList());
	}

	static void remember(List<ItemStack> offers) {
		Map<String, Double> cheapest = new HashMap<>();
		Map<String, Double> highest = new HashMap<>();
		for (ItemStack stack : offers) {
			if (!comparable(stack)) continue;
			OptionalDouble price = Values.unitPrice(stack);
			if (price.isEmpty()) continue;
			String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
			if (isOrder(stack)) highest.merge(id, price.getAsDouble(), Math::max);
			else if (isAuction(stack)) cheapest.merge(id, price.getAsDouble(), Math::min);
		}
		cheapest.forEach((id, price) -> store(Config.INSTANCE.auctionPrices, id, price, true));
		highest.forEach((id, price) -> store(Config.INSTANCE.orderPrices, id, price, false));
	}

	/** Eine spaetere Seite soll einen frischen, besseren Preis nicht ueberschreiben. */
	private static void store(Map<String, double[]> prices, String id, double price, boolean lowerIsBetter) {
		long now = System.currentTimeMillis();
		double[] old = prices.get(id);
		if (old == null || (lowerIsBetter ? price <= old[0] : price >= old[0]) || now - old[1] > FRESH) {
			prices.put(id, new double[] {price, now});
			dirty = true;
		}
	}

	/** Gesehener AH- bzw. Order-Preis des ganzen Stapels. */
	static OptionalDouble stackPrice(ItemStack stack, boolean order) {
		if (stack.isEmpty() || !comparable(stack)) return OptionalDouble.empty();
		Map<String, double[]> prices = order ? Config.INSTANCE.orderPrices : Config.INSTANCE.auctionPrices;
		double[] seen = prices.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
		return seen == null ? OptionalDouble.empty() : OptionalDouble.of(seen[0] * stack.getCount());
	}

	static List<Component> tooltip(ItemStack stack) {
		List<Component> lines = new ArrayList<>();
		if (stack.isEmpty() || !comparable(stack)) return lines;
		String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		Config c = Config.INSTANCE;
		if (c.ahHelper) line(lines, "AH ab: ", c.auctionPrices.get(id), c.auctionColor);
		if (c.orderHelper) line(lines, "Order bis: ", c.orderPrices.get(id), c.orderColor);
		return lines;
	}

	private static void line(List<Component> lines, String label, double[] seen, int color) {
		if (seen == null) return;
		long minutes = (long) ((System.currentTimeMillis() - seen[1]) / 60_000);
		String age = minutes < 60 ? minutes + " Min" : minutes < 1440 ? minutes / 60 + " Std" : minutes / 1440 + " Tg";
		lines.add(Component.literal(label + Money.format(seen[0]) + " pro Stück (vor " + age + ")").withColor(color));
	}

	static void tick() {
		if (++ticks % 200 == 0 && dirty) {
			dirty = false;
			Config.save();
		}
	}
}
