package net.zaminmc.zaminshop.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MiniMessageTagsTest {
   @Test
   void detectsSupportedTags() {
      assertTrue(MiniMessageTags.containsTags("<red>Alert</red>"));
      assertTrue(MiniMessageTags.containsTags("<bold>Name"));
      assertTrue(MiniMessageTags.containsTags("<newline>"));
      assertFalse(MiniMessageTags.containsTags("&cLegacy only"));
      assertFalse(MiniMessageTags.containsTags("plain text"));
      assertFalse(MiniMessageTags.containsTags("<gradient:gold:red>fancy"));
   }

   @Test
   void translatesColorsAndDecorations() {
      assertEquals("&cAlert&r", MiniMessageTags.translate("<red>Alert</red>"));
      assertEquals("&lBold &oItalic", MiniMessageTags.translate("<bold>Bold <em>Italic"));
      assertEquals("Line1\\nLine2", MiniMessageTags.translate("Line1<newline>Line2"));
      assertEquals("&aYes &cNo", MiniMessageTags.translate("<green>Yes <red>No"));
   }

   @Test
   void unknownTagsPassThroughUntouched() {
      assertEquals("<gradient:gold:red>fancy", MiniMessageTags.translate("<gradient:gold:red>fancy"));
      assertEquals("<hover:show_text='hi'>x</hover>", MiniMessageTags.translate("<hover:show_text='hi'>x</hover>"));
   }

   @Test
   void mixedLegacyAndTagTextResolvesBoth() {
      String translated = MiniMessageTags.translate("&7Stock: <green>Yes");
      assertEquals("&7Stock: &aYes", translated);
   }
}
