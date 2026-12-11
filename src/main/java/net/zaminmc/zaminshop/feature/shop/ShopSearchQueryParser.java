package net.zaminmc.zaminshop.feature.shop;

import java.util.Locale;

final class ShopSearchQueryParser {
   private ShopSearchQueryParser() {
   }

   static ParsedQuery parse(String rawInput, int maxLength) {
      return parse(rawInput, maxLength, true, true);
   }

   static ParsedQuery parse(String rawInput, int maxLength, boolean allowProviderFilter, boolean allowCategoryFilter) {
      String normalized = normalize(rawInput);
      if (normalized.isEmpty()) {
         return ParsedQuery.invalid(ParsedQuery.Status.INVALID_QUERY, "");
      }
      if (normalized.length() > maxLength) {
         return ParsedQuery.invalid(ParsedQuery.Status.INVALID_QUERY, normalized);
      }
      // Accept letters and digits from every script; the ASCII-only whitelist
      // used to reject Cyrillic, Greek, CJK, and Arabic search queries outright.
      if (!normalized.matches("[\\p{L}\\p{N}_@#\\- ]+")) {
         return ParsedQuery.invalid(ParsedQuery.Status.INVALID_QUERY, normalized);
      }

      String providerFilter = null;
      String categoryFilter = null;
      StringBuilder queryBuilder = new StringBuilder();
      for (String token : normalized.split(" ")) {
         if (token.isEmpty()) {
            continue;
         }
         if (allowProviderFilter && token.charAt(0) == '@' && providerFilter == null && token.length() > 1) {
            providerFilter = token.substring(1).toLowerCase(Locale.ROOT);
            continue;
         }
         if (allowCategoryFilter && token.charAt(0) == '#' && categoryFilter == null && token.length() > 1) {
            categoryFilter = token.substring(1).toLowerCase(Locale.ROOT);
            continue;
         }
         if (queryBuilder.length() > 0) {
            queryBuilder.append(' ');
         }
         queryBuilder.append(token);
      }

      String query = queryBuilder.toString().trim();
      if (query.isEmpty() && providerFilter == null && categoryFilter == null) {
         return ParsedQuery.invalid(ParsedQuery.Status.INVALID_QUERY, normalized);
      }
      return new ParsedQuery(query, providerFilter, categoryFilter, ParsedQuery.Status.OK);
   }

   private static String normalize(String input) {
      if (input == null) {
         return "";
      }

      StringBuilder cleaned = new StringBuilder(input.length());
      for (int index = 0; index < input.length(); ++index) {
         char current = input.charAt(index);
         if (Character.isISOControl(current)) {
            continue;
         }
         cleaned.append(current);
      }
      return cleaned.toString().trim().replaceAll("\\s+", " ");
   }

   static final class ParsedQuery {
      enum Status {
         OK,
         INVALID_QUERY
      }

      private final String query;
      private final String providerFilter;
      private final String categoryFilter;
      private final Status status;

      private ParsedQuery(String query, String providerFilter, String categoryFilter, Status status) {
         this.query = query == null ? "" : query;
         this.providerFilter = providerFilter;
         this.categoryFilter = categoryFilter;
         this.status = status;
      }

      static ParsedQuery invalid(Status status, String query) {
         return new ParsedQuery(query, null, null, status);
      }

      String getQuery() {
         return this.query;
      }

      String getProviderFilter() {
         return this.providerFilter;
      }

      String getCategoryFilter() {
         return this.categoryFilter;
      }

      Status getStatus() {
         return this.status;
      }
   }
}
