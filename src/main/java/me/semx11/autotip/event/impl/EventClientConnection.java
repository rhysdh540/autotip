package me.semx11.autotip.event.impl;

import gg.essential.api.EssentialAPI;
import me.semx11.autotip.Autotip;
import me.semx11.autotip.core.SessionManager;
import me.semx11.autotip.core.TaskManager;
import me.semx11.autotip.event.Event;
import net.minecraft.client.multiplayer.ServerData;

public class EventClientConnection implements Event {
   private final Autotip autotip;
   private String serverIp;
   private long lastLogin;

   public EventClientConnection(Autotip autotip) {
      this.autotip = autotip;
   }

   public String getServerIp() {
      return this.serverIp;
   }

   public long getLastLogin() {
      return this.lastLogin;
   }

   public void playerLoggedIn(ServerData serverData) {
      TaskManager taskManager = this.autotip.getTaskManager();
      SessionManager manager = this.autotip.getSessionManager();
      this.autotip.getMessageUtil().clearQueues();
      this.autotip.setupConfigForNewUser();
      this.serverIp = serverData.field_78845_b.toLowerCase();
      this.lastLogin = System.currentTimeMillis();
      taskManager.schedule(() -> {
         if (EssentialAPI.getMinecraftUtil().isHypixel()) {
            manager.setOnHypixel(true);
            if (this.autotip.getConfig().isEnabled()) {
               taskManager.executeTask(TaskManager.TaskType.LOGIN, manager::login);
               taskManager.scheduleAndWait(manager::checkVersions, 5L);
            }
         } else {
            manager.setOnHypixel(false);
         }
      }, 1000L);
   }

   public void playerLoggedOut() {
      TaskManager taskManager = this.autotip.getTaskManager();
      SessionManager manager = this.autotip.getSessionManager();
      manager.setOnHypixel(false);
      taskManager.executeTask(TaskManager.TaskType.LOGOUT, manager::logout);
   }
}
