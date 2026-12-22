package de.hugohelper;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

import java.util.function.Consumer;

/** Schnittstellen, die sich zwischen den Minecraft-Versionen unterscheiden; Fassung fuer 26.3. */
final class Compat {
	private Compat() {}

	static void hud(Identifier id, Consumer<GuiGraphicsExtractor> draw) {
		HudElementRegistry.addLast(id, (g, delta) -> draw.accept(g));
	}

	static void overlay(Screen screen, Consumer<GuiGraphicsExtractor> draw) {
		ScreenEvents.afterForeground(screen).register((s, g, mouseX, mouseY, delta) -> draw.accept(g));
	}
}
