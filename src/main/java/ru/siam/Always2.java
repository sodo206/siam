package ru.siam;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public final class Always2 {
   static final String[] RULES = new String[]{
      "§aЛиства §f— сломал листву, а под близнецом проваливается шахта на 30 блоков вниз",
      "§cУбил животное §f— к близнецу приходит такое же и бьёт его",
      "§dПокормил корову, свинью, курицу или овцу §f— близнец превращается в это животное, оно приходит к нему, и у них рождается ребёнок"
   };
   static final String[] RULES_EN = new String[]{
      "§aLeaves §f— you break leaves and a 30-block shaft opens under your twin",
      "§cKilled an animal §f— the same animal comes to your twin and attacks them",
      "§dFed a cow, pig, chicken or sheep §f— your twin turns into that animal, it comes to them, and they have a baby"
   };

   public static String[] rules(String lang) {
      return I18n.EN.equals(lang) ? RULES_EN : RULES;
   }
   static final Map<String, String[]> RU = new HashMap<>();
   private static final List<Always2.Walker> walkers;
   static final Map<UUID, UUID> disguise;
   static final Map<UUID, Long> disguiseUntil;

   static String mob(EntityType<?> type, int form, String lang) {
      String fallback = type.getDescription().getString().toLowerCase();
      if (I18n.EN.equals(lang)) {
         return fallback;
      }

      String k = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
      String[] r = RU.get(k);
      return r != null ? r[form] : fallback;
   }

   static void afterBreak(Link.Ctx c, ServerPlayer p, BlockPos pos, BlockState st) {
      if (st.is(BlockTags.LEAVES)) {
         LivingEntity o = c.other(p);
         if (o != null && !o.getUUID().equals(p.getUUID())) {
            shaft(p, o);
         }
      }
   }

   public static void shaft(LivingEntity by, LivingEntity o) {
      ServerLevel l = (ServerLevel)o.level();
      BlockPos feet = o.blockPosition();
      int dug = 0;

      for (int i = 1; i <= 30; i++) {
         BlockPos q = feet.below(i);
         if (q.getY() <= l.getMinY() + 1) {
            break;
         }

         BlockState s = l.getBlockState(q);
         if (s.is(Blocks.BEDROCK)) {
            break;
         }

         if (!s.isAir() && l.getBlockEntity(q) == null) {
            if (i <= 4 || i % 3 == 0) {
               U.fx(l, new BlockParticleOption(ParticleTypes.BLOCK, s), Vec3.atCenterOf(q), 8, 0.3, 0.05);
            }

            l.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
            dug++;
         }
      }

      U.tp(o, feet.getX() + 0.5, o.getY(), feet.getZ() + 0.5);
      U.vel(o, new Vec3(0.0, -0.3, 0.0));
      U.sound(o, SoundEvents.GRAVEL_BREAK, 2.0F, 0.5F);
      U.sound(o, SoundEvents.STONE_BREAK, 2.0F, 0.5F);
      U.title(o, I18n.s(o, "§a§lПРОВАЛ!", "§a§lCAVE-IN!"), I18n.s(o, "§f%s сломал листву", "§f%s broke the leaves", U.name(by)), 30);
      int blocks = dug;
      Always.chat(
         lang -> U.name(by)
            + I18n.pick(lang, " сломал листву — под ", " broke the leaves — under ")
            + U.name(o)
            + I18n.pick(lang, " провалилось ", " caved in ")
            + blocks
            + I18n.pick(lang, " блоков", " blocks")
      );
   }

   static double groundY(ServerLevel l, double x, double z, LivingEntity t) {
      double hy = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(x), (int)Math.floor(z));
      double dx = t.getX() - x;
      double dz = t.getZ() - z;
      return dx * dx + dz * dz < 64.0 && Math.abs(hy - t.getY()) > 2.0 ? t.getY() : hy;
   }

   static double step(Mob m, LivingEntity t, double speed) {
      ServerLevel l = (ServerLevel)m.level();
      Vec3 to = t.position().subtract(m.position());
      Vec3 flat = new Vec3(to.x, 0.0, to.z);
      double d = flat.length();
      float yaw = (float)(Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0);
      if (d > 24.0) {
         double a = U.RNG.nextDouble() * Math.PI * 2.0;
         double nx = t.getX() + Math.cos(a) * 8.0;
         double nz = t.getZ() + Math.sin(a) * 8.0;
         m.teleportTo(nx, groundY(l, nx, nz, t), nz);
         return d;
      }

      if (d > 1.0) {
         Vec3 st = flat.normalize().scale(Math.min(d - 0.9, speed));
         double nx = m.getX() + st.x;
         double nz = m.getZ() + st.z;
         m.setPos(nx, groundY(l, nx, nz, t), nz);
      }

      m.setYRot(yaw);
      m.setYHeadRot(yaw);
      m.setYBodyRot(yaw);
      return d;
   }

   static boolean peaceful(Entity e) {
      return e instanceof Animal && !(e instanceof Enemy);
   }

   static void onKill(Link.Ctx c, ServerPlayer killer, LivingEntity dead) {
      if (peaceful(dead) && !dead.entityTags().contains("siam_tmp")) {
         LivingEntity o = c.other(killer);
         if (o != null && !o.getUUID().equals(killer.getUUID())) {
            avenger(killer, o, dead.getType(), dead instanceof AgeableMob am && am.isBaby());
         }
      }
   }

   public static void avenger(LivingEntity by, LivingEntity o, EntityType<?> type, boolean baby) {
      ServerLevel l = (ServerLevel)o.level();
      Entity e = type.create(l, EntitySpawnReason.COMMAND);
      if (e instanceof Mob m) {
         double a = U.RNG.nextDouble() * Math.PI * 2.0;
         double x = o.getX() + Math.cos(a) * 7.0;
         double z = o.getZ() + Math.sin(a) * 7.0;
         m.snapTo(x, groundY(l, x, z, o), z, 0.0F, 0.0F);
         m.setNoAi(true);
         m.setPersistenceRequired();
         if (m instanceof AgeableMob am) {
            am.setBaby(baby);
         }

         String nm = I18n.s(o, "§cМстящая ", "§cVengeful ") + mob(type, 0, I18n.lang(o));
         m.setCustomName(Component.literal(nm));
         m.setCustomNameVisible(true);
         m.addTag("siam_avenger");
         l.addFreshEntity(Siam.tmp(m));
         U.fx(l, ParticleTypes.ANGRY_VILLAGER, m.position().add(0.0, 1.0, 0.0), 8, 0.4, 0.1);
         U.sound(m, SoundEvents.RAVAGER_ROAR, 0.8F, 1.8F);
         Always2.Walker w = new Always2.Walker();
         w.mob = m.getUUID();
         w.target = o.getUUID();
         w.kind = "avenger";
         w.until = Siam.now + 900L;
         walkers.add(w);
         U.title(o, I18n.s(o, "§c§lМЕСТЬ!", "§c§lREVENGE!"), I18n.s(o, "§f%s убил животное — за тобой пришли", "§f%s killed an animal — they are coming for you", U.name(by)), 30);
         Always.chat(
            lang -> U.name(by)
               + I18n.pick(lang, " убил животное (", " killed an animal (")
               + mob(type, 0, lang)
               + I18n.pick(lang, ") — к ", ") — a copy came for ")
               + U.name(o)
         );
      } else {
         if (e != null) {
            e.discard();
         }
      }
   }

   static boolean family(EntityType<?> t) {
      return t == EntityType.COW || t == EntityType.PIG || t == EntityType.CHICKEN || t == EntityType.SHEEP;
   }

   static void onFeed(Link.Ctx c, ServerPlayer p, Entity target, ItemStack stack) {
      if (target instanceof Animal an && family(an.getType()) && !an.entityTags().contains("siam_tmp")) {
         if (an.isFood(stack) && an.getAge() == 0 && an.canFallInLove()) {
            LivingEntity o = c.other(p);
            if (o != null && !o.getUUID().equals(p.getUUID())) {
               for (Always2.Walker w : walkers) {
                  if (w.mob.equals(an.getUUID())) {
                     return;
                  }
               }

               wedding(p, o, an);
            }
         }
      }
   }

   public static void wedding(LivingEntity by, LivingEntity o, Animal an) {
      ServerLevel l = (ServerLevel)o.level();
      dress(o, an.getType());
      if (an.level() != o.level() || an.distanceTo(o) > 24.0F) {
         double a = U.RNG.nextDouble() * Math.PI * 2.0;
         double x = o.getX() + Math.cos(a) * 8.0;
         double z = o.getZ() + Math.sin(a) * 8.0;
         an.teleportTo(l, x, groundY(l, x, z, o), z, Set.of(), an.getYRot(), 0.0F, true);
      }

      Always2.Walker w = new Always2.Walker();
      w.mob = an.getUUID();
      w.target = o.getUUID();
      w.kind = "love";
      w.until = Siam.now + 600L;
      w.wasAi = !an.isNoAi();
      an.setNoAi(true);
      walkers.add(w);
      String animal = mob(an.getType(), 0, I18n.lang(o));
      U.title(
         o,
         I18n.s(o, "§d§lТЫ — %s!", "§d§lYOU ARE A %s!", animal.toUpperCase()),
         I18n.s(o, "§f%s покормил животное. К тебе идёт пара", "§f%s fed an animal. A mate is coming to you", U.name(by)),
         50
      );
      U.sound(o, SoundEvents.EVOKER_CAST_SPELL, 1.5F, 1.4F);
      Always.chat(
         lang -> U.name(by)
            + I18n.pick(lang, " покормил животное (", " fed an animal (")
            + mob(an.getType(), 0, lang)
            + I18n.pick(lang, ") — ", ") — ")
            + U.name(o)
            + I18n.pick(lang, " превращается в такое же, и к нему идёт пара", " turns into the same animal, and a mate comes to them")
      );
   }

   static void dress(LivingEntity o, EntityType<?> type) {
      undress(o.getUUID());
      ServerLevel l = (ServerLevel)o.level();
      Entity e = type.create(l, EntitySpawnReason.COMMAND);
      if (e instanceof Mob m) {
         m.setNoAi(true);
         m.setNoGravity(true);
         m.setPersistenceRequired();
         m.setCustomName(Component.literal(U.name(o)));
         m.setCustomNameVisible(true);
         m.addTag("siam_invuln");
         m.addTag("siam_costume");
         m.snapTo(o.getX(), o.getY(), o.getZ(), o.getYRot(), 0.0F);
         l.addFreshEntity(Siam.tmp(m));
         Siam.ghost(m);
         disguise.put(o.getUUID(), m.getUUID());
         disguiseUntil.put(o.getUUID(), Siam.now + 1200L);
         U.scale(o, "wedding", Math.max(0.35, m.getBbHeight() / 1.8));
         U.fx(l, ParticleTypes.POOF, o.position().add(0.0, 0.8, 0.0), 30, 0.5, 0.05);
         Siam.syncAll();
      } else {
         if (e != null) {
            e.discard();
         }
      }
   }

   static void undress(UUID id) {
      UUID mob = disguise.remove(id);
      disguiseUntil.remove(id);
      if (mob != null) {
         Entity m = LinksA.Potato.find(mob);
         if (m != null) {
            Siam.kill(m);
         }
      }

      LivingEntity o = Siam.living(id);
      if (o != null) {
         U.unattr(o, Attributes.SCALE, "wedding");
      }
   }

   public static List<UUID> hidden() {
      return new ArrayList<>(disguise.keySet());
   }

   static void birth(LivingEntity o, Animal an) {
      ServerLevel l = (ServerLevel)an.level();
      Entity e = an.getType().create(l, EntitySpawnReason.BREEDING);
      Vec3 at = an.position().add(o.position()).scale(0.5);
      if (e instanceof AgeableMob baby) {
         baby.setBaby(true);
         baby.snapTo(at.x, an.getY(), at.z, U.RNG.nextFloat() * 360.0F, 0.0F);
         baby.setCustomName(Component.literal(I18n.s(o, "§dРебёнок ", "§dBaby ") + U.name(o)));
         baby.setCustomNameVisible(true);
         baby.setPersistenceRequired();
         l.addFreshEntity(baby);
      } else if (e != null) {
         e.discard();
      }

      an.resetLove();
      an.setAge(6000);
      U.fx(l, ParticleTypes.HEART, at.add(0.0, 1.0, 0.0), 25, 0.8, 0.1);
      U.confetti(l, at.add(0.0, 1.5, 0.0), 40);
      U.sound(o, SoundEvents.PLAYER_LEVELUP, 1.5F, 1.2F);
      U.sound(o, SoundEvents.CHICKEN_EGG, 2.0F, 0.8F);
      U.title(o, I18n.s(o, "§d§lУ ВАС РЕБЁНОК!", "§d§lYOU HAD A BABY!"), I18n.s(o, "§fПоздравляем", "§fCongratulations"), 50);
      Always.chat(
         lang -> I18n.pick(lang, "У ", "")
            + U.name(o)
            + I18n.pick(lang, " и ", " and a ")
            + mob(an.getType(), 1, lang)
            + I18n.pick(lang, " родился ребёнок!", " had a baby!")
      );
      Siam.later(200, () -> {
         undress(o.getUUID());
         Siam.syncAll();
      });
   }

   static void tick(Link.Ctx c) {
      Iterator<Always2.Walker> it = walkers.iterator();

      while (it.hasNext()) {
         Always2.Walker w = it.next();
         Entity me = LinksA.Potato.find(w.mob);
         LivingEntity t = Siam.living(w.target);
         if (!(me instanceof Mob m && m.isAlive())) {
            it.remove();
         } else if (t != null && t.isAlive() && t.level() == m.level() && Siam.now <= w.until) {
            if (w.kind.equals("avenger")) {
               double d = step(m, t, 0.2);
               if (d < 1.4 && Math.abs(t.getY() - m.getY()) < 2.0 && Siam.now - w.lastHit > 20L) {
                  w.lastHit = Siam.now;
                  ServerLevel l = (ServerLevel)t.level();
                  t.hurtServer(l, l.damageSources().mobAttack(m), 2.0F);
                  Vec3 push = t.position().subtract(m.position());
                  push = new Vec3(push.x, 0.0, push.z);
                  if (push.lengthSqr() > 0.001) {
                     U.push(t, push.normalize().scale(0.5).add(0.0, 0.3, 0.0));
                  }

                  m.swing(InteractionHand.MAIN_HAND, true);
                  U.sound(m, SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 1.3F);
               }

               if (Siam.now % 20L == 0L) {
                  U.fx((ServerLevel)m.level(), ParticleTypes.ANGRY_VILLAGER, m.position().add(0.0, m.getBbHeight() + 0.3, 0.0), 1, 0.1, 0.0);
               }
            } else {
               double d = step(m, t, 0.16);
               if (Siam.now % 8L == 0L) {
                  U.fx((ServerLevel)m.level(), ParticleTypes.HEART, m.position().add(0.0, m.getBbHeight() + 0.2, 0.0), 1, 0.2, 0.0);
               }

               if (d < 1.6) {
                  if (w.wasAi) {
                     m.setNoAi(false);
                  }

                  birth(t, (Animal)m);
                  it.remove();
               }
            }
         } else {
            if (w.kind.equals("avenger")) {
               U.fx((ServerLevel)m.level(), ParticleTypes.POOF, m.position(), 10, 0.3, 0.05);
               Siam.kill(m);
            } else {
               if (w.wasAi) {
                  m.setNoAi(false);
               }

               if (t != null && w.kind.equals("love")) {
                  birth(t, (Animal)m);
               }
            }

            it.remove();
         }
      }

      for (Entry<UUID, UUID> en : new ArrayList<>(disguise.entrySet())) {
         LivingEntity o = Siam.living(en.getKey());
         Entity m = LinksA.Potato.find(en.getValue());
         Long until = disguiseUntil.get(en.getKey());
         if (o != null && m != null && m.level() == o.level() && (until == null || Siam.now <= until)) {
            m.setPos(o.getX(), o.getY(), o.getZ());
            m.setYRot(o.getYRot());
            if (m instanceof LivingEntity lm) {
               lm.setYHeadRot(o.getYHeadRot());
               lm.setYBodyRot(o.getYRot());
            }
         } else {
            undress(en.getKey());
            Siam.syncAll();
         }
      }
   }

   static void reset() {
      walkers.clear();
      disguise.clear();
      disguiseUntil.clear();
   }

   private Always2() {
   }

   static {
      String[][] t = new String[][]{
         {"cow", "корова", "коровы"},
         {"pig", "свинья", "свиньи"},
         {"chicken", "курица", "курицы"},
         {"sheep", "овца", "овцы"},
         {"rabbit", "кролик", "кролика"},
         {"horse", "лошадь", "лошади"},
         {"donkey", "осёл", "осла"},
         {"mule", "мул", "мула"},
         {"goat", "коза", "козы"},
         {"llama", "лама", "ламы"},
         {"cat", "кошка", "кошки"},
         {"wolf", "волк", "волка"},
         {"fox", "лиса", "лисы"},
         {"panda", "панда", "панды"},
         {"frog", "лягушка", "лягушки"},
         {"turtle", "черепаха", "черепахи"},
         {"bee", "пчела", "пчелы"},
         {"parrot", "попугай", "попугая"},
         {"mooshroom", "грибная корова", "грибной коровы"},
         {"camel", "верблюд", "верблюда"},
         {"armadillo", "броненосец", "броненосца"},
         {"axolotl", "аксолотль", "аксолотля"},
         {"sniffer", "нюхач", "нюхача"},
         {"ocelot", "оцелот", "оцелота"},
         {"polar_bear", "белый медведь", "белого медведя"},
         {"strider", "лавомерка", "лавомерки"}
      };

      for (String[] r : t) {
         RU.put(r[0], new String[]{r[1], r[2]});
      }

      walkers = new ArrayList<>();
      disguise = new HashMap<>();
      disguiseUntil = new HashMap<>();
   }

   private static final class Walker {
      UUID mob;
      UUID target;
      String kind;
      long until;
      long lastHit;
      boolean wasAi;

      private Walker() {
      }
   }
}
