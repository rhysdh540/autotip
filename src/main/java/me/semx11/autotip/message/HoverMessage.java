package me.semx11.autotip.message;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import me.semx11.autotip.gson.exclusion.Exclude;

public class HoverMessage extends Message {
   @Exclude
   private final Map<String, HoverMessageMatcher> hoverMessageCache = new ConcurrentHashMap<>();
   private StatsType statsType;

   public HoverMessage() {
   }

   public HoverMessage(Pattern pattern, StatsType statsType) {
      super(pattern);
      this.statsType = statsType;
   }

   public HoverMessageMatcher getMatcherFor(String input) {
      if (this.hoverMessageCache.containsKey(input)) {
         return this.hoverMessageCache.get(input);
      } else {
         HoverMessageMatcher matcher = new HoverMessageMatcher(this.pattern, input, this.statsType);
         this.hoverMessageCache.put(input, matcher);
         return matcher;
      }
   }
}
