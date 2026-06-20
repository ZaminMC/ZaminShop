package com.zamin.zaminshop.bootstrap.lifecycle;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.tcoded.folialib.impl.PlatformScheduler;
import com.tcoded.folialib.wrapper.task.WrappedTask;
import org.junit.jupiter.api.Test;

class LifecycleTaskSupportTest {

   @Test
   void cancelReturnsNullAfterCancellingTask() {
      PlatformScheduler scheduler = mock(PlatformScheduler.class);
      WrappedTask task = mock(WrappedTask.class);

      WrappedTask result = LifecycleTaskSupport.cancel(scheduler, task);

      assertNull(result);
      verify(scheduler).cancelTask(task);
   }

   @Test
   void cancelIgnoresMissingTask() {
      PlatformScheduler scheduler = mock(PlatformScheduler.class);

      WrappedTask result = LifecycleTaskSupport.cancel(scheduler, null);

      assertNull(result);
      verifyNoInteractions(scheduler);
   }
}
