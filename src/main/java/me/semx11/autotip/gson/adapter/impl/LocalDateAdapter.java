package me.semx11.autotip.gson.adapter.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.time.LocalDate;
import me.semx11.autotip.gson.adapter.TypeAdapter;

public class LocalDateAdapter implements TypeAdapter<LocalDate> {
   public LocalDate deserialize(JsonElement json) {
      JsonObject obj = json.getAsJsonObject();
      return LocalDate.of(obj.get("year").getAsInt(), obj.get("month").getAsInt(), obj.get("day").getAsInt());
   }

   public JsonElement serialize(LocalDate src) {
      JsonObject obj = new JsonObject();
      obj.add("year", new JsonPrimitive(src.getYear()));
      obj.add("month", new JsonPrimitive(src.getMonthValue()));
      obj.add("day", new JsonPrimitive(src.getDayOfMonth()));
      return obj;
   }
}
