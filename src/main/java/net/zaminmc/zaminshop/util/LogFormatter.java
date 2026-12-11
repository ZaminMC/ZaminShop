package net.zaminmc.zaminshop.util;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.logging.Formatter;
import java.util.logging.LogRecord;
import net.zaminmc.zaminshop.config.Settings;

public class LogFormatter extends Formatter {
   private final DateFormat dateFormat;

   public LogFormatter() {
      this.dateFormat = new SimpleDateFormat(Settings.logFormatDate);
   }

   @Override
   public String format(LogRecord record) {
      return this.formatTimestamp(record) + " " + this.formatMessage(record) + System.lineSeparator();
   }

   private String formatTimestamp(LogRecord record) {
      return this.dateFormat.format(new Date(record.getMillis()));
   }
}


