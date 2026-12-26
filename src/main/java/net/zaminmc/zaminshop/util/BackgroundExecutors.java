package net.zaminmc.zaminshop.util;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

public final class BackgroundExecutors {
   private BackgroundExecutors() {
   }

   public static ScheduledExecutorService newSingleThreadScheduler(String threadName) {
      return Executors.newSingleThreadScheduledExecutor((task) -> {
         Thread thread = new Thread(task, threadName);
         thread.setDaemon(true);
         return thread;
      });
   }
}
