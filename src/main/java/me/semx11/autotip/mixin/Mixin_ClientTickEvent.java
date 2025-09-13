package me.semx11.autotip.mixin;

import me.semx11.autotip.Autotip;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Minecraft.class})
public class Mixin_ClientTickEvent {
   @Inject(
      method = {"runTick"},
      at = {@At("RETURN")}
   )
   private void runTick(CallbackInfo ci) {
      Autotip.getAutotip().getEventClientTick().onClientTick();
   }
}
