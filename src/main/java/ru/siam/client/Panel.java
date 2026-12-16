package ru.siam.client;

import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import ru.siam.SNet;

final class Panel {
   static void render(GuiGraphicsExtractor g, DeltaTracker t) {
      SNet.Hud h = SiamClient.hud;
      Minecraft mc = Minecraft.getInstance();
      if (h != null) {
         int w = g.guiWidth();
         String role = h.role() == 1
            ? Lang.p("§c§lМУЧИТЕЛЬ", "§c§lPUNISHER")
            : (h.role() == 2 ? Lang.p("§b§lЖЕРТВА", "§b§lVICTIM") : (h.name().isEmpty() ? "" : Lang.p("§e§lОБЩАЯ", "§e§lSHARED")));
         long passed = h.paused() ? 0L : (System.currentTimeMillis() - SiamClient.hudAt) / 1000L;
         int s = (int)Math.max(0L, h.seconds() - passed);
         String time = h.name().isEmpty() ? "" : (h.paused() ? "§7⏸ " : "§f") + String.format("%d:%02d", s / 60, s % 60);
         String title = h.name().isEmpty() ? Lang.p("§d§lСиамские близнецы", "§d§lSiamese Twins") : "§d§l" + h.name();
         int boxW = Math.max(150, Math.max(mc.font.width(title) + mc.font.width(time) + 22, mc.font.width(h.line()) + 12));
         boxW = Math.min(boxW, w / 2);
         int x0 = 4;
         int y0 = 4;
         List<FormattedCharSequence> lines = mc.font.split(Component.literal(h.line()), boxW - 12);
         int hh = 16 + (role.isEmpty() ? 0 : 11) + lines.size() * 10 + 4;
         g.fill(x0, y0, x0 + boxW, y0 + hh, -1609037800);
         g.fill(x0, y0, x0 + boxW, y0 + 1, -41006);
         g.fill(x0, y0 + hh - 1, x0 + boxW, y0 + hh, -41006);
         g.text(mc.font, title, x0 + 6, y0 + 5, -1, true);
         if (!time.isEmpty()) {
            g.text(mc.font, time, x0 + boxW - 6 - mc.font.width(time), y0 + 5, -1, true);
         }

         int y = y0 + 17;
         if (!role.isEmpty()) {
            g.text(mc.font, Lang.p("§7Ты: ", "§7You: ") + role, x0 + 6, y, -1, true);
            y += 11;
         }

         for (FormattedCharSequence l : lines) {
            g.text(mc.font, l, x0 + 6, y, -1, true);
            y += 10;
         }
      }
   }

   private Panel() {
   }
}
