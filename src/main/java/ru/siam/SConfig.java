package ru.siam;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class SConfig {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public int linkSeconds = 300;
   public int firstLinkSec = 20;
   public String firstLink = "rubber";
   public List<String> disabled = new ArrayList<>();
   public int rubberLength = 30;

   public SConfig() {
   }

   public static SConfig load() {
      Path p = FabricLoader.getInstance().getConfigDir().resolve("siam.json");
      SConfig c = new SConfig();

      try {
         if (Files.exists(p)) {
            SConfig r = (SConfig)GSON.fromJson(Files.readString(p), SConfig.class);
            if (r != null) {
               c = r;
            }

            if (c.disabled == null) {
               c.disabled = new ArrayList<>();
            }
         }

         Files.writeString(p, GSON.toJson(c));
      } catch (Exception e) {
         Siam.LOG.warn("config/siam.json не прочитан", e);
      }

      return c;
   }
}
