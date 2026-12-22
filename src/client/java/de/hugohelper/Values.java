package de.hugohelper;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.regex.Pattern;

/** Werte und Preise aus Item-Beschreibungen bzw. der eigenen Preisliste. */
public final class Values {
	private Values() {}

	public static List<String> lore(ItemStack stack) {
		List<String> out = new ArrayList<>();
		ItemLore lore = stack.get(DataComponents.LORE);
		if (lore != null) {
			for (Component line : lore.lines()) out.add(HugoHelper.plain(line));
		}
		return out;
	}

	private static OptionalDouble fromLore(ItemStack stack, Pattern pattern) {
		for (String line : lore(stack)) {
			OptionalDouble v = Money.find(pattern, line);
			if (v.isPresent()) return v;
		}
		return OptionalDouble.empty();
	}

	/** Verkaufswert des ganzen Stapels. */
	public static OptionalDouble stackValue(ItemStack stack) {
		if (stack.isEmpty()) return OptionalDouble.empty();
		Config c = Config.INSTANCE;
		OptionalDouble v = fromLore(stack, Config.pattern(c.worthPattern));
		String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		if (v.isPresent()) {
			double total = c.loreValueIsPerStack ? v.getAsDouble() : v.getAsDouble() * stack.getCount();
			if (Market.comparable(stack)) Market.learn(id, total / stack.getCount());
			return OptionalDouble.of(total);
		}
		Double own = c.prices.get(id);
		if (own == null && Market.comparable(stack)) own = c.learnedValues.get(id);
		return own == null ? OptionalDouble.empty() : OptionalDouble.of(own * stack.getCount());
	}

	/** Angebotspreis pro Stueck (Auktionshaus und Order). */
	public static OptionalDouble unitPrice(ItemStack stack) {
		if (stack.isEmpty()) return OptionalDouble.empty();
		Pattern pattern = Config.pattern(Config.INSTANCE.pricePattern);
		for (String line : lore(stack)) {
			OptionalDouble v = Money.find(pattern, line);
			if (v.isEmpty()) continue;
			// "Preis pro Stueck" ist schon ein Einzelpreis.
			boolean single = line.matches("(?i).*(pro |je |st(ü|ue)ck|/item).*");
			return single ? v : OptionalDouble.of(v.getAsDouble() / stack.getCount());
		}
		return OptionalDouble.empty();
	}
}
