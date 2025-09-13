package me.semx11.autotip.core;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import me.semx11.autotip.Autotip;
import me.semx11.autotip.config.Config;
import me.semx11.autotip.stats.StatsDaily;
import me.semx11.autotip.util.FileUtil;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;

public class MigrationManager {
   private static final DateTimeFormatter OLD_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
   private final Autotip autotip;
   private final FileUtil fileUtil;
   private final Config config;
   private final File upgradeDateFile;
   private final LocalDate xpChangeDate;

   public MigrationManager(Autotip autotip) {
      this.autotip = autotip;
      this.fileUtil = autotip.getFileUtil();
      this.config = autotip.getConfig();
      this.upgradeDateFile = this.fileUtil.getFile("upgrade-date.at");
      this.xpChangeDate = autotip.getGlobalSettings() != null ? autotip.getGlobalSettings().getXpChangeDate() : LocalDate.of(2016, 11, 29);
   }

   public void migrateLegacyFiles() {
      if (this.fileUtil.exists("options.at")) {
         this.config.migrate();
      }

      if (this.fileUtil.exists("tipped.at")) {
         this.fileUtil.delete("tipped.at");
      }

      this.migrateStats();
      if (this.fileUtil.exists("upgrade-date.at")) {
         this.fileUtil.delete("upgrade-date.at");
      }
   }

   private void migrateStats() {
      try {
         Files.walk(this.fileUtil.getStatsDir(), 1)
            .filter(path -> !path.toFile().isDirectory())
            .map(path -> FilenameUtils.removeExtension(path.getFileName().toString()))
            .map(filename -> {
               try {
                  return Optional.of(LocalDate.parse(filename, OLD_FORMAT));
               } catch (DateTimeParseException var2x) {
                  return Optional.empty();
               }
            })
            .filter(Optional::isPresent)
            .map(Optional::get)
            .forEach(date -> new StatsDaily(this.autotip, (LocalDate)date).migrate());
      } catch (IOException var2) {
         Autotip.LOGGER.error("Could not migrate stats files", var2);
      }
   }

   public LegacyState getLegacyState(LocalDate date) {
      if (date.isBefore(this.xpChangeDate)) {
         return LegacyState.BEFORE;
      } else {
         return date.isBefore(this.getUpgradeDate()) ? LegacyState.BACKTRACK : LegacyState.AFTER;
      }
   }

   private LocalDate getUpgradeDate() {
      if (!this.upgradeDateFile.exists()) {
         return this.xpChangeDate;
      } else {
         try {
            String date = FileUtils.readFileToString(this.upgradeDateFile, StandardCharsets.UTF_8);
            return LocalDate.parse(date, OLD_FORMAT);
         } catch (DateTimeParseException | NullPointerException | IOException var2) {
            return this.xpChangeDate;
         }
      }
   }

   public static enum LegacyState {
      BEFORE,
      BACKTRACK,
      AFTER;
   }
}
