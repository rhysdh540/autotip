package me.semx11.autotip.mixin;

import me.semx11.autotip.Autotip;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Minecraft.class})
public class MixinMinecraft {
   @Inject(
      method = {"loadWorld(Lnet/minecraft/client/multiplayer/WorldClient;Ljava/lang/String;)V"},
      at = {@At("HEAD")}
   )
   private void loadWorld(WorldClient worldClient, String message, CallbackInfo ci) {
      if (worldClient == null) {
         this.fireDisconnect();
      }
   }

   @Unique
   private void fireDisconnect() {
      Autotip.getAutotip().getEventClientConnection().playerLoggedOut();
   }
}
