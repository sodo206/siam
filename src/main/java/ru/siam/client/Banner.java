package ru.siam.client;

import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import ru.siam.SNet;

final class Banner {
   private static SNet.Banner cur;
   private static long shownAt;

   static void show(SNet.Banner b) {
      cur = b;
      shownAt = System.currentTimeMillis();
   }

   private static void big(GuiGraphicsExtractor g, String s, float cx, float y, float scale, int color) {
      Minecraft mc = Minecraft.getInstance();
      g.pose().pushMatrix();
      g.pose().translate(cx, y);
      g.pose().scale(scale, scale);
      g.centeredText(mc.font, s, 0, 0, color);
      g.pose().popMatrix();
   }

   static void render(GuiGraphicsExtractor g, DeltaTracker t) {
      if (cur != null) {
         Minecraft mc = Minecraft.getInstance();
         long ms = System.currentTimeMillis() - shownAt;
         long total = cur.ticks() * 50L;
         if (ms > total) {
            cur = null;
         } else {
            float a = Math.min(1.0F, (float)(total - ms) / 700.0F);
            if (!(a <= 0.02F)) {
               int alpha = (int)(a * 255.0F) << 24;
               float pop = ms < 350L ? (float)(0.4 + 0.75 * Math.sin(ms / 350.0 * Math.PI * 0.75) / Math.sin(Math.PI * 3.0 / 4.0)) : 1.0F;
               pop = Math.min(pop, 1.15F);
               float shake = ms < 600L ? (float)Math.sin(ms / 18.0) * (float)(600L - ms) / 120.0F : 0.0F;
               int w = g.guiWidth();
               int hgt = g.guiHeight();
               int boxW = Math.min(w - 30, 360);
               List<FormattedCharSequence> lines = mc.font.split(Component.literal(cur.text()), (int)((boxW - 20) / 1.15F));
               int h = 80 + lines.size() * 12 + 10;
               float cx = w / 2.0F + shake;
               float y0f = hgt * 0.16F;
               g.pose().pushMatrix();
               g.pose().translate(cx, y0f + h / 2.0F);
               g.pose().scale(pop, pop);
               g.pose().translate(-cx, -(y0f + h / 2.0F));
               int x0 = (int)(cx - boxW / 2.0F);
               int y0 = (int)y0f;
               int bg = (int)(a * 230.0F) << 24 | 1705492;
               int pink = alpha | 16732104;
               g.fill(x0, y0, x0 + boxW, y0 + h, bg);
               g.fill(x0, y0, x0 + boxW, y0 + 3, pink);
               g.fill(x0, y0 + h - 3, x0 + boxW, y0 + h, pink);
               g.fill(x0, y0, x0 + 3, y0 + h, pink);
               g.fill(x0 + boxW - 3, y0, x0 + boxW, y0 + h, pink);

               for (int x = x0 + 10; x < x0 + boxW - 14; x += 16) {
                  g.fill(x, y0 - 3, x + 10, y0 - 1, alpha | 12632256);
                  g.fill(x, y0 + 4, x + 10, y0 + 6, alpha | 8421504);
               }

               boolean blink = ms < 1500L && ms / 120L % 2L == 0L;
               big(g, cur.header(), cx, y0 + 10, 2.3F, alpha | (blink ? 16777215 : 16732104));
               big(g, cur.title(), cx, y0 + 10 + 26, 1.9F, alpha | 16777215);
               String role = cur.role() == 1 ? Lang.p("ТЫ — МУЧИТЕЛЬ", "YOU ARE THE PUNISHER") : (cur.role() == 2 ? Lang.p("ТЫ — ЖЕРТВА", "YOU ARE THE VICTIM") : Lang.p("ОБЩАЯ СВЯЗЬ", "SHARED LINK"));
               int rc = cur.role() == 1 ? 16728128 : (cur.role() == 2 ? 4249855 : 16764992);
               big(g, role, cx, y0 + 10 + 26 + 22, 1.3F, alpha | rc);
               int y = y0 + 10 + 26 + 22 + 17;

               for (FormattedCharSequence line : lines) {
                  g.pose().pushMatrix();
                  g.pose().translate(cx, y);
                  g.pose().scale(1.15F, 1.15F);
                  g.centeredText(mc.font, line, 0, 0, alpha | 15790320);
                  g.pose().popMatrix();
                  y += 12;
               }

               g.pose().popMatrix();
            }
         }
      }
   }

   private Banner() {
   }
}
