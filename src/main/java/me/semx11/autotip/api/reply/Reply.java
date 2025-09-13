package me.semx11.autotip.api.reply;

import me.semx11.autotip.api.RequestType;

public abstract class Reply {
   private boolean success;
   private String cause;

   public Reply() {
   }

   public Reply(boolean success) {
      this.success = success;
   }

   public boolean isSuccess() {
      return this.success;
   }

   public String getCause() {
      return this.cause;
   }

   public abstract RequestType getRequestType();
}
