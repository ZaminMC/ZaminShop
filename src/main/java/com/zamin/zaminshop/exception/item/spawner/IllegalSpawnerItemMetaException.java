package com.zamin.zaminshop.exception.item.spawner;

import com.zamin.zaminshop.exception.item.ItemLoadException;

public class IllegalSpawnerItemMetaException extends ItemLoadException {
   public IllegalSpawnerItemMetaException() {
      super("This spawner provider does not support custom item metadata");
   }
}


