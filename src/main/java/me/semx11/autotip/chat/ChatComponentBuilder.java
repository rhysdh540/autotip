package me.semx11.autotip.chat;

import cc.polyfrost.oneconfig.libs.universal.wrappers.message.UTextComponent;
import me.semx11.autotip.util.StringUtil;

import net.minecraft.client.Minecraft;
import net.minecraft.event.ClickEvent.Action;

public class ChatComponentBuilder {
   private static final String PREFIX = "&6A&eT &8> &7";
   private String text;
   private String hoverText;
   private String url;

   private ChatComponentBuilder(boolean prefix, String text, Object... params) {
      this.text = StringUtil.params((prefix ? "&6A&eT &8> &7" : "") + text, params);
   }

   public static ChatComponentBuilder of(String text, Object... params) {
      return new ChatComponentBuilder(true, text, params);
   }

   public static ChatComponentBuilder of(boolean prefix, String text, Object... params) {
      return new ChatComponentBuilder(prefix, text, params);
   }

   public ChatComponentBuilder setUrl(String url, Object... params) {
      this.url = StringUtil.params(url, false, params);
      return this;
   }

   public ChatComponentBuilder setHover(String hoverText, Object... params) {
      this.hoverText = StringUtil.params(hoverText, params);
      return this;
   }

   public void send() {
      UTextComponent textComponent = new UTextComponent(StringUtil.params(this.text));
      if (this.url != null) {
         textComponent.setClick(Action.OPEN_URL, this.url);
      }

      if (this.hoverText != null) {
         textComponent.setHover(net.minecraft.event.HoverEvent.Action.SHOW_TEXT, new UTextComponent(StringUtil.format(this.hoverText)));
      }

      Minecraft.getMinecraft().thePlayer.addChatMessage(textComponent);
   }
}
