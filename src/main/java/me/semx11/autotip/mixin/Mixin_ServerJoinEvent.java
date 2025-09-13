package me.semx11.autotip.mixin;

import me.semx11.autotip.Autotip;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.S01PacketJoinGame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({NetHandlerPlayClient.class})
public class Mixin_ServerJoinEvent {
   @Shadow
   private Minecraft gameController;

   @Inject(
      method = {"handleJoinGame"},
      at = {@At("RETURN")}
   )
   private void onJoinGame(S01PacketJoinGame packetIn, CallbackInfo ci) {
      ServerData serverData = this.gameController.getCurrentServerData();
      if (serverData != null) {
         Autotip.getAutotip().getEventClientConnection().playerLoggedIn(serverData);
      }
   }
}
