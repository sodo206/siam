package ru.siam;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class LinksD {
   private LinksD() {
   }

   static final class Anvil extends Link {
      int drops;

      Anvil() {
         super(
            "anvil",
            "Наковальня",
            "Anvil",
            "Каждый блок, который ты ломаешь, падает с неба на голову {V}. Как наковальня.",
            "Every block you break falls from the sky onto {V}'s head. Like an anvil.",
            "Каждый блок, который сломает {M}, падает тебе на голову. Смотри вверх.",
            "Every block {M} breaks falls on your head. Look up."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.drops = 0;
      }

      @Override
      public void afterBreak(Link.Ctx c, ServerPlayer p, BlockPos pos, BlockState st) {
         if (c.isM(p) && c.v != null && !st.isAir() && !st.hasBlockEntity() && st.getFluidState().isEmpty()) {
            this.drop(c, st);
         }
      }

      void drop(Link.Ctx c, BlockState st) {
         LivingEntity v = c.v;
         ServerLevel l = (ServerLevel)v.level();
         BlockPos top = BlockPos.containing(v.getX(), v.getY() + v.getBbHeight(), v.getZ());
         BlockPos at = null;

         for (int i = 0; i < 14; i++) {
            BlockPos q = top.above(i);
            if (!l.getBlockState(q).isAir()) {
               break;
            }

            at = q;
         }

         if (at != null && at.getY() - top.getY() >= 2) {
            FallingBlockEntity f = FallingBlockEntity.fall(l, at, st);
            f.setHurtsEntities(1.5F, 12);
            f.dropItem = false;
            this.drops++;
            U.fx(l, ParticleTypes.CLOUD, Vec3.atCenterOf(at), 10, 0.4, 0.02);
            U.sound(v, SoundEvents.ANVIL_PLACE, 1.0F, 1.6F);
            int fallTicks = (int)Math.sqrt(2 * (at.getY() - top.getY()) / 0.04) / 2 + 4;
            Siam.later(fallTicks, () -> U.sound(v, SoundEvents.ANVIL_LAND, 1.5F, 0.9F));
            U.bar(v, I18n.s(v, "§c§lСВЕРХУ! §f%s сломал блок", "§c§lINCOMING! §f%s broke a block", c.mn()));
         } else {
            U.bar(v, I18n.s(v, "§7Блок не пролез — у тебя крыша над головой", "§7The block got stuck — you have a roof over your head"));
         }
      }

      @Override
      public void act(Link.Ctx c) {
         if (c.m != null && !(c.m instanceof ServerPlayer)) {
            this.drop(c, Blocks.STONE.defaultBlockState());
         }
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         return c.isM(p)
            ? I18n.s(p, "§7Ломай блоки — падают на %s. §fУпало: %d", "§7Break blocks — they fall on %s. §fDropped: %d", c.vn(), this.drops)
            : I18n.s(p, "§cСмотри вверх! §fУпало блоков: %d", "§cLook up! §fBlocks dropped: %d", this.drops);
      }
   }

   static final class Gravity extends Link {
      final Map<UUID, Integer> jumps = new HashMap<>();
      final Map<UUID, Long> flippedAt = new HashMap<>();
      final Map<UUID, Double> flipY = new HashMap<>();

      Gravity() {
         super(
            "gravity",
            "Антигравитация",
            "Antigravity",
            "Прыгнул — у близнеца перевернулась гравитация, и он падает в небо. Прыгнул ещё раз — падает обратно.",
            "You jump — your twin's gravity flips and they fall into the sky. Jump again — they fall back down."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.jumps.clear();
         this.flippedAt.clear();
         this.flipY.clear();
      }

      boolean flipped(LivingEntity e) {
         return this.flippedAt.containsKey(e.getUUID());
      }

      void flip(LivingEntity by, LivingEntity o) {
         if (this.flipped(o)) {
            this.flippedAt.remove(o.getUUID());
            U.unattr(o, Attributes.GRAVITY, "antigrav");
            U.vel(o, Vec3.ZERO);
            Siam.safe(o, 200);
            U.title(o, I18n.s(o, "§a§lВНИЗ!", "§a§lDOWN!"), I18n.s(o, "§f%s прыгнул", "§f%s jumped", U.name(by)), 20);
            U.sound(o, SoundEvents.BEACON_DEACTIVATE, 2.0F, 1.4F);
         } else {
            this.flippedAt.put(o.getUUID(), Siam.now);
            this.flipY.put(o.getUUID(), o.getY());
            U.attr(o, Attributes.GRAVITY, "antigrav", -1.5, Operation.ADD_MULTIPLIED_TOTAL);
            U.vel(o, new Vec3(0.0, 0.3, 0.0));
            Siam.safe(o, 400);
            U.title(
               o,
               I18n.s(o, "§d§lВВЕРХ!", "§d§lUP!"),
               I18n.s(o, "§f%s прыгнул — ты падаешь в небо", "§f%s jumped — you are falling into the sky", U.name(by)),
               25
            );
            U.sound(o, SoundEvents.BEACON_ACTIVATE, 2.0F, 1.6F);
         }
      }

      @Override
      public void tick(Link.Ctx c) {
         for (LivingEntity e : new LivingEntity[]{c.a, c.b}) {
            if (e instanceof ServerPlayer p) {
               int j = p.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP));
               Integer old = this.jumps.put(p.getUUID(), j);
               if (old != null && j > old && !this.flipped(p)) {
                  this.flip(p, c.other(p));
               }
            }

            if (this.flipped(e)) {
               U.attr(e, Attributes.GRAVITY, "antigrav", -1.5, Operation.ADD_MULTIPLIED_TOTAL);
               Siam.safe(e, 200);
               if (c.t % 3 == 0) {
                  U.fx((ServerLevel)e.level(), ParticleTypes.END_ROD, e.position(), 2, 0.3, 0.02);
               }

               if (e.getY() > this.flipY.getOrDefault(e.getUUID(), e.getY()) + 30.0 || Siam.now - this.flippedAt.get(e.getUUID()) > 240L) {
                  this.flip(c.other(e), e);
               }
            }
         }
      }

      @Override
      public void act(Link.Ctx c) {
         for (LivingEntity e : new LivingEntity[]{c.a, c.b}) {
            if (e instanceof ServerPlayer p) {
               this.flip(c.other(p), p);
               return;
            }
         }
      }

      @Override
      public void end(Link.Ctx c) {
         for (LivingEntity e : new LivingEntity[]{c.a, c.b}) {
            if (e != null) {
               U.unattr(e, Attributes.GRAVITY, "antigrav");
               Siam.safe(e, 200);
            }
         }

         this.flippedAt.clear();
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         LivingEntity o = c.other(p);
         return I18n.s(p, this.flipped(p) ? "§dТы падаешь в небо! " : "§7Гравитация в норме. ", this.flipped(p) ? "§dYou are falling into the sky! " : "§7Gravity is normal. ")
            + I18n.s(p, "§fПрыгай — переворачиваешь %s", "§fJump — you flip %s", U.name(o));
      }
   }
}
