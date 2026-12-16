package ru.siam;

import com.mojang.math.Transformation;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class LinksA {
   private LinksA() {
   }

   static final class Cannon extends Link {
      int next;
      boolean aShoots;

      Cannon() {
         super(
            "cannon",
            "Живой снаряд",
            "Living Cannonball",
            "Каждые 30 секунд одним из вас стреляют в другого. Где бы он ни был.",
            "Every 30 seconds one of you is fired at the other. Wherever they are."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.next = 260;
         this.aShoots = U.RNG.nextBoolean();
      }

      @Override
      public void tick(Link.Ctx c) {
         if (c.same()) {
            this.next--;
            LivingEntity s = this.aShoots ? c.a : c.b;
            LivingEntity tg = c.other(s);
            if (this.next == 60 || this.next == 40 || this.next == 20) {
               String n = String.valueOf(this.next / 20);
               U.title(s, "§c§l" + n, I18n.s(s, "§fТобой выстрелят в %s!", "§fYou will be fired at %s!", U.name(tg)), 22);
               U.title(tg, "§c§l" + n, I18n.s(tg, "§f%s летит в тебя!", "§f%s is flying at you!", U.name(s)), 22);
               U.sound(s, (SoundEvent)SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 2.0F, 0.6F + (3 - this.next / 20) * 0.2F);
               U.sound(tg, (SoundEvent)SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 2.0F, 0.6F + (3 - this.next / 20) * 0.2F);
               if (this.next == 60) {
                  U.sound(s, SoundEvents.TNT_PRIMED, 2.0F, 1.0F);
               }
            }

            if (this.next == 0) {
               this.fire(c, s, tg);
               this.next = 600;
               this.aShoots = !this.aShoots;
            }
         }
      }

      private void fire(Link.Ctx c, LivingEntity s, LivingEntity tg) {
         ServerLevel l = c.level;
         double d = s.distanceTo(tg);
         Vec3 dest = tg.position();
         int T = Fly.arcTime(s.position(), dest, (int)Math.max(24.0, Math.min(110.0, d / 1.5)), 1.8);
         U.boom(l, s.position(), 3.0F);
         U.sound(s, SoundEvents.FIREWORK_ROCKET_LAUNCH, 3.0F, 0.6F);
         U.title(s, I18n.s(s, "§6§lПЛИ!", "§6§lFIRE!"), I18n.s(s, "§fЛетишь в %s", "§fYou are flying at %s", U.name(tg)), 30);
         U.title(tg, I18n.s(tg, "§c§lВОЗДУХ!", "§c§lINCOMING!"), I18n.s(tg, "§f%s летит в тебя", "§f%s is flying at you", U.name(s)), 40);
         Fly.launchArc(s, dest, T, ParticleTypes.FLAME, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, e -> {
            LivingEntity t2 = Siam.living(tg.getUUID());
            U.boom((ServerLevel)e.level(), e.position(), 4.0F);
            U.fx((ServerLevel)e.level(), ParticleTypes.LAVA, e.position(), 20, 1.0, 0.1);
            Siam.safe(e, 40);
            U.vel(e, new Vec3(0.0, 0.6, 0.0));
            if (t2 != null && t2.level() == e.level() && t2.distanceTo(e) < 7.0F) {
               Vec3 out = t2.position().subtract(e.position());
               out = new Vec3(out.x, 0.0, out.z);
               out = out.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : out.normalize();
               Siam.safe(t2, 120);
               U.vel(t2, out.scale(0.9).add(0.0, 1.1, 0.0));
               U.title(t2, I18n.s(t2, "§c§lПОПАДАНИЕ!", "§c§lHIT!"), "", 30);
            } else {
               U.title(
                  e,
                  I18n.s(e, "§7Промах!", "§7Miss!"),
                  t2 == null ? "" : I18n.s(e, "§f%s увернулся", "§f%s dodged", U.name(t2)),
                  30
               );
            }
         });
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         LivingEntity s = this.aShoots ? c.a : c.b;
         String who = s == null ? "?" : (s.getUUID().equals(p.getUUID()) ? I18n.s(p, "§cтобой", "§cyou") : "§e" + U.name(s));
         return I18n.s(p, "§7Выстрел через §f%d с§7, стреляют %s", "§7Shot in §f%d s§7 by %s", Math.max(0, this.next / 20), who);
      }
   }

   static final class Eyes extends Link {
      Eyes() {
         super(
            "eyes",
            "Чужие глаза",
            "Someone Else's Eyes",
            "Вы видите глазами друг друга. Тело — своё. Удачи найти друг друга.",
            "You see through each other's eyes. Your body stays yours. Good luck finding each other."
         );
      }

      @Override
      public UUID eyesOf(Link.Ctx c, ServerPlayer p) {
         if (c.inPair(p) && c.same()) {
            LivingEntity o = c.other(p);
            return o.distanceTo(p) > 110.0F ? null : o.getUUID();
         } else {
            return null;
         }
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         LivingEntity o = c.other(p);
         return c.same() && !(o.distanceTo(p) > 110.0F)
            ? I18n.s(p, "§7Ты смотришь глазами §f%s", "§7You see through §f%s's eyes", U.name(o))
            : I18n.s(p, "§7Слишком далеко — глаза не достают", "§7Too far — the eyes can't reach");
      }
   }

   static final class Magnet extends Link {
      int cool;
      int hits;

      Magnet() {
         super(
            "magnet",
            "Магниты",
            "Magnets",
            "Вас тянет друг к другу. С каждой минутой всё сильнее. Столкнётесь — БАБАХ.",
            "You are pulled towards each other. Stronger every minute. Collide — BOOM."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.cool = 60;
         this.hits = 0;
      }

      float power(Link.Ctx c) {
         return (float)Math.min(1.0, 0.12 + 0.88 * c.t / Math.max(1, c.total));
      }

      @Override
      public void tick(Link.Ctx c) {
         if (c.same()) {
            if (c.t % 6 == 0) {
               U.fx(c.level, ParticleTypes.PORTAL, c.a.position().add(0.0, 1.0, 0.0), 6, 0.4, 0.4);
               U.fx(c.level, ParticleTypes.PORTAL, c.b.position().add(0.0, 1.0, 0.0), 6, 0.4, 0.4);
            }

            if (this.cool > 0) {
               this.cool--;
            } else {
               double d = c.a.distanceTo(c.b);
               if (d < 1.7) {
                  this.collide(c);
               } else if (c.t % 2 == 0) {
                  float k = this.power(c);
                  double acc = (0.03 + 0.11 * k) * 2.0;
                  if (d > 40.0) {
                     acc *= 1.6;
                  }

                  Vec3 dir = c.b.position().subtract(c.a.position()).normalize();
                  U.push(c.a, dir.scale(acc));
                  U.push(c.b, dir.scale(-acc));
                  if (c.t % 40 == 0) {
                     U.sound(c.a, SoundEvents.BEACON_AMBIENT, 1.0F, 0.6F + k);
                     U.sound(c.b, SoundEvents.BEACON_AMBIENT, 1.0F, 0.6F + k);
                  }
               }
            }
         }
      }

      private void collide(Link.Ctx c) {
         this.hits++;
         Vec3 m = U.mid(c.a, c.b);
         U.boom(c.level, m, 3.0F);
         U.fx(c.level, ParticleTypes.HEART, m.add(0.0, 1.0, 0.0), 8, 0.6, 0.1);

         for (LivingEntity e : new LivingEntity[]{c.a, c.b}) {
            Vec3 out = e.position().subtract(m);
            out = new Vec3(out.x, 0.0, out.z);
            out = out.lengthSqr() < 0.01 ? new Vec3(U.RNG.nextDouble() - 0.5, 0.0, U.RNG.nextDouble() - 0.5).normalize() : out.normalize();
            Siam.safe(e, 140);
            U.vel(e, out.scale(1.5).add(0.0, 1.0, 0.0));
            U.title(e, I18n.s(e, "§d§lБАБАХ!", "§d§lBOOM!"), I18n.s(e, "§fСтолкновение №%d", "§fCollision #%d", this.hits), 25);
         }

         this.cool = 70;
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         return I18n.s(p, "§7Сила притяжения: §d%d%%§7, столкновений: §f%d", "§7Pull: §d%d%%§7, collisions: §f%d", (int)(this.power(c) * 100.0F), this.hits);
      }
   }

   static final class Potato extends Link {
      UUID holder;
      UUID display;
      int timer;
      int pause;
      int passCd;

      Potato() {
         super(
            "potato",
            "Горячая картошка",
            "Hot Potato",
            "У одного из вас бомба на 30 секунд. Ударь друга — бомба перейдёт к нему. У кого рванёт — тот летит.",
            "One of you has a bomb for 30 seconds. Hit your friend — the bomb moves to them. Whoever it blows up on gets launched.",
            "У одного из вас бомба на 30 секунд. Ударь друга — бомба перейдёт к нему. У кого рванёт — тот летит.",
            "One of you has a bomb for 30 seconds. Hit your friend — the bomb moves to them. Whoever it blows up on gets launched."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.pause = 0;
         this.newRound(c, U.RNG.nextBoolean() ? c.a : c.b);
      }

      private void newRound(Link.Ctx c, LivingEntity h) {
         this.holder = h.getUUID();
         this.timer = 600;
         this.passCd = 20;
         this.killDisplay();
         var d = (BlockDisplay)EntityType.BLOCK_DISPLAY.create(c.level, EntitySpawnReason.COMMAND);
         if (d != null) {
            d.setBlockState(Blocks.TNT.defaultBlockState());
            d.setTransformation(new Transformation(new Vector3f(-0.4F, 0.0F, -0.4F), null, new Vector3f(0.8F, 0.8F, 0.8F), null));
            d.setPosRotInterpolationDuration(2);
            d.snapTo(h.getX(), h.getY() + h.getBbHeight() + 0.3, h.getZ());
            c.level.addFreshEntity(Siam.tmp(d));
            this.display = d.getUUID();
         }

         U.title(h, I18n.s(h, "§c§lУ ТЕБЯ БОМБА!", "§c§lYOU HAVE THE BOMB!"), I18n.s(h, "§fУдарь %s, чтобы отдать", "§fHit %s to pass it on", U.name(c.other(h))), 40);
         U.title(
            c.other(h),
            I18n.s(c.other(h), "§e§lБОМБА У %s!", "§e§lTHE BOMB IS ON %s!", U.name(h).toUpperCase()),
            I18n.s(c.other(h), "§fНе подпускай его к себе", "§fDon't let them near you"),
            40
         );
         U.sound(h, SoundEvents.TNT_PRIMED, 2.0F, 1.0F);
      }

      private void killDisplay() {
         if (this.display != null) {
            Entity e = find(this.display);
            if (e != null) {
               Siam.kill(e);
            }

            this.display = null;
         }
      }

      static Entity find(UUID id) {
         if (Siam.server == null) {
            return null;
         }

         for (ServerLevel l : Siam.server.getAllLevels()) {
            Entity e = l.getEntity(id);
            if (e != null) {
               return e;
            }
         }

         return null;
      }

      @Override
      public void tick(Link.Ctx c) {
         if (this.pause > 0) {
            if (--this.pause == 0) {
               this.newRound(c, U.RNG.nextBoolean() ? c.a : c.b);
            }
         } else {
            LivingEntity h = Siam.living(this.holder);
            if (h == null || !c.inPair(h)) {
               h = c.a;
               this.holder = h.getUUID();
            }

            if (this.passCd > 0) {
               this.passCd--;
            }

            this.timer--;
            Entity d = this.display == null ? null : find(this.display);
            if (d != null) {
               if (d.level() != h.level()) {
                  this.killDisplay();
                  Entity var7 = null;
               } else {
                  d.snapTo(h.getX(), h.getY() + h.getBbHeight() + 0.25, h.getZ());
                  if (d instanceof BlockDisplay bd && this.timer < 200 && c.t % 4 == 0) {
                     bd.setBlockState(c.t / 4 % 2 == 0 ? Blocks.WHITE_CONCRETE.defaultBlockState() : Blocks.TNT.defaultBlockState());
                  }
               }
            }

            Vec3 top = h.position().add(0.0, h.getBbHeight() + 1.15, 0.0);
            U.fx((ServerLevel)h.level(), ParticleTypes.SMOKE, top, 1, 0.03, 0.01);
            if (c.t % 3 == 0) {
               U.fx((ServerLevel)h.level(), ParticleTypes.FLAME, top, 1, 0.02, 0.0);
            }

            int sec = (this.timer + 19) / 20;
            int every = this.timer < 100 ? 5 : (this.timer < 200 ? 10 : 20);
            if (this.timer % every == 0) {
               U.sound(h, (SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), 1.5F, 0.7F + (600 - this.timer) / 600.0F);
            }

            U.bar(h, I18n.s(h, "§c§lУ ТЕБЯ БОМБА! §fУдарь %s! §e%d с", "§c§lYOU HAVE THE BOMB! §fHit %s! §e%d s", U.name(c.other(h)), sec));
            U.bar(c.other(h), I18n.s(c.other(h), "§aБомба у %s §e%d с §7— не подпускай!", "§aThe bomb is on %s §e%d s §7— keep away!", U.name(h), sec));
            if (this.timer <= 0) {
               this.blow(c, h);
            }
         }
      }

      private void blow(Link.Ctx c, LivingEntity h) {
         this.killDisplay();
         ServerLevel l = (ServerLevel)h.level();
         U.boom(l, h.position().add(0.0, 1.0, 0.0), 4.0F);
         U.fx(l, ParticleTypes.FLAME, h.position().add(0.0, 1.0, 0.0), 40, 1.0, 0.15);
         Siam.safe(h, 200);
         double a = U.RNG.nextDouble() * Math.PI * 2.0;
         U.vel(h, new Vec3(Math.cos(a) * 0.7, 2.1, Math.sin(a) * 0.7));
         Fly.spin(h, 50);
         U.title(h, I18n.s(h, "§c§lБА-БАХ!", "§c§lKA-BOOM!"), I18n.s(h, "§fБомба взорвалась у тебя", "§fThe bomb blew up on you"), 40);
         U.title(
            c.other(h),
            I18n.s(c.other(h), "§a§lПРОНЕСЛО!", "§a§lYOU GOT LUCKY!"),
            I18n.s(c.other(h), "§f%s улетел", "§f%s flew away", U.name(h)),
            40
         );
         this.pause = 100;
      }

      @Override
      public InteractionResult onAttack(Link.Ctx c, ServerPlayer p, Entity target) {
         if (this.pause > 0 || !p.getUUID().equals(this.holder) || !c.inPair(target) || target.getUUID().equals(this.holder)) {
            return InteractionResult.PASS;
         }

         if (this.passCd > 0) {
            return InteractionResult.FAIL;
         }

         this.holder = target.getUUID();
         this.passCd = 20;
         U.sound(target, SoundEvents.ITEM_PICKUP, 2.0F, 0.6F);
         U.sound(target, SoundEvents.TNT_PRIMED, 1.5F, 1.4F);
         U.title(
            target,
            I18n.s(target, "§c§lБОМБА ТЕПЕРЬ У ТЕБЯ!", "§c§lNOW YOU HAVE THE BOMB!"),
            I18n.s(target, "§fБей %s обратно!", "§fHit %s back!", p.getName().getString()),
            25
         );
         U.title(p, I18n.s(p, "§a§lОТДАЛ!", "§a§lPASSED!"), "", 15);
         return InteractionResult.FAIL;
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         if (this.pause > 0) {
            return I18n.s(p, "§7Новая бомба через §f%d с", "§7New bomb in §f%d s", this.pause / 20 + 1);
         } else {
            return p.getUUID().equals(this.holder)
               ? I18n.s(p, "§c§lБомба у тебя! §fБей друга", "§c§lThe bomb is yours! §fHit your friend")
               : I18n.s(p, "§aБомба у друга", "§aYour friend has the bomb");
         }
      }

      @Override
      public void end(Link.Ctx c) {
         this.killDisplay();
      }
   }

   static final class Rubber extends Link {
      int cooldown;
      int flyT = -1;
      Vec3 meet;

      Rubber() {
         super(
            "rubber",
            "Резинка",
            "Rubber Band",
            "Вы связаны резинкой. Разойдётесь на 30 блоков — вас со всей силы швырнёт друг в друга!",
            "You are tied by a rubber band. Get 30 blocks apart and you will be flung into each other at full speed!"
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.cooldown = 40;
         this.flyT = -1;
      }

      @Override
      public void tick(Link.Ctx c) {
         if (c.same()) {
            int L = Siam.config.rubberLength;
            if (this.flyT < 0) {
               if (this.cooldown > 0) {
                  this.cooldown--;
               }

               double d = c.a.distanceTo(c.b);
               float k = (float)Math.min(1.0, d / L);
               if (c.t % 2 == 0) {
                  this.thread(c, k);
               }

               if (k > 0.65F) {
                  U.bar(c.a, I18n.s(c.a, "§eРезинка натягивается! §f%d / %d", "§eThe rubber band is stretching! §f%d / %d", (int)d, L));
                  U.bar(c.b, I18n.s(c.b, "§eРезинка натягивается! §f%d / %d", "§eThe rubber band is stretching! §f%d / %d", (int)d, L));
                  if (c.t % (k > 0.85F ? 5 : 10) == 0) {
                     U.sound(c.a, (SoundEvent)SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), 0.8F, 0.5F + k);
                     U.sound(c.b, (SoundEvent)SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), 0.8F, 0.5F + k);
                  }
               }

               if (d >= L && this.cooldown == 0) {
                  this.snap(c);
               }
            } else {
               this.flyT++;
               double d = c.a.distanceTo(c.b);
               boolean met = d < 2.6 || c.a.position().distanceTo(this.meet) < 2.2 && c.b.position().distanceTo(this.meet) < 2.2;
               if (met || this.flyT > 22) {
                  if (!met) {
                     U.tp(c.a, this.meet.x - 0.6, this.meet.y, this.meet.z);
                     U.tp(c.b, this.meet.x + 0.6, this.meet.y, this.meet.z);
                  }

                  this.bang(c);
               }
            }
         }
      }

      private void thread(Link.Ctx c, float k) {
         Vec3 a = c.a.position().add(0.0, c.a.getBbHeight() * 0.55, 0.0);
         Vec3 b = c.b.position().add(0.0, c.b.getBbHeight() * 0.55, 0.0);
         int col = k < 0.5F ? 5635925 : (k < 0.8F ? 16769088 : 16724016);
         double len = a.distanceTo(b);
         int n = (int)Math.min(70.0, len / 0.55);
         double sag = (1.0F - k) * Math.min(4.0, len * 0.15);

         for (int i = 1; i < n; i++) {
            double f = (double)i / n;
            Vec3 p = a.lerp(b, f).add(0.0, -sag * 4.0 * f * (1.0 - f), 0.0);
            U.fx(c.level, U.dust(col, 1.1F), p, 1, 0.0, 0.0);
         }
      }

      private void snap(Link.Ctx c) {
         this.meet = U.mid(c.a, c.b);
         this.meet = new Vec3(this.meet.x, Math.max(c.a.getY(), c.b.getY()) + 2.5, this.meet.z);
         int T = 9;

         for (LivingEntity e : new LivingEntity[]{c.a, c.b}) {
            Vec3 v = this.meet.subtract(e.position()).scale(1.0 / T);
            Fly.launch(e, v, 30, true, ParticleTypes.CRIT, ParticleTypes.CLOUD, null);
            U.sound(e, SoundEvents.CROSSBOW_SHOOT, 2.0F, 0.5F);
            U.sound(e, SoundEvents.LEAD_BREAK, 2.0F, 0.7F);
            U.title(e, I18n.s(e, "§c§lЩЁЛК!", "§c§lSNAP!"), I18n.s(e, "§fРезинка натянулась до предела", "§fThe band is stretched to the limit"), 25);
         }

         this.flyT = 0;
      }

      private void bang(Link.Ctx c) {
         this.flyT = -1;
         Fly.stop(c.a);
         Fly.stop(c.b);
         Vec3 m = U.mid(c.a, c.b);
         U.boom(c.level, m, 3.0F);
         U.confetti(c.level, m.add(0.0, 1.0, 0.0), 40);

         for (LivingEntity e : new LivingEntity[]{c.a, c.b}) {
            Vec3 out = e.position().subtract(m);
            out = new Vec3(out.x, 0.0, out.z);
            out = out.lengthSqr() < 0.01 ? new Vec3(U.RNG.nextDouble() - 0.5, 0.0, U.RNG.nextDouble() - 0.5).normalize() : out.normalize();
            Siam.safe(e, 160);
            U.vel(e, out.scale(1.1).add(0.0, 1.35, 0.0));
            U.title(e, I18n.s(e, "§6§lБАБАХ!", "§6§lBOOM!"), I18n.s(e, "§fВы встретились посередине", "§fYou met in the middle"), 30);
         }

         this.cooldown = 80;
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         return !c.same()
            ? I18n.s(p, "§7Вы в разных мирах", "§7You are in different worlds")
            : I18n.s(p, "§7Длина резинки: §f%d / %d", "§7Band length: §f%d / %d", (int)c.a.distanceTo(c.b), Siam.config.rubberLength);
      }

      @Override
      public void end(Link.Ctx c) {
         this.flyT = -1;
      }
   }
}
