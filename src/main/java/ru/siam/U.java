package ru.siam;

import java.util.Optional;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.phys.Vec3;

public final class U {
   public static final RandomSource RNG = RandomSource.create();

   public static String name(Entity e) {
      return e == null ? "?" : e.getName().getString();
   }

   public static void vel(Entity e, Vec3 v) {
      e.setDeltaMovement(v);
      e.needsSync = true;
      e.fallDistance = 0.0;
      if (e instanceof ServerPlayer p) {
         p.connection.send(new ClientboundSetEntityMotionPacket(p));
      }
   }

   public static void push(Entity e, Vec3 v) {
      if (e instanceof ServerPlayer p) {
         p.connection
            .send(
               new ClientboundExplodePacket(
                  new Vec3(p.getX(), p.level().getMinY() - 500, p.getZ()),
                  0.0F,
                  0,
                  Optional.of(v),
                  ParticleTypes.SMOKE,
                  SoundEvents.UI_BUTTON_CLICK,
                  WeightedList.of()
               )
            );
      } else {
         e.push(v);
         e.needsSync = true;
      }
   }

   public static void title(Entity e, String title, String sub, int stay) {
      if (e instanceof ServerPlayer p) {
         p.connection.send(new ClientboundSetTitlesAnimationPacket(5, stay, 10));
         p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
         p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title)));
      }
   }

   public static void bar(Entity e, String text) {
      if (e instanceof ServerPlayer p) {
         p.sendOverlayMessage(Component.literal(text));
      }
   }

   public static void chatAll(String ru, String en, Object... args) {
      if (Siam.server != null) {
         for (ServerPlayer p : Siam.server.getPlayerList().getPlayers()) {
            p.sendSystemMessage(Component.literal(I18n.s(p, ru, en, args)));
         }

         Siam.LOG.info(I18n.s(I18n.RU, ru, en, args));
      }
   }

   public static void sound(Entity at, SoundEvent ev, float vol, float pitch) {
      at.level().playSound(null, at.getX(), at.getY(), at.getZ(), ev, SoundSource.MASTER, vol, pitch);
   }

   public static void sound(Entity at, Holder<SoundEvent> ev, float vol, float pitch) {
      sound(at, (SoundEvent)ev.value(), vol, pitch);
   }

   public static void sound(ServerLevel l, Vec3 p, SoundEvent ev, float vol, float pitch) {
      l.playSound(null, p.x, p.y, p.z, ev, SoundSource.MASTER, vol, pitch);
   }

   public static void soundTo(Entity e, SoundEvent ev, float vol, float pitch) {
      if (e instanceof ServerPlayer p) {
         p.playSound(ev, vol, pitch);
      }
   }

   public static void fx(ServerLevel l, ParticleOptions o, Vec3 p, int n, double spread, double speed) {
      fx(l, o, p.x, p.y, p.z, n, spread, spread, spread, speed);
   }

   public static void fx(ServerLevel l, ParticleOptions o, double x, double y, double z, int n, double dx, double dy, double dz, double speed) {
      for (ServerPlayer p : l.players()) {
         l.sendParticles(p, o, true, true, x, y, z, n, dx, dy, dz, speed);
      }
   }

   public static DustParticleOptions dust(int rgb, float size) {
      return new DustParticleOptions(rgb, size);
   }

   public static void boom(ServerLevel l, Vec3 p, float vol) {
      fx(l, ParticleTypes.EXPLOSION_EMITTER, p, 1, 0.0, 0.0);
      fx(l, ParticleTypes.EXPLOSION, p, 12, 1.5, 0.0);
      fx(l, ParticleTypes.LARGE_SMOKE, p, 30, 1.2, 0.08);
      sound(l, p, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), vol, 0.8F + RNG.nextFloat() * 0.3F);
   }

   public static void confetti(ServerLevel l, Vec3 p, int n) {
      int[] cols = new int[]{16726843, 16765243, 3932010, 3918079, 12598271, 16743392, 16777215};

      for (int c : cols) {
         fx(l, dust(c, 1.6F), p, n / cols.length + 1, 1.6, 0.0);
      }

      fx(l, ParticleTypes.FIREWORK, p, n / 2, 0.4, 0.35);
      sound(l, p, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 2.0F, 1.0F);
      sound(l, p, SoundEvents.FIREWORK_ROCKET_TWINKLE, 2.0F, 1.0F);
   }

   public static Identifier mid(String s) {
      return Siam.id(s);
   }

   public static void attr(LivingEntity e, Holder<Attribute> a, String id, double value, Operation op) {
      AttributeInstance inst = e.getAttribute(a);
      if (inst != null) {
         Identifier key = mid(id);
         AttributeModifier cur = inst.getModifier(key);
         if (cur == null || cur.amount() != value || cur.operation() != op) {
            if (cur != null) {
               inst.removeModifier(key);
            }

            inst.addTransientModifier(new AttributeModifier(key, value, op));
         }
      }
   }

   public static void unattr(LivingEntity e, Holder<Attribute> a, String id) {
      if (e != null) {
         AttributeInstance inst = e.getAttribute(a);
         if (inst != null) {
            inst.removeModifier(mid(id));
         }
      }
   }

   public static void scale(LivingEntity e, String id, double s) {
      attr(e, Attributes.SCALE, id, s - 1.0, Operation.ADD_MULTIPLIED_TOTAL);
   }

   public static void tp(Entity e, double x, double y, double z) {
      if (e instanceof ServerPlayer p) {
         p.teleportTo(p.level(), x, y, z, Set.of(), p.getYRot(), p.getXRot(), true);
      } else {
         e.teleportTo(x, y, z);
      }
   }

   public static void tpLook(Entity e, double x, double y, double z, float yaw, float pitch) {
      if (e instanceof ServerPlayer p) {
         p.teleportTo(p.level(), x, y, z, Set.of(), yaw, pitch, true);
      } else {
         e.teleportTo(x, y, z);
         e.setYRot(yaw);
         e.setXRot(pitch);
         e.setYHeadRot(yaw);
      }
   }

   public static Vec3 mid(Entity a, Entity b) {
      return a.position().add(b.position()).scale(0.5);
   }

   private U() {
   }
}
