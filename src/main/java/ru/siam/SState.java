package ru.siam;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class SState {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private transient Path file;
   public String current;
   public int ticksLeft;
   public boolean paused;
   public List<String> order = new ArrayList<>();
   public String lastM;
   public List<String> deck = new ArrayList<>();
   public int played;
   public List<String> done = new ArrayList<>();
   public int round = 1;
   public String dummy;
   public List<String> told = new ArrayList<>();

   public SState() {
   }

   public static SState load(Path p) {
      SState s = new SState();

      try {
         if (Files.exists(p)) {
            SState r = (SState)GSON.fromJson(Files.readString(p), SState.class);
            if (r != null) {
               s = r;
            }
         }
      } catch (Exception e) {
         Siam.LOG.warn("siam.json не прочитан", e);
      }

      if (s.order == null) {
         s.order = new ArrayList<>();
      }

      if (s.deck == null) {
         s.deck = new ArrayList<>();
      }

      if (s.told == null) {
         s.told = new ArrayList<>();
      }

      if (s.done == null) {
         s.done = new ArrayList<>();
      }

      s.file = p;
      return s;
   }

   public void save() {
      if (this.file != null) {
         try {
            Files.writeString(this.file, GSON.toJson(this));
         } catch (Exception e) {
            Siam.LOG.warn("siam.json не записан", e);
         }
      }
   }
}
