package me.semx11.autotip.core;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

public class TaskManager {
   private final ExecutorService executor = Executors.newCachedThreadPool(this.getFactory("AutotipThread"));
   private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(3, this.getFactory("AutotipScheduler"));
   private final Map<TaskType, Future> tasks = new ConcurrentHashMap<>();

   public ExecutorService getExecutor() {
      return this.executor;
   }

   public void schedule(Runnable runnable, long delay) {
      this.schedule(runnable, delay, TimeUnit.MILLISECONDS);
   }

   public void schedule(Runnable runnable, long delay, TimeUnit timeUnit) {
      this.scheduler.schedule(runnable, delay, timeUnit);
   }

   public void scheduleAndWait(Runnable runnable, long delay) {
      try {
         this.scheduler.schedule(runnable, delay, TimeUnit.SECONDS).get();
      } catch (ExecutionException | InterruptedException var5) {
      }
   }

   public <T> T scheduleAndAwait(Callable<T> callable, long delay) {
      try {
         return this.scheduler.schedule(callable, delay, TimeUnit.SECONDS).get();
      } catch (ExecutionException | InterruptedException var5) {
         return null;
      }
   }

   public void executeTask(TaskType type, Runnable task) {
      if (!this.tasks.containsKey(type)) {
         Future<?> future = this.executor.submit(task);
         this.tasks.put(type, future);
         this.catchFutureException(type, future);
      }
   }

   public void addRepeatingTask(TaskType type, Runnable command, long delay, long period) {
      if (!this.tasks.containsKey(type)) {
         ScheduledFuture future = this.scheduler.scheduleAtFixedRate(command, delay, period, TimeUnit.SECONDS);
         this.tasks.put(type, future);
         this.catchFutureException(type, future);
      }
   }

   public void cancelTask(TaskType type) {
      if (this.tasks.containsKey(type)) {
         this.tasks.get(type).cancel(true);
         this.tasks.remove(type);
      }
   }

   private void catchFutureException(TaskType type, Future future) {
      this.executor.execute(() -> {
         try {
            future.get();
         } catch (CancellationException var8) {
         } catch (ExecutionException | InterruptedException var9) {
         } finally {
            this.tasks.remove(type);
         }
      });
   }

   private ThreadFactory getFactory(String name) {
      return new ThreadFactoryBuilder().setNameFormat(name).setUncaughtExceptionHandler((t, ignored) -> {}).build();
   }

   public static enum TaskType {
      LOGIN,
      KEEP_ALIVE,
      TIP_WAVE,
      TIP_CYCLE,
      LOGOUT;
   }
}
