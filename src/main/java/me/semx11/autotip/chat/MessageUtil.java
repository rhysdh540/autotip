package me.semx11.autotip.chat;

import com.google.common.collect.Queues;
import gg.essential.api.EssentialAPI;
import gg.essential.universal.UChat;
import gg.essential.universal.wrappers.message.UTextComponent;
import java.util.Queue;
import me.semx11.autotip.Autotip;
import me.semx11.autotip.util.StringUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.event.ClickEvent.Action;

public class MessageUtil {
   private static final String PREFIX = "&6A&eT &8> &7";
   private final Autotip autotip;
   private final Queue<String> chatQueue = Queues.newConcurrentLinkedQueue();
   private final Queue<String> cmdQueue = Queues.newConcurrentLinkedQueue();

   public MessageUtil(Autotip autotip) {
      this.autotip = autotip;
   }

   public ChatComponentBuilder getBuilder(String text, Object... params) {
      return this.getBuilder(true, text, params);
   }

   public ChatComponentBuilder getBuilder(boolean prefix, String text, Object... params) {
      return ChatComponentBuilder.of(prefix, text, params);
   }

   public KeyHelper getKeyHelper(String rootKey) {
      return new KeyHelper(this, rootKey);
   }

   public void sendKey(String key, Object... params) {
      this.send(this.getKey(key), params);
   }

   public String getKey(String key) {
      return this.autotip.getLocaleHolder().getKey(key);
   }

   public void send(String msg, Object... params) {
      this.sendRaw("&6A&eT &8> &7" + msg, params);
   }

   public void send(String msg, String url, String hoverText, Object... params) {
      EssentialAPI.getMinecraftUtil()
         .sendMessage(
            new UTextComponent(StringUtil.params("&6A&eT &8> &7" + msg, params))
               .setClick(Action.OPEN_URL, url)
               .setHover(net.minecraft.event.HoverEvent.Action.SHOW_TEXT, StringUtil.format(hoverText))
         );
   }

   public void separator() {
      this.sendRaw("&6&m&l----------------------------------");
   }

   public void sendRaw(String msg, Object... params) {
      msg = StringUtil.params(msg, params);
      if (this.isPlayerLoaded()) {
         this.flushQueues();
         UChat.chat(msg);
      } else {
         this.chatQueue.add(msg);
         Autotip.LOGGER.info("Queued chat message: " + msg);
      }
   }

   public void sendCommand(String command) {
      if (this.isPlayerLoaded()) {
         this.flushQueues();
         UChat.say(command);
      } else {
         this.cmdQueue.add(command);
         Autotip.LOGGER.info("Queued command: " + command);
      }
   }

   public void flushQueues() {
      if (this.isPlayerLoaded()) {
         while (!this.chatQueue.isEmpty()) {
            this.sendRaw(this.chatQueue.poll());
         }

         while (!this.cmdQueue.isEmpty()) {
            this.sendCommand(this.cmdQueue.poll());
         }
      }
   }

   public void clearQueues() {
      this.chatQueue.clear();
      this.cmdQueue.clear();
   }

   private boolean isPlayerLoaded() {
      Minecraft minecraft = this.autotip.getMinecraft();
      return minecraft != null && minecraft.field_71439_g != null;
   }
}
