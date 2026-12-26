package net.zaminmc.zaminshop.data;

public interface Callback<V> {
   void onSuccess(V result);

   void onFailure(V result);

   default void onComplete(boolean successful, V result) {
      if (successful) {
         this.onSuccess(result);
         return;
      }

      this.onFailure(result);
   }
}


