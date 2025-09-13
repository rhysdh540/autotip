package me.semx11.autotip.stats;

import java.time.LocalDate;
import me.semx11.autotip.Autotip;

public class StatsRange extends Stats {
   private final LocalDate start;
   private final LocalDate end;

   public StatsRange(Autotip autotip, LocalDate start, LocalDate end) {
      super(autotip);
      if (start.isAfter(end)) {
         throw new IllegalArgumentException("Start date is after end date");
      } else {
         this.start = start;
         this.end = end;
      }
   }

   public LocalDate getStart() {
      return this.start;
   }

   public LocalDate getEnd() {
      return this.end;
   }

   public String getStartString() {
      return DATE_FORMATTER.format(this.start);
   }

   public String getEndString() {
      return DATE_FORMATTER.format(this.end);
   }

   public StatsRange merge(Stats that) {
      if (that instanceof StatsRange) {
         throw new UnsupportedOperationException("Cannot merge StatsRange with StatsRange");
      } else if (!(that instanceof StatsDaily)) {
         throw new IllegalArgumentException("Cannot merge with StatsRange");
      } else {
         LocalDate date = ((StatsDaily)that).date;
         if (!date.isBefore(this.start) && !date.isAfter(this.end)) {
            super.merge(that);
            return this;
         } else {
            throw new IllegalArgumentException("Date is not in range");
         }
      }
   }
}
