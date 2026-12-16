package ru.siam;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public abstract class Link {
   public final String id;
   public final String name;
   public final String nameEn;
   public final boolean roles;
   public final String both;
   public final String bothEn;
   public final String forM;
   public final String forMEn;
   public final String forV;
   public final String forVEn;

   protected Link(String id, String name, String nameEn, String both, String bothEn) {
      this.id = id;
      this.name = name;
      this.nameEn = nameEn;
      this.roles = false;
      this.both = both;
      this.bothEn = bothEn;
      this.forM = both;
      this.forMEn = bothEn;
      this.forV = both;
      this.forVEn = bothEn;
   }

   protected Link(String id, String name, String nameEn, String forM, String forMEn, String forV, String forVEn) {
      this.id = id;
      this.name = name;
      this.nameEn = nameEn;
      this.roles = true;
      this.both = null;
      this.bothEn = null;
      this.forM = forM;
      this.forMEn = forMEn;
      this.forV = forV;
      this.forVEn = forVEn;
   }

   public String name(String lang) {
      return I18n.pick(lang, this.name, this.nameEn);
   }

   public void start(Link.Ctx c) {
   }

   public void tick(Link.Ctx c) {
   }

   public void act(Link.Ctx c) {
   }

   public void end(Link.Ctx c) {
   }

   public boolean allowDamage(Link.Ctx c, LivingEntity e, DamageSource src, float amount) {
      return true;
   }

   public InteractionResult onAttack(Link.Ctx c, ServerPlayer p, Entity target) {
      return InteractionResult.PASS;
   }

   public InteractionResult onUseItem(Link.Ctx c, ServerPlayer p, ItemStack stack) {
      return InteractionResult.PASS;
   }

   public InteractionResult onUseEntity(Link.Ctx c, ServerPlayer p, Entity target) {
      return InteractionResult.PASS;
   }

   public InteractionResult onUseBlock(Link.Ctx c, ServerPlayer p, ItemStack stack, BlockHitResult hit) {
      return InteractionResult.PASS;
   }

   public boolean beforeBreak(Link.Ctx c, ServerPlayer p, BlockPos pos, BlockState st) {
      return true;
   }

   public void afterBreak(Link.Ctx c, ServerPlayer p, BlockPos pos, BlockState st) {
   }

   public UUID eyesOf(Link.Ctx c, ServerPlayer p) {
      return null;
   }

   public List<UUID> hidden(Link.Ctx c) {
      return List.of();
   }

   public String hud(Link.Ctx c, LivingEntity p) {
      return null;
   }

   /** Text for the player that is currently "the punisher" (or for both when the link has no roles). */
   public String textOf(Link.Ctx c, String lang, boolean asM) {
      String s = !this.roles
         ? I18n.pick(lang, this.both, this.bothEn)
         : (asM ? I18n.pick(lang, this.forM, this.forMEn) : I18n.pick(lang, this.forV, this.forVEn));
      return s.replace("{M}", c.mn()).replace("{V}", c.vn());
   }

   public String text(Link.Ctx c, LivingEntity forWho) {
      return this.textOf(c, I18n.lang(forWho), this.roles && c.isM(forWho));
   }

   /** Text of the other twin (used for the "your friend sees this" line). */
   public String textOther(Link.Ctx c, LivingEntity forWho) {
      return this.textOf(c, I18n.lang(forWho), !(this.roles && c.isM(forWho)));
   }

   public static final class Ctx {
      public LivingEntity a;
      public LivingEntity b;
      public LivingEntity m;
      public LivingEntity v;
      public ServerLevel level;
      public int t;
      public int total;

      public Ctx() {
      }

      public boolean same() {
         return this.a != null && this.b != null && this.a.level() == this.b.level();
      }

      public LivingEntity other(Entity e) {
         return e == this.a ? this.b : (e == this.b ? this.a : (e != null && this.a != null && e.getUUID().equals(this.a.getUUID()) ? this.b : this.a));
      }

      public boolean isM(Entity e) {
         return this.m != null && e != null && e.getUUID().equals(this.m.getUUID());
      }

      public boolean isV(Entity e) {
         return this.v != null && e != null && e.getUUID().equals(this.v.getUUID());
      }

      public boolean inPair(Entity e) {
         return e != null && (this.a != null && this.a.getUUID().equals(e.getUUID()) || this.b != null && this.b.getUUID().equals(e.getUUID()));
      }

      public String mn() {
         return U.name(this.m);
      }

      public String vn() {
         return U.name(this.v);
      }
   }
}
