package net.zaminmc.zaminshop.util;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.zaminmc.zaminshop.util.collection.ValidatedListsPair;

public final class ListUtils {
   private static final String SLOT_RANGE_PATTERN = "\\d+(-\\d+)?";

   private ListUtils() {
   }

   public static ValidatedListsPair getIntegerListFromStringList(List<String> values) {
      Map<Boolean, List<String>> partitionedValues = values.stream()
            .collect(Collectors.partitioningBy(value -> value.trim().matches(SLOT_RANGE_PATTERN)));
      List<Integer> validValues = partitionedValues.get(true).stream().flatMap(value -> {
         String[] bounds = value.trim().split("-");
         int start = Integer.parseInt(bounds[0]);
         int end = Integer.parseInt(bounds[bounds.length - 1]);
         int rangeSize = Math.abs(end - start) + 1;
         int direction = start <= end ? 1 : -1;
         return IntStream.range(0, rangeSize).map(offset -> start + direction * offset).boxed();
      }).collect(Collectors.toList());
      return new ValidatedListsPair(validValues, partitionedValues.get(false));
   }
}


