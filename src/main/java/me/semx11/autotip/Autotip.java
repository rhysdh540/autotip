package me.semx11.autotip;

import com.google.gson.ExclusionStrategy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.authlib.GameProfile;
import gg.essential.api.EssentialAPI;
import gg.essential.api.commands.Command;
import gg.essential.universal.wrappers.UPlayer;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import me.semx11.autotip.api.RequestHandler;
import me.semx11.autotip.api.reply.impl.LocaleReply;
import me.semx11.autotip.api.reply.impl.SettingsReply;
import me.semx11.autotip.api.request.impl.LocaleRequest;
import me.semx11.autotip.api.request.impl.SettingsRequest;
import me.semx11.autotip.chat.LocaleHolder;
import me.semx11.autotip.chat.MessageUtil;
import me.semx11.autotip.command.impl.CommandAutotip;
import me.semx11.autotip.config.Config;
import me.semx11.autotip.config.GlobalSettings;
import me.semx11.autotip.core.MigrationManager;
import me.semx11.autotip.core.SessionManager;
import me.semx11.autotip.core.StatsManager;
import me.semx11.autotip.core.TaskManager;
import me.semx11.autotip.event.Event;
import me.semx11.autotip.event.impl.EventChatReceived;
import me.semx11.autotip.event.impl.EventClientConnection;
import me.semx11.autotip.event.impl.EventClientTick;
import me.semx11.autotip.gson.creator.ConfigCreator;
import me.semx11.autotip.gson.creator.StatsDailyCreator;
import me.semx11.autotip.gson.exclusion.AnnotationExclusionStrategy;
import me.semx11.autotip.stats.StatsDaily;
import me.semx11.autotip.util.FileUtil;
import me.semx11.autotip.util.Version;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

public class Autotip {
   public static final Logger LOGGER = LogManager.getLogger("Autotip");
   public static final String MOD_ID = "autotip";
   public static final String NAME = "Autotip";
   public static final String VERSION = "3.1";
   public static final String ACCEPTED_VERSIONS = "*";
   private final List<Event> events = new ArrayList<>();
   private final List<Command> commands = new ArrayList<>();
   private boolean initialized = false;
   private Minecraft minecraft;
   private Version version;
   private Gson gson;
   private FileUtil fileUtil;
   private MessageUtil messageUtil;
   private Config config;
   private GlobalSettings globalSettings;
   private LocaleHolder localeHolder;
   private TaskManager taskManager;
   private SessionManager sessionManager;
   private MigrationManager migrationManager;
   private StatsManager statsManager;
   private static Autotip autotip;
   private EventChatReceived eventChatReceived;
   private EventClientConnection eventClientConnection;
   private EventClientTick eventClientTick;

   public static Autotip getAutotip() {
      if (autotip == null) {
         autotip = new Autotip();
      }

      return autotip;
   }

   public boolean isInitialized() {
      return this.initialized;
   }

   public Minecraft getMinecraft() {
      return this.minecraft;
   }

   public GameProfile getGameProfile() {
      return this.minecraft.func_110432_I().func_148256_e();
   }

   public Version getVersion() {
      return this.version;
   }

   public Gson getGson() {
      return this.gson;
   }

   public FileUtil getFileUtil() {
      return this.fileUtil;
   }

   public MessageUtil getMessageUtil() {
      return this.messageUtil;
   }

   public Config getConfig() {
      return this.config;
   }

   @Nullable
   public GlobalSettings getGlobalSettings() {
      return this.globalSettings;
   }

   public LocaleHolder getLocaleHolder() {
      return this.localeHolder;
   }

   public TaskManager getTaskManager() {
      return this.taskManager;
   }

   public SessionManager getSessionManager() {
      return this.sessionManager;
   }

   public MigrationManager getMigrationManager() {
      return this.migrationManager;
   }

   public StatsManager getStatsManager() {
      return this.statsManager;
   }

   public void preInit() {
      RequestHandler.setAutotip(this);
   }

   public EventClientTick getEventClientTick() {
      return this.eventClientTick;
   }

   public void init() {
      RequestHandler.setAutotip(this);
      this.minecraft = Minecraft.func_71410_x();
      this.version = new Version("3.1");
      this.messageUtil = new MessageUtil(this);
      this.registerEvents(
         this.eventClientTick = new EventClientTick(this),
         this.eventChatReceived = new EventChatReceived(this),
         this.eventClientConnection = new EventClientConnection(this)
      );
      this.taskManager = new TaskManager();
      this.taskManager.getExecutor().execute(this::setup);
   }

   public EventChatReceived getEventChatReceived() {
      return this.eventChatReceived;
   }

   public EventClientConnection getEventClientConnection() {
      return this.eventClientConnection;
   }

   public void setupConfigForNewUser() {
      this.fileUtil.updateCurrentUser(UPlayer.getUUID());
      this.config = new Config(this);
      this.config.load();
   }

   private void setup() {
      try {
         this.fileUtil = new FileUtil(this);
         this.gson = new GsonBuilder()
            .registerTypeAdapter(Config.class, new ConfigCreator(this))
            .registerTypeAdapter(StatsDaily.class, new StatsDailyCreator(this))
            .setExclusionStrategies(new ExclusionStrategy[]{new AnnotationExclusionStrategy()})
            .setPrettyPrinting()
            .create();
         this.config = new Config(this);
         this.sessionManager = new SessionManager(this);
         this.statsManager = new StatsManager(this);
         this.migrationManager = new MigrationManager(this);
         this.registerCommands(new CommandAutotip(this));
         this.reloadGlobalSettings();
         this.reloadLocale();
         this.fileUtil.createDirectories();
      } catch (IOException var6) {
         this.messageUtil.send("Autotip is disabled because it couldn't create the required files.");
      } catch (IllegalStateException var7) {
         this.messageUtil.send("Autotip is disabled because it couldn't connect to the API.");
      } finally {
         this.config.load();
         this.taskManager.getExecutor().execute(() -> this.migrationManager.migrateLegacyFiles());
         Runtime.getRuntime().addShutdownHook(new Thread(this.sessionManager::logout));
         this.initialized = true;
      }
   }

   public void reloadGlobalSettings() {
      SettingsReply reply = SettingsRequest.of(this).execute();
      if (!reply.isSuccess()) {
         throw new IllegalStateException("Connection error while fetching global settings");
      } else {
         this.globalSettings = reply.getSettings();
      }
   }

   public void reloadLocale() {
      LocaleReply reply = LocaleRequest.of(this).execute();
      if (!reply.isSuccess()) {
         throw new IllegalStateException("Could not fetch locale");
      } else {
         this.localeHolder = reply.getLocaleHolder();
      }
   }

   public <T extends Event> T getEvent(Class<T> clazz) {
      return (T)this.events.stream().filter(event -> event.getClass().equals(clazz)).findFirst().orElse(null);
   }

   public <T extends Command> T getCommand(Class<T> clazz) {
      return (T)this.commands.stream().filter(command -> command.getClass().equals(clazz)).findFirst().orElse(null);
   }

   private void registerEvents(Event... events) {
      Collections.addAll(this.events, events);
   }

   private void registerCommands(Command... commands) {
      for (Command command : commands) {
         EssentialAPI.getCommandRegistry().registerCommand(command);
         this.commands.add(command);
      }
   }
}
