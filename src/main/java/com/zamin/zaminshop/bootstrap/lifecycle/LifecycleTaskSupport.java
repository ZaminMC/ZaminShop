package com.zamin.zaminshop.bootstrap.lifecycle;

import com.tcoded.folialib.impl.PlatformScheduler;
import com.tcoded.folialib.wrapper.task.WrappedTask;

public final class LifecycleTaskSupport {
   private LifecycleTaskSupport() {
   }

   public static WrappedTask cancel(PlatformScheduler scheduler, WrappedTask task) {
      if (scheduler != null && task != null) {
         scheduler.cancelTask(task);
      }

      return null;
   }
}
