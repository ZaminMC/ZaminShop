package net.zaminmc.zaminshop.util.collection;

import java.util.Collections;
import java.util.List;

public class ValidatedListsPair {
   public final List<Integer> validList;
   public final List<String> invalidList;

   public ValidatedListsPair(List<Integer> validValues, List<String> invalidValues) {
      this.validList = Collections.unmodifiableList(validValues);
      this.invalidList = Collections.unmodifiableList(invalidValues);
   }

   public boolean hasValidValues() {
      return !this.validList.isEmpty();
   }

   public boolean hasInvalidValues() {
      return !this.invalidList.isEmpty();
   }
}


