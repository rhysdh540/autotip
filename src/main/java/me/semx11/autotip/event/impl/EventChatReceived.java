package me.semx11.autotip.event.impl;

import cc.polyfrost.oneconfig.libs.universal.ChatColor;
import cc.polyfrost.oneconfig.libs.universal.wrappers.message.UTextComponent;
import me.semx11.autotip.Autotip;
import me.semx11.autotip.chat.MessageOption;
import me.semx11.autotip.config.Config;
import me.semx11.autotip.config.GlobalSettings;
import me.semx11.autotip.event.Event;
import me.semx11.autotip.message.Message;
import me.semx11.autotip.message.MessageMatcher;
import me.semx11.autotip.message.StatsMessage;
import me.semx11.autotip.message.StatsMessageMatcher;
import me.semx11.autotip.stats.StatsDaily;
import net.minecraft.util.IChatComponent;

public class EventChatReceived implements Event {
   private final Autotip autotip;

   public EventChatReceived(Autotip autotip) {
      this.autotip = autotip;
   }

   public boolean onChat(UTextComponent component) {
      Config config = this.autotip.getConfig();
      boolean cancel = false;
      if (!this.autotip.getSessionManager().isOnHypixel()) {
         return false;
      } else {
         String msg = getUnformattedText(component.getComponent());
         if (!config.isEnabled()) {
            return cancel;
         } else {
            GlobalSettings settings = this.autotip.getGlobalSettings();
            if (settings == null) {
               return false;
            } else {
               MessageOption option = config.getMessageOption();

               for (Message message : settings.getMessages()) {
                  MessageMatcher matcher = message.getMatcherFor(msg);
                  if (matcher.matches()) {
                     return message.shouldHide(option);
                  }
               }

               Object hoverObject = component.getHoverValue();
               if (!(hoverObject instanceof IChatComponent)) {
                  return cancel;
               } else {
                  String hover = getUnformattedText((IChatComponent)hoverObject);

                  for (StatsMessage messagex : settings.getStatsMessages()) {
                     StatsMessageMatcher matcher = messagex.getMatcherFor(msg);
                     if (matcher.matches()) {
                        StatsDaily stats = this.getStats();
                        matcher.applyStats(stats);
                        messagex.applyHoverStats(hover, stats);
                        cancel = messagex.shouldHide(option);
                     }
                  }

                  return cancel;
               }
            }
         }
      }
   }

   private StatsDaily getStats() {
      return this.autotip.getStatsManager().getToday();
   }

   private static String getUnformattedText(IChatComponent component) {
      return ChatColor.Companion.stripControlCodes(component.getUnformattedTextForChat());
   }
}
