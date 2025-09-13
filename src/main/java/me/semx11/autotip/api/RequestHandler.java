package me.semx11.autotip.api;

import com.google.gson.ExclusionStrategy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import me.semx11.autotip.Autotip;
import me.semx11.autotip.api.reply.Reply;
import me.semx11.autotip.api.request.Request;
import me.semx11.autotip.gson.adapter.impl.LocalDateAdapter;
import me.semx11.autotip.gson.adapter.impl.LocaleAdapter;
import me.semx11.autotip.gson.adapter.impl.PatternAdapter;
import me.semx11.autotip.gson.adapter.impl.SessionKeyAdapter;
import me.semx11.autotip.gson.adapter.impl.VersionAdapter;
import me.semx11.autotip.gson.exclusion.AnnotationExclusionStrategy;
import me.semx11.autotip.util.Version;
import org.apache.commons.io.IOUtils;

public class RequestHandler {
   private static final Gson GSON = new GsonBuilder()
      .registerTypeAdapter(Locale.class, new LocaleAdapter())
      .registerTypeAdapter(Pattern.class, new PatternAdapter())
      .registerTypeAdapter(SessionKey.class, new SessionKeyAdapter())
      .registerTypeAdapter(Version.class, new VersionAdapter())
      .registerTypeAdapter(LocalDate.class, new LocalDateAdapter())
      .setExclusionStrategies(new ExclusionStrategy[]{new AnnotationExclusionStrategy()})
      .create();
   private static Autotip autotip;

   public static void setAutotip(Autotip autotip) {
      RequestHandler.autotip = autotip;
   }

   public static Optional<Reply> getReply(Request request, URI uri) {
      String json = null;

      try {
         HttpURLConnection conn = (HttpURLConnection)uri.toURL().openConnection();
         conn.setRequestProperty("User-Agent", "Autotip v" + autotip.getVersion());
         InputStream input;
         if (conn.getResponseCode() < 400) {
            input = conn.getInputStream();
         } else {
            input = conn.getErrorStream();
         }

         json = IOUtils.toString(input, StandardCharsets.UTF_8);
         Autotip.LOGGER.debug(request.getType() + " JSON: " + json);
         Reply reply = (Reply)GSON.fromJson(json, request.getType().getReplyClass());
         return Optional.ofNullable(reply);
      } catch (JsonParseException | IOException var6) {
         Autotip.LOGGER.info(request.getType() + " JSON: " + json);
         return Optional.empty();
      }
   }
}
