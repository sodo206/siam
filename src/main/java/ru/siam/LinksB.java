package ru.siam;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet.Named;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.chicken.ChickenSoundVariant;
import net.minecraft.world.entity.animal.chicken.ChickenSoundVariants.SoundSet;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DamageResistant;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class LinksB {
   private LinksB() {
   }

   static final class Balloon extends Link {
      static final String KIND = "pump";
      static final int POP = 10;
      int size;
      int lastFood = -1;
      int pops;

      Balloon() {
         super(
            "balloon",
            "Воздушный шарик",
            "Balloon",
            "Ешь! Ты всегда голоден. Каждый кусок надувает {V}. Надуешь до конца — лопнет.",
            "Eat! You are always hungry. Every bite inflates {V}. Fill it up and it pops.",
            "Каждый кусок, который съест {M}, надувает ТЕБЯ. Лопнешь.",
            "Every bite {M} takes inflates YOU. You will pop."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.size = 0;
         this.lastFood = -1;
         this.pops = 0;
         if (c.m != null) {
            Items2.give(
                c.m,
                Items2.make(
                   Items.DRIED_KELP,
                   64,
                   "pump",
                   I18n.s(c.m, "§d§lНадувалка", "§d§lPump"),
                   I18n.s(c.m, "§7Съешь — %s надуется", "§7Eat it — %s inflates", c.vn())
                )
             );
         }
      }

      @Override
      public void tick(Link.Ctx c) {
         LivingEntity v = c.v;
         if (v != null) {
            U.scale(v, "balloon", 1.0 + this.size * 0.22);
            if (this.size >= 6) {
               v.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 25, 0, false, false));
               Siam.safe(v, 200);
            } else if (this.size >= 3) {
               v.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 25, 0, false, false));
            }
         }

         if (c.m instanceof ServerPlayer m) {
            FoodData fd = m.getFoodData();
            int f = fd.getFoodLevel();
            if (this.lastFood >= 0 && f > this.lastFood) {
               this.bite(c);
            }

            if (f > 15) {
               fd.setFoodLevel(15);
               fd.setSaturation(0.0F);
               f = 15;
            }

            this.lastFood = f;
         }
      }

      void bite(Link.Ctx c) {
         LivingEntity v = c.v;
         if (v != null) {
            this.size++;
            U.sound(v, SoundEvents.PUFFER_FISH_BLOW_UP, 2.0F, 1.4F - this.size * 0.08F);
            U.fx((ServerLevel)v.level(), ParticleTypes.CLOUD, v.position().add(0.0, v.getBbHeight() / 2.0F, 0.0), 8, v.getBbWidth() * 0.6, 0.02);
            String bar = "§d" + "●".repeat(this.size) + "§7" + "○".repeat(Math.max(0, 10 - this.size));
            U.bar(v, I18n.s(v, "§dТы надуваешься! ", "§dYou are inflating! ") + bar);
            U.bar(c.m, I18n.s(c.m, "§dНадуто: ", "§dInflated: ") + bar);
            if (this.size >= 10) {
               this.pop(c);
            }
         }
      }

      void pop(Link.Ctx c) {
         LivingEntity v = c.v;
         this.size = 0;
         this.pops++;
         U.unattr(v, Attributes.SCALE, "balloon");
         v.removeEffect(MobEffects.LEVITATION);
         ServerLevel l = (ServerLevel)v.level();
         Vec3 p = v.position().add(0.0, 1.5, 0.0);
         U.confetti(l, p, 120);
         U.fx(l, ParticleTypes.EXPLOSION, p, 4, 1.0, 0.0);
         U.sound(v, SoundEvents.PUFFER_FISH_BLOW_OUT, 3.0F, 0.6F);
         U.sound(v, SoundEvents.FIREWORK_ROCKET_BLAST, 3.0F, 1.6F);
         Siam.safe(v, 260);
         double a = U.RNG.nextDouble() * Math.PI * 2.0;
         U.vel(v, new Vec3(Math.cos(a) * 0.8, 1.7, Math.sin(a) * 0.8));
         Fly.spin(v, 60);
         U.title(v, I18n.s(v, "§d§lПУФ!", "§d§lPOOF!"), I18n.s(v, "§fТы лопнул", "§fYou popped"), 40);
         U.title(c.m, I18n.s(c.m, "§d§lЛОПНУЛ!", "§d§lPOPPED!"), I18n.s(c.m, "§f%s улетел", "§f%s flew away", c.vn()), 40);
      }

      @Override
      public void end(Link.Ctx c) {
         for (LivingEntity e : new LivingEntity[]{c.a, c.b}) {
            if (e != null) {
               U.unattr(e, Attributes.SCALE, "balloon");
               e.removeEffect(MobEffects.LEVITATION);
            }
         }

         Items2.removeAll(c.a, "pump");
         Items2.removeAll(c.b, "pump");
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         String bar = "§d" + "●".repeat(this.size) + "§7" + "○".repeat(Math.max(0, 10 - this.size));
         return (c.isM(p) ? I18n.s(p, "§dЕшь! ", "§dEat! ") : I18n.s(p, "§dТы шарик ", "§dYou are a balloon ")) + bar + I18n.s(p, " §7лопнул: ", " §7popped: ") + this.pops;
      }
   }

   static final class Catapult extends Link {
      int lastJumps = -1;
      int cd;
      int count;

      Catapult() {
         super(
            "catapult",
            "Катапульта",
            "Catapult",
            "Прыгнешь — {V} взлетит на 20 блоков!",
            "You jump — {V} is launched 20 blocks up!",
            "Каждый прыжок {M} подбрасывает ТЕБЯ на 20 блоков.",
            "Every jump {M} makes throws YOU 20 blocks up."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.lastJumps = -1;
         this.cd = 0;
         this.count = 0;
      }

      @Override
      public void tick(Link.Ctx c) {
         if (this.cd > 0) {
            this.cd--;
         }

         if (c.v != null) {
            U.attr(c.v, Attributes.FALL_DAMAGE_MULTIPLIER, "catapult", -0.7, Operation.ADD_MULTIPLIED_TOTAL);
         }

         if (c.m instanceof ServerPlayer m) {
            int var4 = m.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP));
            if (this.lastJumps < 0) {
               this.lastJumps = var4;
            }

            if (var4 > this.lastJumps) {
               this.lastJumps = var4;
               if (this.cd == 0 && c.v != null) {
                  this.launch(c);
               }
            }
         }
      }

      void launch(Link.Ctx c) {
         this.cd = 12;
         this.count++;
         LivingEntity v = c.v;
         U.vel(v, new Vec3(0.0, 2.0, 0.0));
         U.fx((ServerLevel)v.level(), ParticleTypes.CLOUD, v.position(), 20, 0.5, 0.05);
         U.sound(v, SoundEvents.PISTON_EXTEND, 2.0F, 0.7F);
         U.sound(v, SoundEvents.SLIME_JUMP, 2.0F, 0.6F);
         U.sound(c.m, SoundEvents.SLIME_JUMP_SMALL, 1.0F, 1.4F);
         U.bar(v, I18n.s(v, "§e§lВЖУХ! §f%s прыгнул", "§e§lWHOOSH! §f%s jumped", c.mn()));
      }

      @Override
      public void end(Link.Ctx c) {
         U.unattr(c.a, Attributes.FALL_DAMAGE_MULTIPLIER, "catapult");
         U.unattr(c.b, Attributes.FALL_DAMAGE_MULTIPLIER, "catapult");
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         return c.isM(p)
            ? I18n.s(p, "§eПрыгай! §fЗапусков %s: %d", "§eJump! §fLaunches of %s: %d", c.vn(), this.count)
            : I18n.s(p, "§eЗапусков: §f%d §7— следи за %s", "§eLaunches: §f%d §7— watch %s", this.count, c.mn());
      }
   }

   static final class Fool extends Link {
      boolean inside;
      Vec3 lastGround;

      Fool() {
         super(
            "fool",
            "Бессмертный дурак",
            "Immortal Fool",
            "Ты БЕССМЕРТЕН! Весь твой урон получает {V}. Прыгай в лаву, с обрыва, в кактус!",
            "You are IMMORTAL! All your damage goes to {V}. Jump into lava, off a cliff, into a cactus!",
            "Весь урон {M} получаешь ТЫ. А он бессмертен. Молись.",
            "YOU take all of {M}'s damage. And they are immortal. Pray."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.lastGround = null;
      }

      @Override
      public boolean allowDamage(Link.Ctx c, LivingEntity e, DamageSource src, float amount) {
         if (c.isM(e) && !this.inside) {
            LivingEntity v = c.v;
            if (v != null && v.isAlive() && !(v instanceof ServerPlayer vp && (vp.isCreative() || vp.isSpectator()))) {
               this.inside = true;

               try {
                  v.invulnerableTime = 0;
                  v.hurtServer((ServerLevel)v.level(), src, amount);
                  if (src.is(DamageTypeTags.IS_FIRE)) {
                     v.igniteForSeconds(3.0F);
                  }

                  U.fx((ServerLevel)v.level(), ParticleTypes.DAMAGE_INDICATOR, v.position().add(0.0, 1.2, 0.0), 4, 0.3, 0.1);
                  U.bar(v, I18n.s(v, "§cОЙ! §f%s получил урон — а больно тебе", "§cOUCH! §f%s took damage — but it hurts you", U.name(e)));
               } finally {
                  this.inside = false;
               }
            }

            if (c.t % 2 == 0) {
               U.fx((ServerLevel)e.level(), ParticleTypes.TOTEM_OF_UNDYING, e.position().add(0.0, 1.0, 0.0), 3, 0.3, 0.2);
            }

            U.bar(e, I18n.s(e, "§a+0 урона §7— больно %s", "§a+0 damage §7— %s feels it", U.name(v)));
            return false;
         } else {
            return true;
         }
      }

      @Override
      public void tick(Link.Ctx c) {
         LivingEntity m = c.m;
         if (m != null) {
            if (m.onGround() && c.t % 20 == 0) {
               this.lastGround = m.position();
            }

            if (m.getY() < m.level().getMinY() - 20 && this.lastGround != null) {
               U.tp(m, this.lastGround.x, this.lastGround.y + 1.0, this.lastGround.z);
            }

            if (m.getAirSupply() < 0) {
               m.setAirSupply(0);
            }
         }
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         return c.isM(p)
            ? I18n.s(p, "§aТы бессмертен. §fБольно — %s", "§aYou are immortal. §fIt hurts — %s", c.vn())
            : I18n.s(p, "§cТвоё здоровье тратит %s", "§cYour health is spent by %s", c.mn());
      }
   }

   static final class HomeRun extends Link {
      static final String KIND = "bat";
      int cd;
      int hits;

      HomeRun() {
         super(
            "homerun",
            "Хоум-ран",
            "Home Run",
            "Ударь {V} — и он улетит на 100 блоков с салютом!",
            "Hit {V} and they fly 100 blocks with fireworks!",
            "Не подпускай {M} к себе. Один удар — и ты летишь на 100 блоков.",
            "Don't let {M} near you. One hit and you fly 100 blocks."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.cd = 0;
         this.hits = 0;
         if (c.m != null && !Items2.has(c.m, "bat")) {
            Items2.give(
               c.m,
               Items2.make(
                  Items.STICK,
                  1,
                  "bat",
                  I18n.s(c.m, "§6§lБейсбольная бита", "§6§lBaseball Bat"),
                  I18n.s(c.m, "§7Бей %s", "§7Hit %s", c.vn())
               )
            );
         }
      }

      @Override
      public void tick(Link.Ctx c) {
         if (this.cd > 0) {
            this.cd--;
         }
      }

      @Override
      public InteractionResult onAttack(Link.Ctx c, ServerPlayer p, Entity target) {
         if (c.isM(p) && c.isV(target) && this.cd <= 0) {
            this.hit(c, p);
            return InteractionResult.PASS;
         } else {
            return InteractionResult.PASS;
         }
      }

      void hit(Link.Ctx c, LivingEntity p) {
         LivingEntity v = c.v;
         this.cd = 80;
         this.hits++;
         ServerLevel l = (ServerLevel)v.level();
         Vec3 look = p.getLookAngle();
         look = new Vec3(look.x, 0.0, look.z);
         look = look.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : look.normalize();
         Vec3 dest = v.position().add(look.scale(100.0));
         BlockPos bp = BlockPos.containing(dest);
         double y = l.hasChunk(bp.getX() >> 4, bp.getZ() >> 4) ? l.getHeight(Types.MOTION_BLOCKING, bp.getX(), bp.getZ()) : v.getY();
         dest = new Vec3(dest.x, y, dest.z);
         U.sound(v, SoundEvents.ANVIL_LAND, 2.0F, 1.8F);
         U.sound(v, SoundEvents.PLAYER_ATTACK_CRIT, 2.0F, 0.7F);
         U.sound(v, SoundEvents.FIREWORK_ROCKET_LAUNCH, 3.0F, 1.0F);
         U.fx(l, ParticleTypes.EXPLOSION, v.position().add(0.0, 1.0, 0.0), 3, 0.3, 0.0);
         U.title(p, I18n.s(p, "§6§lХОУМ-РАН!", "§6§lHOME RUN!"), I18n.s(p, "§f%s улетает на 100 блоков", "§f%s flies 100 blocks away", c.vn()), 40);
         U.title(v, I18n.s(v, "§6§lХОУМ-РАН!", "§6§lHOME RUN!"), I18n.s(v, "§fТы летишь на 100 блоков", "§fYou are flying 100 blocks"), 40);
         int T = Fly.arcTime(v.position(), dest, 60, 1.4);
         Fly.launchArc(v, dest, T, ParticleTypes.FIREWORK, ParticleTypes.END_ROD, e -> {
            ServerLevel el = (ServerLevel)e.level();
            U.confetti(el, e.position().add(0.0, 2.0, 0.0), 70);
            Siam.later(6, () -> U.confetti(el, e.position().add(0.0, 5.0, 0.0), 50));
            Siam.later(12, () -> U.confetti(el, e.position().add(2.0, 3.0, 1.0), 50));
            U.title(e, I18n.s(e, "§6§lПРИЗЕМЛЕНИЕ!", "§6§lLANDING!"), I18n.s(e, "§f100 блоков", "§f100 blocks"), 30);
         });
      }

      @Override
      public void end(Link.Ctx c) {
         Items2.removeAll(c.a, "bat");
         Items2.removeAll(c.b, "bat");
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         if (!c.isM(p)) {
            return I18n.s(p, "§cБеги от %s! §fХоум-ранов: %d", "§cRun from %s! §fHome runs: %d", c.mn(), this.hits);
         } else {
            return this.cd > 0
               ? I18n.s(p, "§7Бита остывает...", "§7The bat is cooling down...")
               : I18n.s(p, "§6Бей %s! §fХоум-ранов: %d", "§6Hit %s! §fHome runs: %d", c.vn(), this.hits);
         }
      }
   }

   static final class Remote extends Link {
      static final String KIND = "remote";
      static final String[] NAMES = new String[]{"ПОДКИНУТЬ", "УМЕНЬШИТЬ", "ЗАКРУТИТЬ", "ВЫРОНИТЬ ВСЁ", "ДОЖДЬ ИЗ КУРИЦ", "КО МНЕ!", "МОЛНИЯ", "ЛУНА"};
      static final String[] NAMES_EN = new String[]{"LAUNCH", "SHRINK", "SPIN", "DROP EVERYTHING", "CHICKEN RAIN", "TO ME!", "LIGHTNING", "MOON"};

      static String btn(int k, String lang) {
         return I18n.pick(lang, NAMES[k], NAMES_EN[k]);
      }
      int last = -1;
      long readyAt;
      final List<UUID> chickens = new ArrayList<>();

      Remote() {
         super(
            "remote",
            "Пульт от друга",
            "Friend Remote",
            "У тебя пульт от {V}! ПКМ — случайная кнопка. Перезарядка 15 секунд.",
            "You have a remote for {V}! Right-click for a random button. 15 second cooldown.",
            "У {M} пульт от тебя. Он может нажать что угодно.",
            "{M} has a remote for you. They can press anything."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.readyAt = 0L;
         this.chickens.clear();
         this.ensure(c);
      }

      void ensure(Link.Ctx c) {
         if (c.m != null && !Items2.has(c.m, "remote")) {
            Items2.give(
               c.m,
               Items2.make(
                  Items.RECOVERY_COMPASS,
                  1,
                  "remote",
                  I18n.s(c.m, "§c§lПульт от %s", "§c§lRemote for %s", c.vn()),
                  I18n.s(c.m, "§7ПКМ — нажать случайную кнопку", "§7Right-click to press a random button"),
                  I18n.s(c.m, "§7Перезарядка 15 секунд", "§715 second cooldown")
               )
            );
         }
      }

      @Override
      public void tick(Link.Ctx c) {
         if (c.t % 100 == 0) {
            this.ensure(c);
         }
      }

      @Override
      public InteractionResult onUseItem(Link.Ctx c, ServerPlayer p, ItemStack stack) {
         if (!Items2.is(stack, "remote")) {
            return InteractionResult.PASS;
         }

         if (!c.isM(p)) {
            return InteractionResult.FAIL;
         }

         if (Siam.now < this.readyAt) {
            U.bar(p, I18n.s(p, "§7Пульт перезаряжается: %d с", "§7Remote recharging: %d s", (this.readyAt - Siam.now) / 20L));
            return InteractionResult.FAIL;
         }

         this.readyAt = Siam.now + 300L;
         p.getCooldowns().addCooldown(stack, 300);

         int k;
         do {
            k = U.RNG.nextInt(NAMES.length);
         } while (k == this.last);

         this.last = k;
         this.press(c, p, k);
         return InteractionResult.SUCCESS;
      }

      void press(Link.Ctx c, LivingEntity m, int k) {
         LivingEntity v = c.v;
         if (v != null) {
            ServerLevel l = (ServerLevel)v.level();
            U.sound(m, SoundEvents.STONE_BUTTON_CLICK_ON, 1.0F, 1.0F);
            U.bar(m, I18n.s(m, "§aНажата кнопка: §f§l%s", "§aButton pressed: §f§l%s", btn(k, I18n.lang(m))));
            U.title(v, "§c§l" + btn(k, I18n.lang(v)), I18n.s(v, "§f%s нажал на пульт", "§f%s pressed the remote", U.name(m)), 30);
            U.fx(l, ParticleTypes.ELECTRIC_SPARK, v.position().add(0.0, 1.0, 0.0), 20, 0.4, 0.2);
            switch (k) {
               case 0:
                  Siam.safe(v, 160);
                  U.vel(v, new Vec3(0.0, 2.3, 0.0));
                  U.sound(v, SoundEvents.FIREWORK_ROCKET_LAUNCH, 2.0F, 0.8F);
                  break;
               case 1:
                  U.scale(v, "remote_small", 0.2);
                  U.sound(v, SoundEvents.PUFFER_FISH_BLOW_OUT, 2.0F, 1.6F);
                  Siam.later(300, () -> {
                     LivingEntity v2 = Siam.living(v.getUUID());
                     if (v2 != null) {
                        U.unattr(v2, Attributes.SCALE, "remote_small");
                        U.sound(v2, SoundEvents.PUFFER_FISH_BLOW_UP, 2.0F, 0.8F);
                     }
                  });
                  break;
               case 2:
                  Fly.spin(v, 100);
                  U.sound(v, SoundEvents.TRIDENT_RIPTIDE_3, 2.0F, 1.0F);
                  break;
               case 3:
                  if (v instanceof ServerPlayer vp) {
                     Inventory inv = vp.getInventory();
                     List<Integer> slots = new ArrayList<>();

                     for (int i = 0; i < 9; i++) {
                        if (!inv.getItem(i).isEmpty()) {
                           slots.add(i);
                        }
                     }

                     if (!inv.getItem(40).isEmpty()) {
                        slots.add(40);
                     }

                     for (int i : slots) {
                        ItemStack s = inv.getItem(i);
                        inv.setItem(i, ItemStack.EMPTY);
                        ItemEntity ie = new ItemEntity(l, v.getX(), v.getEyeY() - 0.3, v.getZ(), s);
                        double a = U.RNG.nextDouble() * Math.PI * 2.0;
                        ie.setDeltaMovement(Math.cos(a) * 0.35, 0.35, Math.sin(a) * 0.35);
                        ie.setPickUpDelay(30);
                        l.addFreshEntity(ie);
                     }
                  }

                  U.sound(v, (SoundEvent)SoundEvents.ITEM_BREAK.value(), 1.5F, 0.6F);
                  break;
               case 4:
                  for (int i = 0; i < 18; i++) {
                     int d = i * 2;
                     Siam.later(
                        d,
                        () -> {
                           LivingEntity v2 = Siam.living(v.getUUID());
                           if (v2 != null) {
                              var ch = (Chicken)EntityType.CHICKEN.create((ServerLevel)v2.level(), EntitySpawnReason.COMMAND);
                              if (ch != null) {
                                 ch.snapTo(
                                    v2.getX() + U.RNG.nextGaussian() * 2.5,
                                    v2.getY() + 10.0 + U.RNG.nextInt(5),
                                    v2.getZ() + U.RNG.nextGaussian() * 2.5,
                                    U.RNG.nextFloat() * 360.0F,
                                    0.0F
                                 );
                                 v2.level().addFreshEntity(Siam.tmp(ch));
                                 this.chickens.add(ch.getUUID());
                                 U.sound(
                                    ch,
                                    ((ChickenSoundVariant)SoundEvents.CHICKEN_SOUNDS.get(SoundSet.CLASSIC)).adultSounds().hurtSound(),
                                    1.0F,
                                    1.0F + U.RNG.nextFloat() * 0.5F
                                 );
                              }
                           }
                        }
                     );
                  }
                  break;
               case 5:
                  Vec3 look = m.getLookAngle();
                  look = new Vec3(look.x, 0.0, look.z).normalize();
                  Vec3 to = m.position().add(look.scale(2.0));
                  U.fx(l, ParticleTypes.PORTAL, v.position().add(0.0, 1.0, 0.0), 40, 0.4, 0.5);
                  U.tpLook(v, to.x, m.getY(), to.z, m.getYRot() + 180.0F, 0.0F);
                  U.sound(v, SoundEvents.ENDERMAN_TELEPORT, 2.0F, 1.0F);
                  break;
               case 6:
                  LightningBolt b = (LightningBolt)EntityType.LIGHTNING_BOLT.create(l, EntitySpawnReason.COMMAND);
                  if (b != null) {
                     b.setVisualOnly(true);
                     b.snapTo(v.getX(), v.getY(), v.getZ());
                     l.addFreshEntity(b);
                  }

                  U.vel(v, new Vec3(0.0, 0.8, 0.0));
                  Siam.safe(v, 60);
                  break;
               case 7:
                  U.attr(v, Attributes.GRAVITY, "remote_moon", -0.83, Operation.ADD_MULTIPLIED_TOTAL);
                  U.attr(v, Attributes.JUMP_STRENGTH, "remote_moon", 0.6, Operation.ADD_MULTIPLIED_TOTAL);
                  U.sound(v, SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 0.5F);
                  Siam.safe(v, 340);
                  Siam.later(300, () -> {
                     LivingEntity v2 = Siam.living(v.getUUID());
                     if (v2 != null) {
                        U.unattr(v2, Attributes.GRAVITY, "remote_moon");
                        U.unattr(v2, Attributes.JUMP_STRENGTH, "remote_moon");
                     }
                  });
            }
         }
      }

      @Override
      public void end(Link.Ctx c) {
         Items2.removeAll(c.a, "remote");
         Items2.removeAll(c.b, "remote");

         for (UUID u : this.chickens) {
            Entity e = LinksA.Potato.find(u);
            if (e != null) {
               Siam.kill(e);
            }
         }

         this.chickens.clear();
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         if (!c.isM(p)) {
            return I18n.s(p, "§cУ %s пульт от тебя", "§c%s has a remote for you", c.mn());
         } else {
            return Siam.now >= this.readyAt
               ? I18n.s(p, "§aПульт готов! §fПКМ", "§aRemote ready! §fRight-click")
               : I18n.s(p, "§7Пульт: перезарядка §f%d с", "§7Remote: recharging §f%d s", (this.readyAt - Siam.now) / 20L);
         }
      }
   }

   static final class Shadow extends Link {
      final ArrayDeque<Vec3> trail = new ArrayDeque<>();
      boolean wasSwing;

      Shadow() {
         super(
            "shadow",
            "Тень",
            "Shadow",
            "{V} — твоя тень. Куда ты — туда и он. Даже в пропасть. Даже в лаву.",
            "{V} is your shadow. Wherever you go, they follow. Even into the void. Even into lava.",
            "Ты — тень {M}. Ты больше не управляешь собой.",
            "You are {M}'s shadow. You no longer control yourself."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.trail.clear();
      }

      Vec3 target(Link.Ctx c) {
         LivingEntity m = c.m;
         double need = 2.0 * Math.max(0.5, m.getScale());
         Vec3 prev = m.position();
         double acc = 0.0;
         Iterator<Vec3> it = this.trail.descendingIterator();

         while (it.hasNext()) {
            Vec3 p = it.next();
            acc += p.distanceTo(prev);
            prev = p;
            if (acc >= need) {
               return p;
            }
         }

         Vec3 look = m.getLookAngle();
         Vec3 var11 = new Vec3(look.x, 0.0, look.z);
         Vec3 var12 = var11.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : var11.normalize();
         return m.position().subtract(var12.scale(need));
      }

      @Override
      public void tick(Link.Ctx c) {
         LivingEntity m = c.m;
         LivingEntity v = c.v;
         if (m != null && v != null) {
            if (m.level() == v.level()) {
               if (this.trail.isEmpty() || this.trail.peekLast().distanceToSqr(m.position()) > 0.0025) {
                  this.trail.addLast(m.position());
               }

               while (this.trail.size() > 200) {
                  this.trail.removeFirst();
               }

               U.attr(v, Attributes.GRAVITY, "shadow", -1.0, Operation.ADD_MULTIPLIED_TOTAL);
               Vec3 t = this.target(c);
               Vec3 d = t.subtract(v.position());
               if (d.length() > 6.0) {
                  U.tp(v, t.x, t.y, t.z);
               } else {
                  if (d.length() > 1.6) {
                     d = d.normalize().scale(1.6);
                  }

                  U.vel(v, d);
               }

               if (c.t % 3 == 0) {
                  U.fx((ServerLevel)v.level(), ParticleTypes.SMOKE, v.position().add(0.0, 0.2, 0.0), 2, 0.2, 0.0);
               }

               boolean sw = m.swinging;
               if (sw && !this.wasSwing) {
                  v.swing(InteractionHand.MAIN_HAND, true);
               }

               this.wasSwing = sw;
            }
         }
      }

      @Override
      public boolean allowDamage(Link.Ctx c, LivingEntity e, DamageSource src, float amount) {
         if (c.isM(e) && src.is(DamageTypeTags.IS_FALL) && c.v != null) {
            UUID vid = c.v.getUUID();
            Siam.later(10, () -> {
               LivingEntity v = Siam.living(vid);
               if (v != null) {
                  v.invulnerableTime = 0;
                  v.hurtServer((ServerLevel)v.level(), v.damageSources().fall(), amount);
               }
            });
         }

         return true;
      }

      @Override
      public void end(Link.Ctx c) {
         U.unattr(c.a, Attributes.GRAVITY, "shadow");
         U.unattr(c.b, Attributes.GRAVITY, "shadow");
         this.trail.clear();
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         return c.isM(p)
            ? I18n.s(p, "§8%s — твоя тень. §fВеди его куда хочешь", "§8%s is your shadow. §fLead them wherever you want", c.vn())
            : I18n.s(p, "§8Ты — тень %s. §fНе сопротивляйся", "§8You are %s's shadow. §fDon't resist", c.mn());
      }
   }

   static final class Voodoo extends Link {
      static final String KIND = "doll";
      final Map<UUID, double[]> dolls = new HashMap<>();

      Voodoo() {
         super(
            "voodoo",
            "Кукла Вуду",
            "Voodoo Doll",
            "У тебя кукла {V}! Брось её (Q) в лаву — горит. В воду — тонет. С обрыва — падает. ПКМ — шлёпнуть.",
            "You have a {V} doll! Drop it (Q) into lava — it burns. Into water — it sinks. Off a cliff — it falls. Right-click to slap.",
            "У {M} кукла Вуду. Это ты. Держись подальше от лавы.",
            "{M} has a voodoo doll. It is you. Stay away from lava."
         );
      }

      ItemStack doll(Link.Ctx c) {
         ItemStack s = Items2.head(c.v);
         ItemStack named = Items2.make(
            Items.PLAYER_HEAD,
            1,
            "doll",
            I18n.s(c.m, "§5§lКукла Вуду: %s", "§5§lVoodoo Doll: %s", c.vn()),
            I18n.s(c.m, "§7Q — бросить (в лаву, в воду, с обрыва)", "§7Q — drop it (into lava, water, off a cliff)"),
            I18n.s(c.m, "§7ПКМ — шлёпнуть", "§7Right-click — slap")
         );
         named.set(DataComponents.PROFILE, (ResolvableProfile)s.get(DataComponents.PROFILE));
         Named<DamageType> fire = c.level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypeTags.IS_FIRE);
         named.set(DataComponents.DAMAGE_RESISTANT, new DamageResistant(fire));
         return named;
      }

      @Override
      public void start(Link.Ctx c) {
         this.dolls.clear();
         if (c.m != null && !Items2.has(c.m, "doll")) {
            Items2.give(c.m, this.doll(c));
         }
      }

      @Override
      public void tick(Link.Ctx c) {
         if (c.m != null && c.v != null) {
            ServerLevel l = (ServerLevel)c.m.level();
            List<ItemEntity> found = l.getEntitiesOfClass(ItemEntity.class, c.m.getBoundingBox().inflate(160.0), iex -> Items2.is(iex.getItem(), "doll"));
            if (c.t % 100 == 0 && found.isEmpty() && !Items2.has(c.m, "doll") && !Items2.has(c.v, "doll")) {
               Items2.give(c.m, this.doll(c));
            }

            LivingEntity v = c.v;
            ServerLevel vl = (ServerLevel)v.level();

            for (ItemEntity ie : found) {
               ie.setUnlimitedLifetime();
               double[] st = this.dolls.computeIfAbsent(ie.getUUID(), k -> new double[]{ie.getY(), 0.0, 0.0});
               st[0] = Math.max(st[0], ie.getY());
               if (ie.isInLava()) {
                  st[1]++;
                  v.igniteForSeconds(3.0F);
                  if (st[1] % 10.0 == 1.0) {
                     v.invulnerableTime = 0;
                     v.hurtServer(vl, vl.damageSources().lava(), 2.0F);
                  }

                  U.fx(vl, ParticleTypes.FLAME, v.position().add(0.0, 1.0, 0.0), 3, 0.3, 0.05);
                  U.bar(v, I18n.s(v, "§c§lТВОЯ КУКЛА В ЛАВЕ!", "§c§lYOUR DOLL IS IN LAVA!"));
                  if (st[1] == 1.0) {
                     U.title(c.m, I18n.s(c.m, "§6Кукла в лаве!", "§6The doll is in lava!"), I18n.s(c.m, "§f%s горит", "§f%s is burning", c.vn()), 25);
                  }

                  if (st[1] > 120.0) {
                     this.back(c, ie);
                  }

                  st[0] = ie.getY();
               } else if (ie.isInWater()) {
                  st[2]++;
                  if (st[2] % 20.0 == 10.0) {
                     v.invulnerableTime = 0;
                     v.hurtServer(vl, vl.damageSources().drown(), 2.0F);
                  }

                  U.fx(vl, ParticleTypes.BUBBLE_POP, v.getEyePosition(), 4, 0.3, 0.05);
                  if (st[2] % 10.0 == 0.0) {
                     U.sound(v, SoundEvents.PLAYER_HURT_DROWN, 1.0F, 1.0F);
                  }

                  U.bar(v, I18n.s(v, "§9§lТВОЯ КУКЛА ТОНЕТ! §fИ ты тоже", "§9§lYOUR DOLL IS SINKING! §fSo are you"));
                  if (st[2] > 160.0) {
                     this.back(c, ie);
                  }

                  st[0] = ie.getY();
               } else if (ie.onGround()) {
                  double h = st[0] - ie.getY();
                  if (h >= 4.0) {
                     double hh = Math.min(30.0, h);
                     U.vel(v, new Vec3(0.0, Math.sqrt(0.16 * hh) * 1.1, 0.0));
                     U.title(v, I18n.s(v, "§e§lКУКЛА УПАЛА!", "§e§lTHE DOLL FELL!"), I18n.s(v, "§fС высоты %d блоков. Ты тоже", "§fFrom %d blocks up. You too", (int)h), 30);
                     U.sound(v, SoundEvents.PLAYER_BIG_FALL, 2.0F, 1.0F);
                  }

                  st[0] = ie.getY();
               }
            }

            if (c.t % 200 == 0) {
               this.dolls.keySet().removeIf(id -> found.stream().noneMatch(iex -> iex.getUUID().equals(id)));
            }
         }
      }

      void back(Link.Ctx c, ItemEntity ie) {
         this.dolls.remove(ie.getUUID());
         ItemStack s = ie.getItem().copy();
         ie.discard();
         Items2.give(c.m, s);
         U.bar(c.m, I18n.s(c.m, "§5Кукла вернулась к тебе", "§5The doll returned to you"));
      }

      void slap(Link.Ctx c, LivingEntity m) {
         LivingEntity v = c.v;
         if (v != null) {
            Vec3 look = m.getLookAngle();
            look = new Vec3(look.x, 0.0, look.z);
            look = look.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : look.normalize();
            U.vel(v, look.scale(1.4).add(0.0, 0.55, 0.0));
            v.invulnerableTime = 0;
            v.hurtServer((ServerLevel)v.level(), v.damageSources().generic(), 1.0F);
            U.sound(v, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 2.0F, 0.8F);
            U.sound(m, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0F, 1.3F);
            U.fx((ServerLevel)v.level(), ParticleTypes.CRIT, v.position().add(0.0, 1.0, 0.0), 15, 0.3, 0.3);
            U.bar(v, I18n.s(v, "§5Тебя шлёпнули через куклу", "§5You got slapped through the doll"));
            m.swing(InteractionHand.MAIN_HAND, true);
         }
      }

      @Override
      public InteractionResult onUseItem(Link.Ctx c, ServerPlayer p, ItemStack stack) {
         if (!Items2.is(stack, "doll")) {
            return InteractionResult.PASS;
         }

         if (c.isM(p)) {
            this.slap(c, p);
         }

         return InteractionResult.FAIL;
      }

      @Override
      public InteractionResult onUseBlock(Link.Ctx c, ServerPlayer p, ItemStack stack, BlockHitResult hit) {
         if (!Items2.is(stack, "doll")) {
            return InteractionResult.PASS;
         }

         if (c.isM(p)) {
            this.slap(c, p);
         }

         return InteractionResult.FAIL;
      }

      @Override
      public void end(Link.Ctx c) {
         Items2.removeAll(c.a, "doll");
         Items2.removeAll(c.b, "doll");
         if (Siam.server != null) {
            for (ServerLevel l : Siam.server.getAllLevels()) {
               for (Entity e : l.getAllEntities()) {
                  if (e instanceof ItemEntity ie && Items2.is(ie.getItem(), "doll")) {
                     ie.discard();
                  }
               }
            }
         }

         this.dolls.clear();
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         return c.isM(p)
            ? I18n.s(p, "§5Кукла %s: §fQ — бросить, ПКМ — шлёпнуть", "§5Doll of %s: §fQ — drop, right-click — slap", c.vn())
            : I18n.s(p, "§5Твоя кукла у %s", "§5Your doll is held by %s", c.mn());
      }
   }
}
