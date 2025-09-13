package me.semx11.autotip.stats;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import me.semx11.autotip.Autotip;
import me.semx11.autotip.config.GlobalSettings;
import me.semx11.autotip.core.MigrationManager;
import me.semx11.autotip.util.FileUtil;

public class StatsDaily extends Stats {
   private static final Pattern TIPS_PATTERN = Pattern.compile("^(?<sent>\\d+)(:(?<received>\\d+))?$");
   private static final Pattern GAME_PATTERN = Pattern.compile("^(?<game>[\\w\\s]+):(?<sent>\\d+)(:(?<received>\\d+))?$");
   protected LocalDate date;

   public StatsDaily(Autotip autotip) {
      super(autotip);
   }

   public StatsDaily(Autotip autotip, LocalDate date) {
      super(autotip);
      this.date = date;
   }

   public LocalDate getDate() {
      return this.date;
   }

   public String getDateString() {
      return DATE_FORMATTER.format(this.date);
   }

   public File getFile() {
      return this.autotip.getFileUtil().getStatsFile(this.date);
   }

   public StatsDaily merge(Stats that) {
      if (!(that instanceof StatsDaily)) {
         throw new IllegalArgumentException("Cannot merge with StatsDaily");
      } else {
         StatsDaily stats = (StatsDaily)that;
         if (!this.date.isEqual(stats.date)) {
            throw new IllegalArgumentException("Dates do not match!");
         } else {
            super.merge(that);
            return this;
         }
      }
   }

   public void save() {
      this.autotip.getStatsManager().save(this);
   }

   public void migrate() {
      FileUtil fileUtil = this.autotip.getFileUtil();
      File file = fileUtil.getLegacyStatsFile(this.date);
      if (file.exists()) {
         MigrationManager.LegacyState state = this.autotip.getMigrationManager().getLegacyState(this.date);

         try {
            List<String> lines = Files.readAllLines(file.toPath());
            if (lines.size() < 2) {
               fileUtil.delete(file);
               return;
            }

            Matcher tipMatcher = TIPS_PATTERN.matcher(lines.get(0));
            if (tipMatcher.matches()) {
               this.tipsSent = Integer.parseInt(tipMatcher.group("sent"));
               if (tipMatcher.group("received") != null) {
                  this.tipsReceived = Integer.parseInt(tipMatcher.group("received"));
               }
            }

            if (state == MigrationManager.LegacyState.BACKTRACK) {
               this.tipsReceived /= 2;
            }

            this.xpSent = this.tipsSent * 50;
            this.xpReceived = (state == MigrationManager.LegacyState.BEFORE ? 30 : 60) * this.tipsReceived;
            this.gameStatistics = lines.stream().skip(2L).filter(s -> GAME_PATTERN.matcher(s).matches()).collect(Collectors.toMap(s -> s.split(":")[0], s -> {
               String[] split = s.split(":");
               int sent = Integer.parseInt(split[1]);
               int received = split.length > 2 ? Integer.parseInt(split[2]) : 0;
               return new Coins(sent, received);
            }));

            for (GlobalSettings.GameGroup group : this.autotip.getGlobalSettings() != null
               ? this.autotip.getGlobalSettings().getGameGroups()
               : Collections.<GlobalSettings.GameGroup>emptyList()) {
               if (this.gameStatistics.containsKey(group.getName())) {
                  Coins coins = this.gameStatistics.get(group.getName());

                  for (String game : group.getGames()) {
                     this.addCoins(game, coins);
                  }
               }
            }

            for (GlobalSettings.GameAlias alias : this.autotip.getGlobalSettings() != null
               ? this.autotip.getGlobalSettings().getGameAliases()
               : Collections.<GlobalSettings.GameAlias>emptyList()) {
               for (String aliasAlias : alias.getAliases()) {
                  if (this.gameStatistics.containsKey(aliasAlias)) {
                     Coins coins = this.gameStatistics.get(aliasAlias);

                     for (String aliasGame : alias.getGames()) {
                        this.addCoins(aliasGame, coins);
                     }
                  }
               }
            }

            fileUtil.delete(file);
            Autotip.LOGGER.info("Migrated legacy stats file " + file.getName());
            this.save();
         } catch (IOException var15) {
            Autotip.LOGGER.error("Could not read file " + file.getName(), var15);
            this.save();
         }
      }
   }
}
