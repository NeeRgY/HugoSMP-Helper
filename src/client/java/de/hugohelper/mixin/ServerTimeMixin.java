package de.hugohelper.mixin;

import de.hugohelper.ServerStats;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ServerTimeMixin {
	// TAIL laeuft nur einmal, auf dem Spiel-Thread.
	@Inject(method = "handleSetTime", at = @At("TAIL"))
	private void hugohelper$time(ClientboundSetTimePacket packet, CallbackInfo ci) {
		ServerStats.onServerTime(packet.gameTime());
	}
}
