package me.semx11.autotip.message;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import me.semx11.autotip.chat.MessageOption;
import me.semx11.autotip.gson.exclusion.Exclude;

public class Message {
   @Exclude
   private final Map<String, MessageMatcher> messageCache = new ConcurrentHashMap<>();
   protected Pattern pattern;
   private MessageOption hideFor;

   public Message() {
   }

   public Message(Pattern pattern) {
      this(pattern, MessageOption.HIDDEN);
   }

   public Message(Pattern pattern, MessageOption hideFor) {
      this.pattern = pattern;
      this.hideFor = hideFor;
   }

   public Pattern getPattern() {
      return this.pattern;
   }

   public MessageMatcher getMatcherFor(String input) {
      if (this.messageCache.containsKey(input)) {
         return this.messageCache.get(input);
      } else {
         MessageMatcher matcher = new MessageMatcher(this.pattern, input);
         this.messageCache.put(input, matcher);
         return matcher;
      }
   }

   public boolean shouldHide(MessageOption option) {
      return this.hideFor.compareTo(option) <= 0;
   }
}
