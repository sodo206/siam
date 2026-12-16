package ru.siam;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class Always {
   public static final String[] RULES = new String[]{
      "§6Огниво / огненный шар §f— поджёг что-то, а вокруг близнеца вспыхивает огонь",
      "§9Ведро воды §f— вылил воду, а близнеца окатывает водой",
      "§fВыпил §lмолоко §f— близнец закапывается на 3 блока под землю",
      "§bБроня §f— надел ботинки, у близнеца пропали ступни. Поножи — ноги, нагрудник — тело и руки, шлем — голова",
      "§cНожницы §f— ударь близнеца ножницами, и он улетит на 100 блоков вверх",
      "§dАпгрейдер §f— проиграл в апгрейдере, а с близнецом случается что-то плохое"
   };
   public static final String[] RULES_EN = new String[]{
      "§6Flint and steel / fire charge §f— you light something, fire bursts around your twin",
      "§9Water bucket §f— you pour water, your twin gets soaked",
      "§fDrank §lmilk §f— your twin is buried 3 blocks underground",
      "§bArmor §f— you put on boots, your twin's feet vanish. Leggings — legs, chestplate — body and arms, helmet — head",
      "§cShears §f— hit your twin with shears and they fly 100 blocks up",
      "§dUpgrader §f— you lose in the upgrader and something bad happens to your twin"
   };

   public static String[] rules(String lang) {
      return I18n.EN.equals(lang) ? RULES_EN : RULES;
   }
   private static final Map<UUID, Map<Item, Integer>> used = new HashMap<>();
   private static final Item[] WATCH = new Item[]{Items.FLINT_AND_STEEL, Items.FIRE_CHARGE, Items.WATER_BUCKET, Items.MILK_BUCKET};
   private static final Map<UUID, Long> shearCd = new HashMap<>();
   private static final Map<UUID, Integer> lastMask = new HashMap<>();
   static final String[] BAD = new String[]{
      "ПОДЖОГ", "ЛАВА НА ГОЛОВУ", "ВОДА НА ГОЛОВУ", "ПОДКИНУЛО", "ВЗРЫВ", "УРОН", "ТОШНОТА", "СЛЕПОТА", "ЛЕВИТАЦИЯ", "УЛИТКА", "КРОШКА"
   };
   static final String[] BAD_EN = new String[]{
      "IGNITE", "LAVA ON YOUR HEAD", "WATER ON YOUR HEAD", "LAUNCHED UP", "EXPLOSION", "DAMAGE", "NAUSEA", "BLINDNESS", "LEVITATION", "SNAIL", "TINY"
   };
   static final String[] PART = new String[]{"голова", "тело", "ноги", "ступни"};
   static final String[] PART_EN = new String[]{"HEAD", "BODY", "LEGS", "FEET"};

   static String bad(int k, String lang) {
      return I18n.pick(lang, BAD[k], BAD_EN[k]);
   }

   static String part(int k, String lang) {
      return I18n.pick(lang, PART[k], PART_EN[k]);
   }

   public static void reset() {
      used.clear();
      shearCd.clear();
      lastMask.clear();
      Always2.reset();
   }

   static void chat(String ru, String en, Object... args) {
      U.chatAll("§d[Близнецы] §f" + ru, "§d[Twins] §f" + en, args);
   }

   /** Broadcast where every player gets its own language ({@code lang} is {@link I18n#RU} or {@link I18n#EN}). */
   static void chat(java.util.function.Function<String, String> make) {
      if (Siam.server != null) {
         for (ServerPlayer p : Siam.server.getPlayerList().getPlayers()) {
            String lang = I18n.lang(p);
            p.sendSystemMessage(Component.literal(I18n.pick(lang, "§d[Близнецы] §f", "§d[Twins] §f") + make.apply(lang)));
         }
      }
   }

   static void tick(Link.Ctx c) {
      for (LivingEntity e : new LivingEntity[]{c.a, c.b}) {
         if (e instanceof ServerPlayer p) {
            Map<Item, Integer> m = used.computeIfAbsent(p.getUUID(), k -> new HashMap<>());

            for (Item it : WATCH) {
               int n = p.getStats().getValue(Stats.ITEM_USED.get(it));
               Integer old = m.put(it, n);
               if (old != null && n > old) {
                  onUse(c, p, it);
               }
            }
         }
      }

      if (Siam.now % 5L == 0L) {
         syncParts(c);
      }

      Always2.tick(c);
   }

   static void onUse(Link.Ctx c, ServerPlayer p, Item it) {
      LivingEntity o = c.other(p);
      if (o != null) {
         if (it == Items.FLINT_AND_STEEL || it == Items.FIRE_CHARGE) {
            fireRing(p, o);
         } else if (it == Items.WATER_BUCKET) {
            splash(p, o);
         } else if (it == Items.MILK_BUCKET) {
            bury(p, o);
         }
      }
   }

   public static void fireRing(LivingEntity by, LivingEntity o) {
      ServerLevel l = (ServerLevel)o.level();
      BlockPos c = o.blockPosition();
      int placed = 0;

      for (int i = 0; i < 14; i++) {
         double a = i * Math.PI * 2.0 / 14.0;
         int dx = (int)Math.round(Math.cos(a) * 2.2);
         int dz = (int)Math.round(Math.sin(a) * 2.2);

         for (int dy = 1; dy >= -2; dy--) {
            BlockPos p = c.offset(dx, dy, dz);
            if (l.getBlockState(p).isAir() && l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP)) {
               l.setBlock(p, BaseFireBlock.getState(l, p), 11);
               placed++;
               break;
            }
         }
      }

      U.fx(l, ParticleTypes.FLAME, o.position().add(0.0, 1.0, 0.0), 40, 1.5, 0.05);
      U.sound(o, SoundEvents.FLINTANDSTEEL_USE, 2.0F, 0.8F);
      U.sound(o, SoundEvents.FIRECHARGE_USE, 2.0F, 1.0F);
      U.title(o, I18n.s(o, "§6§lОГОНЬ!", "§6§lFIRE!"), I18n.s(o, "§f%s что-то поджёг", "§f%s set something on fire", U.name(by)), 30);
      chat("%s поджёг огнивом — вокруг %s огонь", "%s used flint and steel — fire around %s", U.name(by), U.name(o));
   }

   public static void splash(LivingEntity by, LivingEntity o) {
      ServerLevel l = (ServerLevel)o.level();
      BlockPos c = o.blockPosition();
      List<BlockPos> put = new ArrayList<>();

      for (BlockPos p : new BlockPos[]{c.above(2), c.above(2).north(), c.above(2).south(), c.above(2).east(), c.above(2).west()}) {
         if (l.getBlockState(p).isAir()) {
            l.setBlock(p, Blocks.WATER.defaultBlockState(), 3);
            put.add(p);
         }
      }

      U.sound(o, SoundEvents.BUCKET_EMPTY, 2.0F, 0.8F);
      U.sound(o, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.0F, 1.0F);
      U.fx(l, ParticleTypes.SPLASH, o.position().add(0.0, 2.0, 0.0), 60, 1.2, 0.2);
      U.title(o, I18n.s(o, "§9§lПЛЮХ!", "§9§lSPLASH!"), I18n.s(o, "§f%s вылил ведро", "§f%s poured a bucket", U.name(by)), 30);
      chat("%s вылил ведро воды — %s окатило", "%s poured a bucket of water — %s got soaked", U.name(by), U.name(o));
      Siam.later(80, () -> {
         for (BlockPos px : put) {
            if (l.getBlockState(px).is(Blocks.WATER) && l.getFluidState(px).isSource()) {
               l.setBlock(px, Blocks.AIR.defaultBlockState(), 3);
            }
         }
      });
   }

   public static void bury(LivingEntity by, LivingEntity o) {
      ServerLevel l = (ServerLevel)o.level();
      BlockPos c = o.blockPosition();
      BlockPos to = c.below(3);
      if (to.getY() >= l.getMinY() + 3) {
         for (BlockPos p : new BlockPos[]{to, to.above()}) {
            BlockState st = l.getBlockState(p);
            if (st.is(Blocks.BEDROCK) || l.getBlockEntity(p) != null) {
               return;
            }
         }

         l.setBlock(to, Blocks.AIR.defaultBlockState(), 3);
         l.setBlock(to.above(), Blocks.AIR.defaultBlockState(), 3);
         U.fx(l, new BlockParticleOption(ParticleTypes.BLOCK, l.getBlockState(c.below())), o.position(), 40, 0.5, 0.1);
         U.tp(o, to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
         U.sound(o, SoundEvents.GRAVEL_BREAK, 2.0F, 0.6F);
         U.sound(o, SoundEvents.ROOTED_DIRT_BREAK, 2.0F, 0.6F);
         U.title(o, I18n.s(o, "§6§lЗАКОПАЛИ!", "§6§lBURIED!"), I18n.s(o, "§f%s выпил молоко", "§f%s drank milk", U.name(by)), 40);
         chat("%s выпил молоко — %s закопан на 3 блока", "%s drank milk — %s is buried 3 blocks down", U.name(by), U.name(o));
      }
   }

   static InteractionResult onAttack(Link.Ctx c, ServerPlayer p, Entity target) {
      if (!c.inPair(target) || target.getUUID().equals(p.getUUID()) || !p.getMainHandItem().is(Items.SHEARS)) {
         return InteractionResult.PASS;
      }

      if (target instanceof LivingEntity t) {
         Long cd = shearCd.get(p.getUUID());
         if (cd != null && Siam.now - cd < 60L) {
            return InteractionResult.PASS;
         }

         shearCd.put(p.getUUID(), Siam.now);
         shears(p, t);
         p.getMainHandItem().hurtAndBreak(1, p, EquipmentSlot.MAINHAND);
         return InteractionResult.FAIL;
      } else {
         return InteractionResult.PASS;
      }
   }

   public static void shears(LivingEntity by, LivingEntity t) {
      U.sound(t, SoundEvents.SHEEP_SHEAR, 2.0F, 0.7F);
      U.sound(t, SoundEvents.FIREWORK_ROCKET_LAUNCH, 3.0F, 0.5F);
      U.fx((ServerLevel)t.level(), ParticleTypes.EXPLOSION, t.position(), 3, 0.3, 0.0);
      Fly.rocket(t, 100.0, 22, ParticleTypes.CLOUD, ParticleTypes.FIREWORK, e -> {
         U.vel(e, Vec3.ZERO);
         U.title(e, I18n.s(e, "§c§l100 БЛОКОВ", "§c§l100 BLOCKS"), I18n.s(e, "§fА теперь вниз", "§fAnd now, down"), 30);
      });
      Siam.later(2, () -> Siam.unsafe(t));
      U.title(t, I18n.s(t, "§c§lНОЖНИЦЫ!", "§c§lSNIP!"), I18n.s(t, "§f%s тебя чикнул", "§f%s snipped you", U.name(by)), 25);
      chat("%s ударил ножницами — %s улетает на 100 блоков вверх", "%s hit with shears — %s flies 100 blocks up", U.name(by), U.name(t));
   }

   public static void onUpgraderLose(ServerPlayer p) {
      Link.Ctx c = Siam.ctx();
      if (c.a != null && c.b != null && c.inPair(p)) {
         LivingEntity o = c.other(p);
         Siam.later(2, () -> upgraderBad(p, o, U.RNG.nextInt(BAD.length)));
      }
   }

   public static void upgraderBad(LivingEntity by, LivingEntity o, int k) {
      ServerLevel l = (ServerLevel)o.level();
      BlockPos head = o.blockPosition().above(2);
      switch (k) {
         case 0:
            o.igniteForSeconds(6.0F);
            break;
         case 1:
            if (l.getBlockState(head).isAir()) {
               l.setBlock(head, Blocks.LAVA.defaultBlockState(), 3);
               Siam.later(30, () -> {
                  if (l.getBlockState(head).is(Blocks.LAVA)) {
                     l.setBlock(head, Blocks.AIR.defaultBlockState(), 3);
                  }
               });
            } else {
               o.igniteForSeconds(6.0F);
            }
            break;
         case 2:
            if (l.getBlockState(head).isAir()) {
               l.setBlock(head, Blocks.WATER.defaultBlockState(), 3);
               Siam.later(40, () -> {
                  if (l.getBlockState(head).is(Blocks.WATER)) {
                     l.setBlock(head, Blocks.AIR.defaultBlockState(), 3);
                  }
               });
            }
            break;
         case 3:
            Siam.safe(o, 100);
            U.vel(o, new Vec3(0.0, 1.6, 0.0));
            break;
         case 4:
            U.boom(l, o.position(), 2.0F);
            o.hurtServer(l, l.damageSources().explosion(null, null), 4.0F);
            double a = U.RNG.nextDouble() * Math.PI * 2.0;
            U.vel(o, new Vec3(Math.cos(a) * 0.8, 0.8, Math.sin(a) * 0.8));
            break;
         case 5:
            o.hurtServer(l, l.damageSources().magic(), 5.0F);
            break;
         case 6:
            o.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 240, 0));
            break;
         case 7:
            o.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 160, 0));
            break;
         case 8:
            o.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 80, 1));
            Siam.safe(o, 300);
            break;
         case 9:
            o.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 300, 3));
            break;
         case 10:
            U.scale(o, "upg_small", 0.25);
            Siam.later(300, () -> {
               LivingEntity o2 = Siam.living(o.getUUID());
               if (o2 != null) {
                  U.unattr(o2, Attributes.SCALE, "upg_small");
               }
            });
      }

      U.sound(o, SoundEvents.WITCH_CELEBRATE, 1.5F, 0.8F);
      U.fx(l, ParticleTypes.WITCH, o.position().add(0.0, 1.0, 0.0), 25, 0.5, 0.1);
      U.title(o, "§d§l" + bad(k, I18n.lang(o)), I18n.s(o, "§f%s проиграл в апгрейдере", "§f%s lost in the upgrader", U.name(by)), 40);
      chat(
         lang -> U.name(by)
            + I18n.pick(lang, " проиграл в апгрейдере — у ", " lost in the upgrader — ")
            + U.name(o)
            + ": "
            + bad(k, lang).toLowerCase()
      );
   }

   static int mask(LivingEntity e) {
      int m = 0;
      if (!e.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
         m |= 1;
      }

      if (!e.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
         m |= 2;
      }

      if (!e.getItemBySlot(EquipmentSlot.LEGS).isEmpty()) {
         m |= 4;
      }

      if (!e.getItemBySlot(EquipmentSlot.FEET).isEmpty()) {
         m |= 8;
      }

      return m;
   }

   static void syncParts(Link.Ctx c) {
      Map<UUID, Integer> parts = new HashMap<>();
      boolean changed = false;

      for (LivingEntity e : new LivingEntity[]{c.a, c.b}) {
         LivingEntity o = c.other(e);
         int m = mask(o);
         parts.put(e.getUUID(), m);
         Integer old = lastMask.put(e.getUUID(), m);
         if (old == null || old != m) {
            changed = true;
            int added = old == null ? 0 : m & ~old;

            for (int i = 0; i < 4; i++) {
               if ((added & 1 << i) != 0) {
                  int slot = i;
                  U.title(
                     e,
                     I18n.s(e, "§b§lПРОПАЛА %s!", "§b§l%s IS GONE!", part(i, I18n.lang(e)).toUpperCase()),
                     I18n.s(e, "§f%s надел броню", "§f%s put on armor", U.name(o)),
                     30
                  );
                  U.sound(e, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.5F, 1.2F);
                  chat(
                     lang -> U.name(o)
                        + I18n.pick(lang, " надел броню — у ", " put on armor — ")
                        + U.name(e)
                        + I18n.pick(lang, " пропала ", " lost their ")
                        + part(slot, lang).toLowerCase()
                  );
               }
            }
         }
      }

      if (changed && Siam.server != null) {
         SNet.Parts pk = new SNet.Parts(new ArrayList<>(parts.keySet()), parts.keySet().stream().map(parts::get).toList());

         for (ServerPlayer p : Siam.server.getPlayerList().getPlayers()) {
            SNet.send(p, pk);
         }
      }
   }

   public static void resendParts() {
      lastMask.clear();
   }

   private Always() {
   }
}
