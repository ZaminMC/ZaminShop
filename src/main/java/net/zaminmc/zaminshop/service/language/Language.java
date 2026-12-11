package net.zaminmc.zaminshop.service.language;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Language {
   private final String code;
   private final String name;
   private final String author;
   private final File file;
   private final Map<String, String> messages;
   private final Map<String, List<String>> lists;

   public Language(String code, String name, String author, File file, Map<String, String> messages) {
      this(code, name, author, file, messages, Collections.emptyMap());
   }

   public Language(String code, String name, String author, File file, Map<String, String> messages, Map<String, List<String>> lists) {
      this.code = code;
      this.name = name;
      this.author = author;
      this.file = file;
      this.messages = Collections.unmodifiableMap(new LinkedHashMap<>(messages));
      Map<String, List<String>> copiedLists = new LinkedHashMap<>();
      for(Map.Entry<String, List<String>> entry : lists.entrySet()) {
         copiedLists.put(entry.getKey(), Collections.unmodifiableList(new ArrayList<>(entry.getValue())));
      }

      this.lists = Collections.unmodifiableMap(copiedLists);
   }

   public String getCode() {
      return this.code;
   }

   public String getName() {
      return this.name;
   }

   public String getAuthor() {
      return this.author;
   }

   public File getFile() {
      return this.file;
   }

   public Map<String, String> getMessages() {
      return this.messages;
   }

   public Map<String, List<String>> getLists() {
      return this.lists;
   }

   public String get(String key) {
      return this.messages.get(key);
   }

   public List<String> getList(String key) {
      return this.lists.get(key);
   }
}
