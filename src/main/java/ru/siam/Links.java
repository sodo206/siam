package ru.siam;

import java.util.LinkedHashMap;
import java.util.Map;

public final class Links {
   public static final Map<String, Link> ALL = new LinkedHashMap<>();

   static void add(Link l) {
      ALL.put(l.id, l);
   }

   private Links() {
   }

   static {
      add(new LinksA.Rubber());
      add(new LinksA.Cannon());
      add(new LinksA.Magnet());
      add(new LinksA.Potato());
      add(new LinksA.Eyes());
      add(new LinksB.Fool());
      add(new LinksB.Remote());
      add(new LinksB.Voodoo());
      add(new LinksB.Catapult());
      add(new LinksB.HomeRun());
      add(new LinksB.Balloon());
      add(new LinksB.Shadow());
      add(new LinksC.Morph());
      add(new LinksC.Giant());
      add(new LinksC.Sapling());
      add(new LinksC.Graffiti());
      add(new LinksC.Faces());
      add(new LinksC.Pocket());
      add(new LinksC.Leash());
      add(new LinksD.Anvil());
      add(new LinksD.Gravity());
   }
}
