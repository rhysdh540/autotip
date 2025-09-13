package me.semx11.autotip.core;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import me.semx11.autotip.Autotip;
import me.semx11.autotip.api.SessionKey;
import me.semx11.autotip.api.reply.impl.KeepAliveReply;
import me.semx11.autotip.api.reply.impl.LoginReply;
import me.semx11.autotip.api.reply.impl.LogoutReply;
import me.semx11.autotip.api.reply.impl.TipReply;
import me.semx11.autotip.api.request.impl.KeepAliveRequest;
import me.semx11.autotip.api.request.impl.LoginRequest;
import me.semx11.autotip.api.request.impl.LogoutRequest;
import me.semx11.autotip.api.request.impl.TipRequest;
import me.semx11.autotip.chat.MessageUtil;
import me.semx11.autotip.event.impl.EventClientConnection;
import me.semx11.autotip.stats.StatsRange;
import me.semx11.autotip.util.HashUtil;
import me.semx11.autotip.util.VersionInfo;
import net.minecraft.util.Session;
import org.apache.commons.lang3.StringUtils;

public class SessionManager {
   private final Autotip autotip;
   private final MessageUtil messageUtil;
   private final TaskManager taskManager;
   private final Queue<TipReply.Tip> tipQueue = new ConcurrentLinkedQueue<>();
   private LoginReply reply;
   private SessionKey sessionKey = null;
   private boolean onHypixel = false;
   private boolean loggedIn = false;
   private long lastTipWave;
   private long nextTipWave;

   public SessionManager(Autotip autotip) {
      this.autotip = autotip;
      this.messageUtil = autotip.getMessageUtil();
      this.taskManager = autotip.getTaskManager();
   }

   public SessionKey getKey() {
      return this.sessionKey;
   }

   public boolean hasKey() {
      return this.sessionKey != null;
   }

   public boolean isOnHypixel() {
      return this.onHypixel;
   }

   public void setOnHypixel(boolean onHypixel) {
      this.onHypixel = onHypixel;
   }

   public boolean isLoggedIn() {
      return this.loggedIn;
   }

   public long getLastTipWave() {
      return this.lastTipWave;
   }

   public long getNextTipWave() {
      return this.nextTipWave;
   }

   public void checkVersions() {
      List<VersionInfo> versions = this.autotip.getGlobalSettings() != null
         ? this.autotip.getGlobalSettings().getHigherVersionInfo(this.autotip.getVersion())
         : Collections.emptyList();
      if (versions.size() > 0) {
         this.messageUtil.separator();
         this.messageUtil
            .getKeyHelper("update")
            .withKey("message", context -> context.getBuilder().setUrl(context.getKey("url")).setHover(context.getKey("hover")).send())
            .sendKey("changelogHeader");
         versions.forEach(info -> {
            this.messageUtil.sendKey("update.version", info.getVersion(), info.getSeverity().toColoredString());
            info.getChangelog().forEach(s -> this.messageUtil.sendKey("update.logEntry", s));
         });
         this.messageUtil.separator();
      }
   }

   public void login() {
      Session session = this.autotip.getMinecraft().func_110432_I();
      GameProfile profile = session.func_148256_e();
      String uuid = profile.getId().toString().replace("-", "");
      String serverHash = HashUtil.hash(uuid + HashUtil.getNextSalt());
      int statusCode = this.authenticate(session.func_148254_d(), uuid, serverHash);
      if (statusCode / 100 != 2) {
         this.messageUtil.send("&cError {} during authentication: Session servers down?", statusCode);
      } else {
         StatsRange all = this.autotip.getStatsManager().getAll();
         LoginRequest request = LoginRequest.of(this.autotip, profile, serverHash, all.getTipsTotalInt());
         long lastLogin = this.autotip.getEvent(EventClientConnection.class).getLastLogin();
         long delay = lastLogin + 5000L - System.currentTimeMillis();
         delay /= 1000L;
         this.reply = this.taskManager.scheduleAndAwait(request::execute, delay < 1L ? 1L : delay);
         if (this.reply != null && this.reply.isSuccess()) {
            this.sessionKey = this.reply.getSessionKey();
            this.loggedIn = true;
            long keepAlive = this.reply.getKeepAliveRate();
            long tipWave = this.reply.getTipWaveRate();
            this.taskManager.addRepeatingTask(TaskManager.TaskType.KEEP_ALIVE, this::keepAlive, keepAlive, keepAlive);
            this.taskManager.addRepeatingTask(TaskManager.TaskType.TIP_WAVE, this::tipWave, 0L, tipWave);
         } else {
            this.messageUtil.send("&cError during login: {}", this.reply == null ? "null" : this.reply.getCause());
         }
      }
   }

   public void logout() {
      if (this.loggedIn) {
         LogoutReply reply = LogoutRequest.of(this.sessionKey).execute();
         if (!reply.isSuccess()) {
            Autotip.LOGGER.warn("Error during logout: {}", new Object[]{reply.getCause()});
         }

         this.loggedIn = false;
         this.sessionKey = null;
         this.taskManager.cancelTask(TaskManager.TaskType.KEEP_ALIVE);
         this.tipQueue.clear();
      }
   }

   private void keepAlive() {
      if (this.onHypixel && this.loggedIn) {
         KeepAliveReply r = KeepAliveRequest.of(this.sessionKey).execute();
         if (!r.isSuccess()) {
            Autotip.LOGGER.warn("KeepAliveRequest failed: {}", new Object[]{r.getCause()});
         }
      } else {
         this.taskManager.cancelTask(TaskManager.TaskType.KEEP_ALIVE);
      }
   }

   private void tipWave() {
      if (this.onHypixel && this.loggedIn) {
         this.lastTipWave = System.currentTimeMillis();
         this.nextTipWave = System.currentTimeMillis() + this.reply.getTipWaveRate() * 1000L;
         TipReply r = TipRequest.of(this.sessionKey).execute();
         if (r.isSuccess()) {
            this.tipQueue.addAll(r.getTips());
            Autotip.LOGGER.info("Current tip queue: {}", new Object[]{StringUtils.join(this.tipQueue.iterator(), ", ")});
         } else {
            this.tipQueue.addAll(TipReply.getDefault().getTips());
            Autotip.LOGGER.info("Failed to fetch tip queue, tipping 'all' instead.");
         }

         long tipCycle = this.reply.getTipCycleRate();
         this.taskManager.addRepeatingTask(TaskManager.TaskType.TIP_CYCLE, this::tipCycle, 0L, tipCycle);
      } else {
         this.taskManager.cancelTask(TaskManager.TaskType.TIP_WAVE);
      }
   }

   private void tipCycle() {
      if (!this.tipQueue.isEmpty() && this.onHypixel) {
         Autotip.LOGGER.info("Attempting to tip: {}", new Object[]{this.tipQueue.peek().toString()});
         this.messageUtil.sendCommand(this.tipQueue.poll().getAsCommand());
      } else {
         this.taskManager.cancelTask(TaskManager.TaskType.TIP_CYCLE);
      }
   }

   private int authenticate(String token, String uuid, String serverHash) {
      try {
         URL url = new URL("https://sessionserver.mojang.com/session/minecraft/join");
         HttpURLConnection conn = (HttpURLConnection)url.openConnection();
         conn.setRequestMethod("POST");
         conn.setDoOutput(true);
         JsonObject obj = new JsonObject();
         obj.addProperty("accessToken", token);
         obj.addProperty("selectedProfile", uuid);
         obj.addProperty("serverId", serverHash);
         byte[] jsonBytes = obj.toString().getBytes(StandardCharsets.UTF_8);
         conn.setFixedLengthStreamingMode(jsonBytes.length);
         conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
         conn.connect();

         try (OutputStream out = conn.getOutputStream()) {
            out.write(jsonBytes);
         }

         return conn.getResponseCode();
      } catch (IOException var21) {
         return 400;
      }
   }
}
