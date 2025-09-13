package me.semx11.autotip.util;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.UUID;
import me.semx11.autotip.Autotip;
import org.apache.commons.io.FilenameUtils;

public class FileUtil {
   private static final DateTimeFormatter OLD_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
   private Path userDir;
   private Path statsDir;
   private LocalDate firstDate;

   public FileUtil(Autotip autotip) {
      this.userDir = this.tryGetMigratedFolder(autotip);
      this.statsDir = this.getPath("stats");
   }

   private Path tryGetMigratedFolder(Autotip autotip) {
      File oldFolder = new File(autotip.getMinecraft().field_71412_D, "mods/autotip");
      File newFolder = new File(autotip.getMinecraft().field_71412_D, "config/autotip");
      if (!oldFolder.exists()) {
         return new File(newFolder, autotip.getGameProfile().getId().toString()).toPath();
      } else {
         try {
            Files.createDirectories(newFolder.toPath());
            Files.move(oldFolder.toPath(), newFolder.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return new File(newFolder, autotip.getGameProfile().getId().toString()).toPath();
         } catch (IOException var5) {
            Autotip.LOGGER.error(var5.getMessage(), var5);
            return new File(oldFolder, autotip.getGameProfile().getId().toString()).toPath();
         }
      }
   }

   public void updateCurrentUser(UUID uuid) {
      Path basePath = Paths.get(Autotip.getAutotip().getMinecraft().field_71412_D.toURI()).resolve(Paths.get("config", "autotip"));
      this.userDir = basePath.resolve(uuid.toString());
      this.statsDir = this.getPath("stats");

      try {
         this.createDirectories();
      } catch (IOException var4) {
         Autotip.LOGGER.error(var4.getMessage(), var4);
      }
   }

   public void createDirectories() throws IOException {
      if (!Files.exists(this.statsDir)) {
         Files.createDirectories(this.statsDir);
      }
   }

   public Path getUserDir() {
      return this.userDir;
   }

   public Path getStatsDir() {
      return this.statsDir;
   }

   public boolean exists(String path) {
      return Files.exists(this.getPath(path));
   }

   public void delete(String path) {
      this.delete(this.getPath(path));
   }

   public void delete(File file) {
      this.delete(file.toPath());
   }

   public void delete(Path path) {
      try {
         Files.delete(path);
      } catch (IOException var3) {
         Autotip.LOGGER.error("Could not delete file " + path);
      }
   }

   public File getLegacyStatsFile(LocalDate localDate) {
      return this.getFile(this.statsDir, localDate.format(OLD_FORMAT) + ".at");
   }

   public File getStatsFile(LocalDate localDate) {
      return this.getFile(this.statsDir, localDate.format(DateTimeFormatter.ISO_LOCAL_DATE) + ".at");
   }

   public LocalDate getFirstDate() {
      if (this.firstDate != null) {
         return this.firstDate;
      } else {
         try {
            return this.firstDate = Files.list(this.getStatsDir()).map(this::getDateFromPath).filter(Objects::nonNull).findFirst().orElseGet(LocalDate::now);
         } catch (IOException var2) {
            Autotip.LOGGER.error("Could not list files in stats dir.");
            return LocalDate.now();
         }
      }
   }

   private LocalDate getDateFromPath(Path path) {
      String name = FilenameUtils.getBaseName(path.getFileName().toString());

      try {
         return LocalDate.parse(name);
      } catch (DateTimeParseException var4) {
         return null;
      }
   }

   public File getFile(String path) {
      return this.getPath(path).toFile();
   }

   public Path getPath(String path) {
      return this.getPath(this.userDir, path);
   }

   private File getFile(Path directory, String path) {
      return this.getPath(directory, path).toFile();
   }

   private Path getPath(Path directory, String path) {
      return directory.resolve(this.separator(path));
   }

   private Path getRawPath(String path) {
      return Paths.get(this.separator(path));
   }

   private String separator(String s) {
      return s.replaceAll("///", File.separator);
   }
}
