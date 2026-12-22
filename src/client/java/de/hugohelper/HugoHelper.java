package de.hugohelper;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;

public final class HugoHelper implements ClientModInitializer {
	public static final Logger LOG = LoggerFactory.getLogger("HugoHelper");

	static KeyMapping autoSellKey;
	static KeyMapping timerKey;

	/** Name der tatsaechlich belegten Taste, passend zum Tastaturlayout. */
	static String keyName(KeyMapping key) {
		return key == null ? "?" : key.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
	}

	public static String plain(Component component) {
		return component.getString().replaceAll("§.", "");
	}

	public static boolean active() {
		if (!Config.INSTANCE.onlyOnHugoSmp) return true;
		ServerData server = Minecraft.getInstance().getCurrentServer();
		if (server == null) return false;
		String host = server.ip.toLowerCase(Locale.ROOT).split(":")[0];
		return host.equals("hugosmp.net") || host.endsWith(".hugosmp.net");
	}

	@Override
	public void onInitializeClient() {
		Config.load();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("hugohelper", "main"));
		KeyMapping menu = key("menu", InputConstants.KEY_H, category);
		KeyMapping stopwatch = key("timer", InputConstants.KEY_U, category);
		KeyMapping autoSell = key("autosell", InputConstants.KEY_Y, category);
		autoSellKey = autoSell;
		timerKey = stopwatch;

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (menu.consumeClick()) mc.gui.setScreen(new SettingsScreen(mc.gui.screen()));
			while (stopwatch.consumeClick()) Hud.toggleStopwatch();
			Hud.tick();
			Market.tick();
			while (autoSell.consumeClick()) AutoSell.toggle();
			AutoSell.tick();
		});

		ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> {
			Hud.reset();
			ServerStats.reset();
			AutoSell.stop(null);
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> AutoSell.stop(null));

		Compat.hud(Identifier.fromNamespaceAndPath("hugohelper", "hud"), Hud::draw);

		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?> container)) return;
			Compat.overlay(screen, g -> ContainerOverlay.draw(container, g));
			int[] age = {0};
			ScreenEvents.afterTick(screen).register(s -> {
				if (++age[0] % 5 != 0 || !active()) return;
				Market.remember(container);
			});
		});

		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			if (!active()) return;
			Config c = Config.INSTANCE;
			if (c.tooltipValue) {
				boolean shown = lines.stream().anyMatch(l -> plain(l).startsWith("Wert:"));
				Values.stackValue(stack).ifPresent(v -> {
					String each = Money.format(v / stack.getCount()) + " pro Stück";
					String text = null;
					if (!shown) text = "Wert: " + Money.format(v) + (stack.getCount() > 1 ? " (" + each + ")" : "");
					else if (stack.getCount() > 1) text = each;
					if (text != null) lines.add(Component.literal(text).withStyle(ChatFormatting.GREEN));
				});
			}
			lines.addAll(Market.tooltip(stack));
			if (c.ahHelper && stack.getCount() > 1) {
				Values.unitPrice(stack).ifPresent(v -> lines.add(
						Component.literal("Preis pro Stück: " + Money.format(v)).withStyle(ChatFormatting.AQUA)));
			}
		});

		ClientSendMessageEvents.ALLOW_COMMAND.register(Guard::allowCommand);

		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) ->
				overlay || !active() || !ChatFilter.hide(plain(message)));
		ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, time) ->
				!active() || !ChatFilter.hide(plain(message)));
	}

	private static KeyMapping key(String name, int code, KeyMapping.Category category) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.hugohelper." + name, code, category));
	}
}
