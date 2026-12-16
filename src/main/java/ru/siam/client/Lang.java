package ru.siam.client;

import net.minecraft.client.Minecraft;

/** Client-side language helper: picks the string that matches the game's selected language. */
final class Lang {
   private Lang() {
   }

   static boolean en() {
      String code = Minecraft.getInstance().getLanguageManager().getSelected();
      return code != null && code.toLowerCase().startsWith("en");
   }

   static String p(String ru, String en) {
      return en() ? en : ru;
   }
}
