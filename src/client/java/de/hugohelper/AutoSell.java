package de.hugohelper;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Verkauft in festen Abstaenden ausgewaehlte Items aus dem eigenen Inventar ueber /sell oder /order.
 * Greift auf keine Kisten zu (Serverregel). Idee nach "Hugo SMP Auto-Sell" von Padawan985 (MIT).
 */
public final class AutoSell {
	private AutoSell() {}

	private enum State {
		WAITING, SEND, WAIT_SELL, FILL, CONFIRM_SELL, CLOSE_SELL,
		WAIT_ORDERS, WAIT_DELIVERY, WAIT_CONFIRM, CLOSE_ORDER
	}

	/** Sekunden, die eine erwartete Reaktion des Servers hoechstens dauern darf. */
	private static final int TIMEOUT_TICKS = 100;

	private static boolean active;
	private static State state = State.WAITING;
	private static int countdown;
	private static int pause;
	private static int waited;
	private static final ArrayDeque<Integer> clicks = new ArrayDeque<>();
	private static final Set<Item> selling = new LinkedHashSet<>();
	private static final ArrayDeque<Item> orderQueue = new ArrayDeque<>();
	private static final Set<Integer> protectedSlots = new HashSet<>();
	private static Item orderItem;
	private static int orderPage;
	private static String lastPage;
	private static final int MAX_PAGES = 30;

	public static boolean isActive() {
		return active;
	}

	public static String hudText(boolean editor) {
		if (!active) return editor ? "Autosell: 4:59" : null;
		if (state != State.WAITING) return "Autosell: läuft";
		int s = countdown / 20;
		return String.format("Autosell: %d:%02d", s / 60, s % 60);
	}

	/** Taste bzw. Knopf: an- oder ausschalten. */
	public static void toggle() {
		if (active) {
			stop("Autosell gestoppt.");
			return;
		}
		if (Minecraft.getInstance().player == null) return;
		if (!HugoHelper.active()) {
			say("Autosell läuft nur auf HugoSMP.", true);
			return;
		}
		Config c = Config.INSTANCE;
		if (!c.autoSellEverything && c.autoSellItems.isEmpty()) {
			say("Die Verkaufsliste ist leer. Menü (H) > Autosell > Verkaufsliste.", true);
			return;
		}
		active = true;
		state = State.WAITING;
		countdown = 40;
		say("Autosell an.", false);
	}

	public static String itemId(Item item) {
		return BuiltInRegistries.ITEM.getKey(item).toString();
	}

	public static void stop(String reason) {
		if (!active) return;
		active = false;
		state = State.WAITING;
		clicks.clear();
		if (reason != null) say(reason, true);
	}

	private static void say(String text, boolean important) {
		var player = Minecraft.getInstance().player;
		if (player != null && (important || Config.INSTANCE.autoSellMessages)) {
			player.sendSystemMessage(Component.literal("[HugoSMP Helper] " + text).withStyle(ChatFormatting.GOLD));
		}
	}

	private static void go(State next) {
		state = next;
		waited = 0;
		pause = Math.max(2, Config.INSTANCE.autoSellDelay);
	}

	private static void finish(String message) {
		say(message, false);
		state = State.WAITING;
		countdown = Config.INSTANCE.autoSellInterval * 20;
		clicks.clear();
	}

	private static AbstractContainerMenu menu() {
		return Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?> s ? s.getMenu() : null;
	}

	private static void close() {
		if (menu() != null) Minecraft.getInstance().player.closeContainer();
	}

	private static void click(AbstractContainerMenu menu, int slot, ContainerInput type) {
		Minecraft mc = Minecraft.getInstance();
		mc.gameMode.handleContainerInput(menu.containerId, slot, 0, type, mc.player);
	}

	private static int find(AbstractContainerMenu menu, Predicate<ItemStack> test) {
		for (int i = 0; i < menu.slots.size(); i++) {
			Slot slot = menu.slots.get(i);
			if (!(slot.container instanceof Inventory) && test.test(slot.getItem())) return i;
		}
		return -1;
	}

	private static boolean named(ItemStack stack, String... parts) {
		if (stack.isEmpty()) return false;
		String name = HugoHelper.plain(stack.getHoverName()).toLowerCase(Locale.ROOT);
		for (String part : parts) {
			if (name.contains(part)) return true;
		}
		return false;
	}

	/** Wartet auf eine Reaktion des Servers; bricht den Durchlauf nach einigen Sekunden ab. */
	private static void waitOr(String problem) {
		if (++waited > TIMEOUT_TICKS) {
			close();
			finish(problem);
		}
	}

	public static void tick() {
		if (!active) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || !HugoHelper.active()) {
			stop(null);
			return;
		}
		if (!mc.player.isAlive()) {
			stop("Autosell gestoppt: du bist gestorben.");
			return;
		}
		if (state == State.WAITING) {
			// Erst starten, wenn kein Fenster offen ist.
			if (countdown > 0) countdown--;
			else if (mc.gui.screen() == null) begin(mc);
			return;
		}
		if (pause > 0) {
			pause--;
			return;
		}
		AbstractContainerMenu menu = menu();
		switch (state) {
			case SEND -> send(mc);
			case WAIT_SELL -> {
				if (menu == null) waitOr("Das /sell-Fenster kam nicht.");
				// Niemals Items in ein Fenster mit Angeboten legen.
				else if (find(menu, s -> Values.unitPrice(s).isPresent()) >= 0) {
					close();
					stop("Autosell gestoppt: unerwartetes Fenster nach /sell.");
				} else {
					collectSellSlots(menu);
					go(State.FILL);
				}
			}
			case FILL -> {
				if (menu == null) finish("Fenster geschlossen, Durchlauf abgebrochen.");
				else if (clicks.isEmpty()) go(State.CONFIRM_SELL);
				else {
					click(menu, clicks.poll(), ContainerInput.QUICK_MOVE);
					pause = Math.max(2, Config.INSTANCE.autoSellDelay);
				}
			}
			case CONFIRM_SELL -> {
				if (menu != null) {
					int button = find(menu, s -> named(s, "bestätig", "verkauf", "confirm"));
					// Ohne Knopf verkauft der Server beim Schliessen.
					if (button >= 0) click(menu, button, ContainerInput.PICKUP);
				}
				go(State.CLOSE_SELL);
				pause = 10;
			}
			case CLOSE_SELL -> {
				close();
				finish("Verkauf abgeschlossen.");
			}
			case WAIT_ORDERS -> {
				int best = -1;
				double price = 0;
				if (menu != null) {
					for (int i = 0; i < menu.slots.size(); i++) {
						Slot slot = menu.slots.get(i);
						ItemStack s = slot.getItem();
						if (slot.container instanceof Inventory || !s.is(orderItem) || !Market.comparable(s) || !Market.isOrder(s)) continue;
						double p = Values.unitPrice(s).orElse(0);
						if (p > price) {
							price = p;
							best = i;
						}
					}
				}
				// Noch nichts da oder die neue Seite ist noch nicht geladen.
				String page = menu == null ? "" : pageSignature(menu);
				if (best < 0 && !page.isEmpty() && !page.equals(lastPage) && orderPage < MAX_PAGES) {
					int next = nextPageButton(menu);
					if (next >= 0) {
						lastPage = page;
						orderPage++;
						click(menu, next, ContainerInput.PICKUP);
						waited = 0;
						pause = Math.max(10, Config.INSTANCE.autoSellDelay);
						return;
					}
				}
				if (best >= 0) {
					say("Beste Order: " + Money.format(price) + " pro Stück", false);
					click(menu, best, ContainerInput.PICKUP);
					go(State.WAIT_DELIVERY);
				} else if (++waited > (orderPage > 0 ? 30 : TIMEOUT_TICKS)) {
					close();
					say("Keine passende Order gefunden.", false);
					go(State.SEND);
				}
			}
			case WAIT_DELIVERY -> {
				int button = menu == null ? -1 : find(menu, s -> named(s, "ganzes inventar liefern"));
				if (button >= 0) {
					click(menu, button, ContainerInput.PICKUP);
					go(State.WAIT_CONFIRM);
				} else waitOr("Knopf \"Ganzes Inventar liefern\" nicht gefunden.");
			}
			case WAIT_CONFIRM -> {
				int button = menu == null ? -1 : find(menu, s -> named(s, "bestätig"));
				if (button >= 0) {
					click(menu, button, ContainerInput.PICKUP);
					go(State.CLOSE_ORDER);
					pause = 10;
				} else waitOr("Bestätigen-Knopf nicht gefunden.");
			}
			case CLOSE_ORDER -> {
				close();
				go(State.SEND);
				pause = 20;
			}
			default -> {}
		}
	}

	/** Sammelt die verkaeuflichen Sorten im Inventar und startet den Durchlauf. */
	private static void begin(Minecraft mc) {
		Config c = Config.INSTANCE;
		selling.clear();
		protectedSlots.clear();
		if (c.autoSellProtectHotbar) {
			for (int i = 0; i < 9; i++) protectedSlots.add(i);
		}
		Inventory inventory = mc.player.getInventory();
		for (int i = 0; i < 36; i++) {
			ItemStack stack = inventory.getItem(i);
			if (stack.isEmpty() || protectedSlots.contains(i) || !Market.comparable(stack)) continue;
			if (c.autoSellEverything || c.autoSellItems.contains(itemId(stack.getItem()))) selling.add(stack.getItem());
		}
		if (selling.isEmpty()) {
			finish("Nichts zu verkaufen.");
			return;
		}
		orderQueue.clear();
		orderQueue.addAll(selling);
		go(State.SEND);
	}

	private static void send(Minecraft mc) {
		if (mc.gui.screen() != null) {
			waitOr("Ein anderes Fenster war offen.");
			return;
		}
		if (!Config.INSTANCE.autoSellOrderMode) {
			mc.player.connection.sendCommand("sell");
			go(State.WAIT_SELL);
			return;
		}
		Inventory inventory = mc.player.getInventory();
		while (!orderQueue.isEmpty()) {
			Item item = orderQueue.poll();
			boolean present = false;
			boolean inHotbar = false;
			for (int i = 0; i < 36; i++) {
				if (!inventory.getItem(i).is(item)) continue;
				if (protectedSlots.contains(i)) inHotbar = true;
				else present = true;
			}
			// "Ganzes Inventar liefern" wuerde auch die geschuetzte Hotbar mitnehmen.
			if (!present || inHotbar) continue;
			orderItem = item;
			mc.player.connection.sendCommand("order " + BuiltInRegistries.ITEM.getKey(item).getPath());
			orderPage = 0;
			lastPage = null;
			go(State.WAIT_ORDERS);
			return;
		}
		finish("Bestellungen abgeschlossen.");
	}

	/** Kennzeichnet den Inhalt einer Seite; leer, solange keine Angebote zu sehen sind. */
	private static String pageSignature(AbstractContainerMenu menu) {
		StringBuilder out = new StringBuilder();
		for (Slot slot : menu.slots) {
			if (!(slot.container instanceof Inventory) && Market.isOrder(slot.getItem())) {
				out.append(Values.lore(slot.getItem())).append(HugoHelper.plain(slot.getItem().getHoverName()));
			}
		}
		return out.toString();
	}

	/** Der Knopf zur naechsten Seite: am Namen, sonst der rechte Pfeil in der untersten Reihe. */
	private static int nextPageButton(AbstractContainerMenu menu) {
		int top = menu.slots.size() - 36;
		int arrow = -1;
		for (int i = Math.max(0, top - 9); i < top; i++) {
			ItemStack stack = menu.slots.get(i).getItem();
			if (stack.isEmpty() || Market.isOrder(stack) || named(stack, "zurück", "vorherig", "previous", "letzte")) continue;
			if (named(stack, "nächste", "weiter", "next")) return i;
			if (stack.is(Items.ARROW) || stack.is(Items.SPECTRAL_ARROW) || stack.is(Items.TIPPED_ARROW)) arrow = i;
		}
		// Ein einzelner Pfeil links unten ist der Weg zurueck.
		return arrow >= 0 && arrow % 9 >= 4 ? arrow : -1;
	}

	private static void collectSellSlots(AbstractContainerMenu menu) {
		clicks.clear();
		for (int i = 0; i < menu.slots.size(); i++) {
			Slot slot = menu.slots.get(i);
			ItemStack stack = slot.getItem();
			if (!(slot.container instanceof Inventory) || stack.isEmpty() || !Market.comparable(stack)) continue;
			int index = slot.getContainerSlot();
			if (index >= 36 || protectedSlots.contains(index)) continue;
			if (!selling.contains(stack.getItem())) continue;
			clicks.add(i);
		}
	}
}
