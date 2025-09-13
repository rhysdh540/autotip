package me.semx11.autotip.chat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public class LocaleHolder {
   private static final Pattern SPLIT_PATTERN = Pattern.compile("\\.");
   private final Map<String, String> cache = new ConcurrentHashMap<>();
   private final Locale locale;
   private final JsonObject root;

   public LocaleHolder(Locale locale, JsonObject root) {
      this.locale = locale;
      this.root = root;
   }

   public Locale getLocale() {
      return this.locale;
   }

   public JsonObject getRoot() {
      return this.root;
   }

   public String getKey(String key) {
      if (this.cache.containsKey(key)) {
         return this.cache.get(key);
      } else {
         String value = "<" + key + ">";

         try {
            value = this.resolveKey(key);
         } catch (IllegalArgumentException var4) {
         }

         this.cache.put(key, value);
         return value;
      }
   }

   private String resolveKey(String key) {
      JsonObject obj = this.root;

      for (String path : SPLIT_PATTERN.split(key)) {
         if (!obj.has(path)) {
            throw new IllegalArgumentException("Invalid key: " + key);
         }

         JsonElement value = obj.get(path);
         if (!value.isJsonObject()) {
            return value.getAsString();
         }

         obj = value.getAsJsonObject();
      }

      if (!obj.isJsonPrimitive()) {
         throw new IllegalArgumentException("Incomplete key: " + key);
      } else {
         return obj.getAsString();
      }
   }
}
