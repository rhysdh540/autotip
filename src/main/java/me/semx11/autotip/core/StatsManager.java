package me.semx11.autotip.core;

import com.google.gson.JsonSyntaxException;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import me.semx11.autotip.Autotip;
import me.semx11.autotip.stats.Stats;
import me.semx11.autotip.stats.StatsDaily;
import me.semx11.autotip.stats.StatsRange;
import me.semx11.autotip.util.FileUtil;
import org.apache.commons.io.FileUtils;

public class StatsManager {
   private final Autotip autotip;
   private final FileUtil fileUtil;
   private final Map<LocalDate, StatsDaily> cache = new ConcurrentHashMap<>();
   private LocalDate lastDate;
   private AtomicInteger ticks;

   public StatsManager(Autotip autotip) {
      this.autotip = autotip;
      this.fileUtil = autotip.getFileUtil();
      this.lastDate = LocalDate.now();
      this.ticks = new AtomicInteger(-1);
   }

   public synchronized StatsDaily getToday() {
      return this.getToday(false);
   }

   private synchronized StatsDaily getToday(boolean readOnly) {
      LocalDate now = LocalDate.now();
      if (!this.lastDate.isEqual(now)) {
         this.save(this.get(this.lastDate));
         this.lastDate = now;
      }

      if (!readOnly) {
         this.ticks.set(140);
      }

      return this.get(this.lastDate);
   }

   public StatsDaily get() {
      return this.getToday(true);
   }

   public StatsDaily get(LocalDate date) {
      if (this.cache.containsKey(date)) {
         return this.cache.get(date);
      } else {
         StatsDaily stats = this.load(new StatsDaily(this.autotip, date));
         this.cache.put(date, stats);
         return stats;
      }
   }

   public StatsRange getRange(LocalDate start, LocalDate end) {
      if (start.isBefore(this.fileUtil.getFirstDate())) {
         start = this.fileUtil.getFirstDate();
      }

      if (end.isAfter(LocalDate.now())) {
         end = LocalDate.now();
      }

      StatsRange range = new StatsRange(this.autotip, start, end);
      Stream.<LocalDate>iterate(start, date -> date.plusDays(1L)).limit(ChronoUnit.DAYS.between(start, end) + 1L).forEach(date -> range.merge(this.get(date)));
      return range;
   }

   public StatsRange getAll() {
      return this.getRange(this.fileUtil.getFirstDate(), LocalDate.now());
   }

   public void save(StatsDaily stats) {
      this.cache.put(stats.getDate(), stats);
      File file = stats.getFile();

      try {
         String json = this.autotip.getGson().toJson(stats);
         FileUtils.writeStringToFile(file, json, StandardCharsets.UTF_8);
         Autotip.LOGGER.info("Saved " + stats.getFile().getName());
      } catch (IOException var4) {
         Autotip.LOGGER.error("Could not write to " + file, var4);
      }
   }

   private StatsDaily load(StatsDaily stats) {
      File file = stats.getFile();

      try {
         String json = FileUtils.readFileToString(file);
         return stats.merge((Stats)this.autotip.getGson().fromJson(json, StatsDaily.class));
      } catch (FileNotFoundException var4) {
         return stats;
      } catch (IllegalArgumentException | JsonSyntaxException var5) {
         Autotip.LOGGER.warn(file.getName() + " has invalid contents, resetting...");
      } catch (IOException var6) {
         Autotip.LOGGER.error("Could not read " + file.getName() + "!", var6);
      }

      this.save(stats);
      return stats;
   }

   public void saveCycle() {
      if (this.ticks.get() > 0) {
         this.ticks.decrementAndGet();
      } else {
         if (this.ticks.get() == 0) {
            this.save(this.get(this.lastDate));
            this.ticks.decrementAndGet();
         }
      }
   }
}
