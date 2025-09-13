package me.semx11.autotip.util;

import cc.polyfrost.oneconfig.libs.universal.ChatColor;

import java.util.Arrays;
import java.util.List;

public class VersionInfo {
   private Version version;
   private Severity severity;
   private List<String> changelog;

   public VersionInfo(Version version, Severity severity, String... changelog) {
      this(version, severity, Arrays.asList(changelog));
   }

   public VersionInfo(Version version, Severity severity, List<String> changelog) {
      this.version = version;
      this.severity = severity;
      this.changelog = changelog;
   }

   public Version getVersion() {
      return this.version;
   }

   public Severity getSeverity() {
      return this.severity;
   }

   public List<String> getChangelog() {
      return this.changelog;
   }

   public static enum Severity {
      OPTIONAL,
      ADVISED,
      CRITICAL;

      public String toColoredString() {
         ChatColor color;
         switch (this) {
            case OPTIONAL:
            default:
               color = ChatColor.GREEN;
               break;
            case ADVISED:
               color = ChatColor.YELLOW;
               break;
            case CRITICAL:
               color = ChatColor.RED;
         }

         return color + this.toString();
      }
   }
}
