package me.semx11.autotip.mixin;

import me.semx11.autotip.Autotip;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {Minecraft.class},
   priority = 2000
)
public class Mixin_Init {
   @Inject(
      method = {"startGame"},
      at = {@At("HEAD")}
   )
   private void init(CallbackInfo ci) {
      Autotip.getAutotip().preInit();
      Autotip.getAutotip().init();
   }
}
