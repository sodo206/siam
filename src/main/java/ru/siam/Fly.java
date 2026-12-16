package ru.siam;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.phys.Vec3;

public final class Fly {
   public static final double G = 0.08;
   private static final Map<UUID, Fly.F> flights = new HashMap<>();
   private static final Map<UUID, Integer> spins = new HashMap<>();
   private static final Set<Relative> KEEP = EnumSet.of(
      Relative.X, Relative.Y, Relative.Z, Relative.X_ROT, Relative.DELTA_X, Relative.DELTA_Y, Relative.DELTA_Z
   );

   public static boolean flying(LivingEntity e) {
      return e != null && flights.containsKey(e.getUUID());
   }

   public static void launch(LivingEntity e, Vec3 v, int maxTicks, boolean noGrav, ParticleOptions trail, ParticleOptions trail2, Consumer<LivingEntity> land) {
      Fly.F old = flights.remove(e.getUUID());
      Fly.F f = new Fly.F();
      f.id = e.getUUID();
      f.v = v;
      f.max = maxTicks;
      f.noGrav = noGrav;
      f.trail = trail;
      f.trail2 = trail2;
      f.land = land;
      if (noGrav) {
         U.attr(e, Attributes.GRAVITY, "fly_grav", -1.0, Operation.ADD_MULTIPLIED_TOTAL);
      }

      Siam.safe(e, maxTicks + 80);
      flights.put(e.getUUID(), f);
      if (!(e instanceof ServerPlayer)) {
         U.vel(e, v);
      }
   }

   public static void launchArc(LivingEntity e, Vec3 target, int T, ParticleOptions trail, ParticleOptions trail2, Consumer<LivingEntity> land) {
      launch(e, arc(e.position(), target, T), T + 60, false, trail, trail2, land);
      Fly.F f = flights.get(e.getUUID());
      f.p0 = e.position();
      f.T = T;
      f.player = e instanceof ServerPlayer;
   }

   public static void rocket(LivingEntity e, double h, int T, ParticleOptions trail, ParticleOptions trail2, Consumer<LivingEntity> land) {
      Vec3 top = e.position().add(0.0, h, 0.0);
      launch(e, arc(e.position(), top, T), T + 60, false, trail, trail2, land);
      Fly.F f = flights.get(e.getUUID());
      f.p0 = e.position();
      f.T = T;
      f.player = e instanceof ServerPlayer;
      f.stopAtT = true;
   }

   public static Vec3 arc(Vec3 from, Vec3 target, int T) {
      double vx = (target.x - from.x) / T;
      double vz = (target.z - from.z) / T;
      double vy = (target.y - from.y + 0.08 * T * (T - 1) / 2.0) / T;
      return new Vec3(vx, vy, vz);
   }

   public static int arcTime(Vec3 from, Vec3 target, int T, double minVy) {
      int k = 0;

      while (k < 200) {
         if (arc(from, target, T).y >= minVy) {
            return T;
         }

         k++;
         T++;
      }

      return T;
   }

   public static void stop(LivingEntity e) {
      if (e != null) {
         flights.remove(e.getUUID());
         U.unattr(e, Attributes.GRAVITY, "fly_grav");
      }
   }

   public static void clear() {
      flights.clear();
      spins.clear();
   }

   public static void spin(LivingEntity e, int ticks) {
      spins.put(e.getUUID(), ticks);
   }

   public static void look(LivingEntity e, float yaw, float pitch) {
      if (e instanceof ServerPlayer p) {
         Set<Relative> rel = EnumSet.copyOf(KEEP);
         rel.remove(Relative.X_ROT);
         p.teleportTo(p.level(), 0.0, 0.0, 0.0, rel, yaw, pitch, false);
      } else {
         e.setYRot(yaw);
         e.setXRot(pitch);
         e.setYHeadRot(yaw);
         e.setYBodyRot(yaw);
      }
   }

   private static void tickSpins() {
      if (!spins.isEmpty()) {
         Iterator<Entry<UUID, Integer>> it = spins.entrySet().iterator();

         while (it.hasNext()) {
            Entry<UUID, Integer> en = it.next();
            LivingEntity e = Siam.living(en.getKey());
            if (e != null && en.getValue() > 0) {
               en.setValue(en.getValue() - 1);
               float yaw = e.getYRot() + 45.0F;
               if (e instanceof ServerPlayer p) {
                  p.teleportTo(p.level(), 0.0, 0.0, 0.0, KEEP, yaw, 0.0F, false);
               } else {
                  e.setYRot(yaw);
                  e.setYHeadRot(yaw);
                  e.setYBodyRot(yaw);
               }
            } else {
               it.remove();
            }
         }
      }
   }

   static void tick(MinecraftServer s) {
      tickSpins();
      if (!flights.isEmpty()) {
         Iterator<Fly.F> it = flights.values().iterator();

         while (it.hasNext()) {
            Fly.F f = it.next();
            LivingEntity e = Siam.living(f.id);
            if (e == null) {
               it.remove();
            } else {
               f.t++;
               if (f.t == 1 && e instanceof ServerPlayer) {
                  U.vel(e, f.v);
               }

               if ((f.t == 2 || f.t == 3) && e instanceof ServerPlayer && e.position().distanceTo(f.lastPos) < 0.05) {
                  U.vel(e, f.v);
               }

               ServerLevel l = (ServerLevel)e.level();
               Vec3 c = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0);
               if (f.trail != null) {
                  U.fx(l, f.trail, c, 3, 0.15, 0.01);
               }

               if (f.trail2 != null && f.t % 2 == 0) {
                  U.fx(l, f.trail2, c, 2, 0.2, 0.01);
               }

               e.fallDistance = 0.0;
               boolean moving = f.lastPos == null || e.position().distanceToSqr(f.lastPos) > 4.0E-4;
               f.lastPos = e.position();
               f.still = moving ? 0 : f.still + 1;
               boolean landed;
               if (f.T > 0) {
                  int k = f.player ? f.t - 1 : f.t;
                  if (k >= 2 && k < f.T - 1) {
                     Vec3 plan = f.p0.add(f.v.x * k, f.v.y * k - 0.08 * k * (k - 1) / 2.0, f.v.z * k);
                     BlockPos bp = BlockPos.containing(plan.add(0.0, 0.5, 0.0));
                     if (e.position().distanceTo(plan) > 2.5 && l.getBlockState(bp).getCollisionShape(l, bp).isEmpty()) {
                        U.tp(e, plan.x, plan.y, plan.z);
                        U.vel(e, new Vec3(f.v.x, f.v.y - 0.08 * k, f.v.z));
                        f.still = 0;
                     }
                  }

                  landed = f.stopAtT && k >= f.T
                     || !f.stopAtT && k >= f.T - 2 && (e.onGround() || e.isInWater() || e.isInLava() || f.still >= 3)
                     || k >= f.T + 50;
               } else {
                  landed = f.t > 4 && (e.onGround() || e.isInWater() || e.isInLava() || f.still >= 4);
               }

               if (landed || f.t >= f.max) {
                  it.remove();
                  U.unattr(e, Attributes.GRAVITY, "fly_grav");
                  if (f.land != null) {
                     try {
                        f.land.accept(e);
                     } catch (Exception ex) {
                        Siam.LOG.warn("[Сиам] посадка упала", ex);
                     }
                  }
               }
            }
         }
      }
   }

   private Fly() {
   }

   private static final class F {
      UUID id;
      Vec3 v;
      int t;
      int max;
      boolean noGrav;
      ParticleOptions trail;
      ParticleOptions trail2;
      Consumer<LivingEntity> land;
      Vec3 lastPos;
      int still;
      Vec3 p0;
      int T;
      boolean player;
      boolean stopAtT;

      private F() {
      }
   }
}
