package ru.siam;

import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Tiny two-language helper. Every user-facing string is written twice: Russian first, English second.
 * The language is taken from the client that will see the text ({@link #lang(Entity)}), so on a mixed
 * server every player reads messages in their own language.
 */
public final class I18n {
   public static final String RU = "ru";
   public static final String EN = "en";

   private I18n() {
   }

   public static String lang(Entity e) {
      if (e instanceof ServerPlayer sp) {
         String code = sp.clientInformation().language();
         if (code != null && code.toLowerCase(Locale.ROOT).startsWith("en")) {
            return EN;
         }
      }

      return RU;
   }

   public static boolean isEn(Entity e) {
      return EN.equals(lang(e));
   }

   public static String s(Entity e, String ru, String en, Object... args) {
      return s(lang(e), ru, en, args);
   }

   public static String s(String lang, String ru, String en, Object... args) {
      return fmt(EN.equals(lang) ? en : ru, args);
   }

   public static String pick(Entity e, String ru, String en) {
      return isEn(e) ? en : ru;
   }

   public static String pick(String lang, String ru, String en) {
      return EN.equals(lang) ? en : ru;
   }

   private static String fmt(String tpl, Object... args) {
      return args != null && args.length != 0 ? String.format(Locale.ROOT, tpl, args) : tpl;
   }
}
