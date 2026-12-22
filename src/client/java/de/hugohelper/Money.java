package de.hugohelper;

import java.util.Locale;
import java.util.OptionalDouble;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Liest Betraege ($329.307 / 100,000 / 1.5M) und zeigt sie in ganzen Dollar an. */
public final class Money {
	private Money() {}

	private static final Pattern GROUPED = Pattern.compile("[1-9]\\d{0,2}([.,]\\d{3})+");

	public static OptionalDouble parse(String raw) {
		String s = raw.trim().replace("$", "").replace(" ", "").toLowerCase(Locale.ROOT);
		if (s.isEmpty()) return OptionalDouble.empty();
		double factor = switch (s.charAt(s.length() - 1)) {
			case 'k' -> 1e3;
			case 'm' -> 1e6;
			case 'b' -> 1e9;
			case 't' -> 1e12;
			default -> 1;
		};
		if (factor != 1) s = s.substring(0, s.length() - 1);
		// Satzzeichen am Ende gehoert zum Satz, nicht zur Zahl.
		s = s.replaceAll("[.,]+$", "");

		int comma = s.lastIndexOf(',');
		int dot = s.lastIndexOf('.');
		if (factor == 1 && GROUPED.matcher(s).matches() && (comma < 0 || dot < 0)) {
			s = s.replace(".", "").replace(",", "");
		} else if (comma > dot) {
			s = s.replace(".", "").replace(',', '.');
		} else {
			s = s.replace(",", "");
		}
		try {
			return OptionalDouble.of(Double.parseDouble(s) * factor);
		} catch (NumberFormatException e) {
			return OptionalDouble.empty();
		}
	}

	/** Erste Gruppe des Musters in der Zeile als Betrag. */
	public static OptionalDouble find(Pattern pattern, String line) {
		Matcher m = pattern.matcher(line);
		return m.find() && m.groupCount() >= 1 ? parse(m.group(1)) : OptionalDouble.empty();
	}

	public static String format(double v) {
		long cents = Math.round(v * 100);
		return cents % 100 == 0
				? String.format(Locale.GERMANY, "$%,d", cents / 100)
				: String.format(Locale.GERMANY, "$%,.2f", cents / 100.0);
	}
}
