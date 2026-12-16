package ru.siam;

import com.mojang.math.Transformation;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Display.BillboardConstraints;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.entity.Display.TextDisplay;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.animal.chicken.ChickenSoundVariant;
import net.minecraft.world.entity.animal.cow.CowSoundVariant;
import net.minecraft.world.entity.animal.pig.PigSoundVariant;
import net.minecraft.world.entity.animal.wolf.WolfSoundVariant;
import net.minecraft.world.entity.animal.wolf.WolfSoundVariants.SoundSet;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.WallSkullBlock;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class LinksC {
   static Entity find(UUID id) {
      return id == null ? null : LinksA.Potato.find(id);
   }

   private LinksC() {
   }

   static final class Faces extends Link {
      int placed;

      Faces() {
         super(
            "faces",
            "Твоё лицо",
            "Your Face",
            "Каждый блок, который ставит {V}, превращается в ТВОЮ голову.",
            "Every block {V} places turns into YOUR head.",
            "Каждый блок, который ты ставишь, становится лицом {M}. Стройся.",
            "Every block you place becomes {M}'s face. Keep building."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.placed = 0;
      }

      @Override
      public InteractionResult onUseBlock(Link.Ctx c, ServerPlayer p, ItemStack stack, BlockHitResult hit) {
         if (c.isV(p) && stack.getItem() instanceof BlockItem && !stack.is(Items.PLAYER_HEAD)) {
            ServerLevel l = p.level();
            BlockPos clicked = hit.getBlockPos();
            BlockState cs = l.getBlockState(clicked);
            if (p.isSecondaryUseActive()
               || !(cs.getBlock() instanceof EntityBlock)
                  && !cs.is(BlockTags.DOORS)
                  && !cs.is(BlockTags.TRAPDOORS)
                  && !cs.is(BlockTags.BUTTONS)
                  && !cs.is(BlockTags.FENCE_GATES)
                  && !cs.is(BlockTags.BEDS)
                  && !cs.is(Blocks.CRAFTING_TABLE)
                  && !cs.is(Blocks.LEVER)) {
               BlockPos pos = cs.canBeReplaced() ? clicked : clicked.relative(hit.getDirection());
               if (l.getBlockState(pos).canBeReplaced() && l.isInWorldBounds(pos)) {
                  Direction face = hit.getDirection();
                  BlockState head = face.getAxis().isHorizontal() && !cs.canBeReplaced()
                     ? (BlockState)Blocks.PLAYER_WALL_HEAD.defaultBlockState().setValue(WallSkullBlock.FACING, face)
                     : (BlockState)Blocks.PLAYER_HEAD.defaultBlockState().setValue(SkullBlock.ROTATION, RotationSegment.convertToSegment(p.getYRot() + 180.0F));
                  if (!l.isUnobstructed(head, pos, CollisionContext.empty())) {
                     return InteractionResult.PASS;
                  }

                  l.setBlock(pos, head, 3);
                  if (l.getBlockEntity(pos) instanceof SkullBlockEntity be) {
                     be.applyComponentsFromItemStack(Items2.head(c.m));
                     be.setChanged();
                     l.sendBlockUpdated(pos, head, head, 3);
                     Siam.later(3, () -> {
                        if (l.getBlockEntity(pos) instanceof SkullBlockEntity be2) {
                           for (ServerPlayer sp : l.players()) {
                              sp.connection.send(be2.getUpdatePacket());
                           }
                        }
                     });
                  }

                  if (!p.isCreative()) {
                     stack.shrink(1);
                  }

                  p.swing(InteractionHand.MAIN_HAND, true);
                  this.placed++;
                  Vec3 at = Vec3.atCenterOf(pos);
                  U.sound(l, at, SoundEvents.STONE_PLACE, 1.0F, 1.0F);
                  U.sound(l, at, SoundEvents.VILLAGER_AMBIENT, 1.0F, 1.3F + U.RNG.nextFloat() * 0.4F);
                  U.fx(l, ParticleTypes.POOF, at, 6, 0.25, 0.02);
                  if (this.placed == 1 || this.placed % 10 == 0) {
                     U.bar(p, I18n.s(p, "§eЛицо %s №%d", "§eFace of %s #%d", c.mn(), this.placed));
                  }

                  return InteractionResult.SUCCESS;
               } else {
                  return InteractionResult.PASS;
               }
            } else {
               return InteractionResult.PASS;
            }
         } else {
            return InteractionResult.PASS;
         }
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         return c.isM(p)
            ? I18n.s(p, "§eЛиц поставлено: §f%d", "§eFaces placed: §f%d", this.placed)
            : I18n.s(p, "§eКаждый блок — лицо %s. §fЛиц: %d", "§eEvery block is %s's face. §fFaces: %d", c.mn(), this.placed);
      }
   }

   static final class Giant extends Link {
      boolean wasGround = true;
      double walked;
      Vec3 lastPos;

      Giant() {
         super(
            "giant",
            "Великан и кроха",
            "Giant and Mite",
            "Ты ВЕЛИКАН! Топчи {V}!",
            "You are a GIANT! Stomp {V}!",
            "Ты кроха. А {M} — великан. Беги.",
            "You are a mite. And {M} is a giant. Run."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.lastPos = null;
         this.walked = 0.0;
         if (c.m != null) {
            U.sound(c.m, SoundEvents.RAVAGER_ROAR, 2.0F, 0.6F);
            U.fx(c.level, ParticleTypes.POOF, c.m.position().add(0.0, 2.0, 0.0), 60, 1.5, 0.1);
         }
      }

      @Override
      public void tick(Link.Ctx c) {
         LivingEntity m = c.m;
         LivingEntity v = c.v;
         if (m != null && v != null) {
            U.scale(m, "giant", 4.0);
            U.attr(m, Attributes.STEP_HEIGHT, "giant", 2.4, Operation.ADD_VALUE);
            U.attr(m, Attributes.BLOCK_INTERACTION_RANGE, "giant", 5.0, Operation.ADD_VALUE);
            U.attr(m, Attributes.ENTITY_INTERACTION_RANGE, "giant", 5.0, Operation.ADD_VALUE);
            U.attr(m, Attributes.SAFE_FALL_DISTANCE, "giant", 10.0, Operation.ADD_VALUE);
            U.attr(m, Attributes.MOVEMENT_SPEED, "giant", 0.35, Operation.ADD_MULTIPLIED_TOTAL);
            U.scale(v, "giant", 0.25);
            if (this.lastPos != null && m.onGround()) {
               this.walked = this.walked + Math.sqrt(Math.pow(m.getX() - this.lastPos.x, 2.0) + Math.pow(m.getZ() - this.lastPos.z, 2.0));
               if (this.walked > 3.2) {
                  this.walked = 0.0;
                  U.sound(m, SoundEvents.RAVAGER_STEP, 2.0F, 0.5F);
               }
            }

            this.lastPos = m.position();
            boolean g = m.onGround();
            if (g && !this.wasGround) {
               this.stomp(c);
            }

            this.wasGround = g;
         }
      }

      void stomp(Link.Ctx c) {
         LivingEntity m = c.m;
         LivingEntity v = c.v;
         ServerLevel l = (ServerLevel)m.level();
         U.fx(l, ParticleTypes.EXPLOSION, m.position(), 4, 2.0, 0.0);
         U.fx(l, ParticleTypes.CLOUD, m.position(), 40, 3.0, 0.05);
         U.sound(m, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 0.5F);
         if (v.level() == m.level() && v.distanceTo(m) < 9.0F) {
            Vec3 out = v.position().subtract(m.position());
            out = new Vec3(out.x, 0.0, out.z);
            out = out.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : out.normalize();
            Siam.safe(v, 60);
            U.vel(v, out.scale(0.8).add(0.0, 0.9, 0.0));
            U.title(v, I18n.s(v, "§6§lТОП!", "§6§lSTOMP!"), "", 15);
         }
      }

      @Override
      public void end(Link.Ctx c) {
         for (LivingEntity e : new LivingEntity[]{c.a, c.b}) {
            if (e != null) {
               U.unattr(e, Attributes.SCALE, "giant");
               U.unattr(e, Attributes.STEP_HEIGHT, "giant");
               U.unattr(e, Attributes.BLOCK_INTERACTION_RANGE, "giant");
               U.unattr(e, Attributes.ENTITY_INTERACTION_RANGE, "giant");
               U.unattr(e, Attributes.SAFE_FALL_DISTANCE, "giant");
               U.unattr(e, Attributes.MOVEMENT_SPEED, "giant");
            }
         }
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         return c.isM(p)
            ? I18n.s(p, "§6Ты великан. §fПрыгни рядом с %s", "§6You are a giant. §fJump next to %s", c.vn())
            : I18n.s(p, "§6Ты кроха. §fНе попадайся под ноги", "§6You are a mite. §fStay out from underfoot");
      }
   }

   static final class Graffiti extends Link {
      final List<UUID> tags = new ArrayList<>();
      int denied;

      Graffiti() {
         super(
            "graffiti",
            "Запрещено",
            "Forbidden",
            "{V} не может сломать НИ ОДНОГО блока. На каждом будет твоя подпись. А ты можешь всё.",
            "{V} cannot break a SINGLE block. Every one will carry your signature. And you can do anything.",
            "Ты не можешь сломать ни одного блока. {M} запретил. Лично.",
            "You cannot break a single block. {M} forbade it. Personally."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.denied = 0;
      }

      @Override
      public boolean beforeBreak(Link.Ctx c, ServerPlayer p, BlockPos pos, BlockState st) {
         if (!c.isV(p)) {
            return true;
         }

         this.denied++;
         ServerLevel l = p.level();
         Direction face = null;
         if (p.pick(8.0, 1.0F, false) instanceof BlockHitResult bh && bh.getBlockPos().equals(pos)) {
            face = bh.getDirection();
         }

         if (face == null) {
            face = Direction.getApproximateNearest(p.getEyePosition().subtract(Vec3.atCenterOf(pos)));
         }

         this.spray(c, l, pos, face);
         return false;
      }

      void spray(Link.Ctx c, ServerLevel l, BlockPos pos, Direction face) {
         Vec3 n = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
         Vec3 at = Vec3.atCenterOf(pos).add(n.scale(0.51));

         for (TextDisplay old : l.getEntitiesOfClass(TextDisplay.class, new AABB(at, at).inflate(0.2), e -> e.entityTags().contains("siam_graffiti"))) {
            Siam.kill(old);
         }

         var td = (TextDisplay)EntityType.TEXT_DISPLAY.create(l, EntitySpawnReason.COMMAND);
         if (td != null) {
            td.setText(
               Component.literal(I18n.s(c.m, "ЗАПРЕЩЕНО", "FORBIDDEN"))
                  .withStyle(s -> s.withColor(16719904).withBold(true))
                  .append(Component.literal("\n— " + c.mn()).withStyle(s -> s.withColor(16736352).withBold(false).withItalic(true)))
            );
            td.setBackgroundColor(0);
            td.setLineWidth(200);
            td.setBillboardConstraints(BillboardConstraints.FIXED);
            float yaw = 0.0F;
            float pitch = 0.0F;
            if (face.getAxis().isHorizontal()) {
               yaw = face.toYRot();
            } else {
               pitch = face == Direction.UP ? -90.0F : 90.0F;
            }

            float tilt = (U.RNG.nextFloat() - 0.5F) * 0.35F;
            td.setTransformation(new Transformation(new Vector3f(0.0F, -0.25F, 0.0F), new Quaternionf().rotateZ(tilt), new Vector3f(0.62F, 0.62F, 0.62F), null));
            td.snapTo(at.x, at.y, at.z, yaw, pitch);
            td.addTag("siam_graffiti");
            l.addFreshEntity(Siam.tmp(td));
            this.tags.add(td.getUUID());

            while (this.tags.size() > 80) {
               Entity e = LinksC.find(this.tags.remove(0));
               if (e != null) {
                  Siam.kill(e);
               }
            }

            U.fx(l, U.dust(16715792, 1.3F), at, 25, 0.3, 0.0);
            U.sound(l, at, SoundEvents.FIRE_EXTINGUISH, 1.0F, 1.8F);
            U.sound(l, at, SoundEvents.VILLAGER_NO, 1.2F, 1.0F);
            U.bar(c.v, I18n.s(c.v, "§c§lЗАПРЕЩЕНО. §f— %s", "§c§lFORBIDDEN. §f— %s", c.mn()));
            if (c.m instanceof ServerPlayer mp) {
               mp.sendOverlayMessage(
                  Component.literal(
                     I18n.s(mp, "§c%s пытался сломать блок. Запрещено (%d)", "§c%s tried to break a block. Forbidden (%d)", c.vn(), this.denied)
                  )
               );
            }
         }
      }

      @Override
      public void end(Link.Ctx c) {
         List<UUID> copy = new ArrayList<>(this.tags);
         this.tags.clear();
         Siam.later(1200, () -> {
            for (UUID id : copy) {
               Entity e = LinksC.find(id);
               if (e != null) {
                  Siam.kill(e);
               }
            }
         });
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         return c.isM(p)
            ? I18n.s(p, "§c%s не может ломать блоки. §fЗапретов: %d", "§c%s cannot break blocks. §fDenied: %d", c.vn(), this.denied)
            : I18n.s(p, "§cЛомать запрещено. §fПопыток: %d", "§cBreaking is forbidden. §fAttempts: %d", this.denied);
      }
   }

   static final class Leash extends Link {
      static final String KIND = "whistle";
      UUID knot;
      long readyAt;
      int barks;

      Leash() {
         super(
            "leash",
            "Поводок",
            "Leash",
            "{V} у тебя на поводке! Дальше 5 блоков не уйдёт. Свисток (кость, ПКМ) — и он гавкает.",
            "{V} is on your leash! They can't get more than 5 blocks away. Whistle (bone, right-click) and they bark.",
            "Ты на поводке у {M}. Дальше 5 блоков не уйти. Свистнет — гавкнешь.",
            "You are on {M}'s leash. You can't go more than 5 blocks away. They whistle — you bark."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.knot = null;
         this.readyAt = 0L;
         this.barks = 0;
         if (c.m != null && !Items2.has(c.m, "whistle")) {
            Items2.give(
               c.m,
               Items2.make(
                  Items.BONE,
                  1,
                  "whistle",
                  I18n.s(c.m, "§e§lСвисток", "§e§lWhistle"),
                  I18n.s(c.m, "§7ПКМ — свистнуть %s", "§7Right-click to whistle at %s", c.vn())
               )
            );
         }
      }

      Mob knot(Link.Ctx c) {
         Entity e = LinksC.find(this.knot);
         if (e instanceof Mob mb && mb.isAlive() && mb.level() == c.v.level()) {
            return mb;
         } else {
            if (e != null) {
               Siam.kill(e);
            }

            ServerLevel l = (ServerLevel)c.v.level();
            var mb = (Mob)EntityType.BAT.create(l, EntitySpawnReason.COMMAND);
            if (mb == null) {
               return null;
            }

            mb.setNoAi(true);
            mb.setSilent(true);
            mb.setNoGravity(true);
            mb.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, -1, 0, false, false));
            mb.setPersistenceRequired();
            mb.addTag("siam_invuln");
            mb.snapTo(c.v.getX(), c.v.getY() + c.v.getBbHeight() * 0.6, c.v.getZ());
            l.addFreshEntity(Siam.tmp(mb));
            Siam.ghost(mb);
            this.knot = mb.getUUID();
            return mb;
         }
      }

      @Override
      public void tick(Link.Ctx c) {
         LivingEntity m = c.m;
         LivingEntity v = c.v;
         if (m != null && v != null) {
            if (m.level() == v.level()) {
               Mob k = this.knot(c);
               if (k != null) {
                  k.setPos(v.getX(), v.getY() + v.getBbHeight() * 0.62, v.getZ());
                  if (k.getLeashHolder() != m) {
                     k.setLeashedTo(m, true);
                  }

                  double d = v.distanceTo(m);
                  if (d > 11.0) {
                     Vec3 to = m.position().add(v.position().subtract(m.position()).normalize().scale(4.0));
                     U.tp(v, to.x, m.getY(), to.z);
                  } else if (d > 5.0) {
                     Vec3 dir = m.position().subtract(v.position()).normalize();
                     double pull = Math.min(1.2, (d - 5.0) * 0.35);
                     double var10003 = dir.x * pull;
                     double var10005 = dir.y * pull;
                     U.vel(v, new Vec3(var10003, Math.max(v.getDeltaMovement().y, var10005 + 0.05), dir.z * pull));
                     if (c.t % 10 == 0) {
                        U.sound(v, SoundEvents.LEAD_TIED, 0.8F, 1.4F);
                     }
                  }
               }
            }
         }
      }

      @Override
      public InteractionResult onUseItem(Link.Ctx c, ServerPlayer p, ItemStack stack) {
         if (!Items2.is(stack, "whistle")) {
            return InteractionResult.PASS;
         }

         if (!c.isM(p) || c.v == null) {
            return InteractionResult.FAIL;
         }

         if (Siam.now < this.readyAt) {
            return InteractionResult.FAIL;
         }

         this.readyAt = Siam.now + 40L;
         p.getCooldowns().addCooldown(stack, 40);
         this.bark(c, p);
         return InteractionResult.SUCCESS;
      }

      void bark(Link.Ctx c, LivingEntity m) {
         this.barks++;
         U.sound(m, (SoundEvent)SoundEvents.NOTE_BLOCK_FLUTE.value(), 2.0F, 2.0F);
         Siam.later(4, () -> U.sound(m, (SoundEvent)SoundEvents.NOTE_BLOCK_FLUTE.value(), 2.0F, 1.6F));
         LivingEntity v = c.v;
         Siam.later(10, () -> {
            LivingEntity v2 = Siam.living(v.getUUID());
            if (v2 != null) {
               WolfSoundVariant set = (WolfSoundVariant)SoundEvents.WOLF_SOUNDS.get(SoundSet.CLASSIC);
               U.sound(v2, set.adultSounds().ambientSound(), 3.0F, 1.0F);
               Siam.later(5, () -> U.sound(v2, set.adultSounds().ambientSound(), 3.0F, 1.1F));
               U.vel(v2, new Vec3(0.0, 0.42, 0.0));
               Vec3 to = m.getEyePosition().subtract(v2.getEyePosition());
               float yaw = (float)(Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0);
               Fly.look(v2, yaw, 0.0F);
               U.chatAll("<%s> Гав!", "<%s> Woof!", U.name(v2));
               U.title(v2, I18n.s(v2, "§e§lГАВ!", "§e§lWOOF!"), "", 15);
            }
         });
      }

      @Override
      public void end(Link.Ctx c) {
         Entity k = LinksC.find(this.knot);
         if (k instanceof Mob mb) {
            mb.removeLeash();
         }

         if (k != null) {
            Siam.kill(k);
         }

         this.knot = null;
         Items2.removeAll(c.a, "whistle");
         Items2.removeAll(c.b, "whistle");
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         return c.isM(p)
            ? I18n.s(p, "§eПоводок у тебя. §fСвисток — ПКМ костью. Гавков: %d", "§eYou hold the leash. §fWhistle — right-click with a bone. Barks: %d", this.barks)
            : I18n.s(p, "§eТы на поводке у %s. §fГавков: %d", "§eYou are on %s's leash. §fBarks: %d", c.mn(), this.barks);
      }
   }

   static final class Morph extends Link {
      static final LinksC.Morph.Kind[] KINDS = new LinksC.Morph.Kind[]{
         new LinksC.Morph.Kind(
            EntityType.PIG,
            "СВИНЬЯ",
            0.9,
            (SoundEvent)((PigSoundVariant)SoundEvents.PIG_SOUNDS.get(net.minecraft.world.entity.animal.pig.PigSoundVariants.SoundSet.CLASSIC))
               .adultSounds()
               .ambientSound()
               .value()
         ),
         new LinksC.Morph.Kind(
            EntityType.COW,
            "КОРОВА",
            1.4,
            (SoundEvent)((CowSoundVariant)SoundEvents.COW_SOUNDS.get(net.minecraft.world.entity.animal.cow.CowSoundVariants.SoundSet.CLASSIC))
               .ambientSound()
               .value()
         ),
         new LinksC.Morph.Kind(
            EntityType.CHICKEN,
            "КУРИЦА",
            0.7,
            (SoundEvent)((ChickenSoundVariant)SoundEvents.CHICKEN_SOUNDS.get(net.minecraft.world.entity.animal.chicken.ChickenSoundVariants.SoundSet.CLASSIC))
               .adultSounds()
               .ambientSound()
               .value()
         ),
         new LinksC.Morph.Kind(EntityType.SHEEP, "ОВЦА", 1.3, SoundEvents.SHEEP_AMBIENT)
      };
      UUID mob;
      int kind = -1;
      int cd;
      int morphs;

      Morph() {
         super(
            "morph",
            "Перевоплощение",
            "Shapeshift",
            "Ударь {V} — и он превратится в животное. Ещё удар — в другое.",
            "Hit {V} and they turn into an animal. Hit again — into another one.",
            "Каждый удар {M} превращает тебя в животное. Ник останется.",
            "Every hit from {M} turns you into an animal. Your name stays."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.mob = null;
         this.kind = -1;
         this.cd = 0;
         this.morphs = 0;
      }

      void morph(Link.Ctx c) {
         LivingEntity v = c.v;
         Entity old = LinksC.find(this.mob);
         if (old != null) {
            Siam.kill(old);
         }

         int k;
         do {
            k = U.RNG.nextInt(KINDS.length);
         } while (k == this.kind);

         this.kind = k;
         this.morphs++;
         LinksC.Morph.Kind kd = KINDS[k];
         ServerLevel l = (ServerLevel)v.level();
         var m = (Mob)kd.type.create(l, EntitySpawnReason.COMMAND);
         if (m != null) {
            m.setNoAi(true);
            m.setNoGravity(true);
            m.setPersistenceRequired();
            m.setCustomName(Component.literal(U.name(v)));
            m.setCustomNameVisible(true);
            m.addTag("siam_invuln");
            m.addTag("siam_morph");
            m.snapTo(v.getX(), v.getY(), v.getZ(), v.getYRot(), 0.0F);
            l.addFreshEntity(Siam.tmp(m));
            Siam.ghost(m);
            this.mob = m.getUUID();
            U.scale(v, "morph", Math.max(0.35, kd.height / 1.8));
            U.fx(l, ParticleTypes.POOF, v.position().add(0.0, 0.8, 0.0), 30, 0.5, 0.05);
            U.fx(l, ParticleTypes.WITCH, v.position().add(0.0, 1.0, 0.0), 20, 0.5, 0.1);
            U.sound(v, SoundEvents.EVOKER_CAST_SPELL, 2.0F, 1.2F);
            U.sound(v, kd.sound, 2.0F, 1.0F);
            U.title(v, I18n.s(v, "§d§lТЫ %s!", "§d§lYOU ARE A %s!", kindName(kd, I18n.lang(v))), I18n.s(v, "§fСпасибо, %s", "§fThanks, %s", c.mn()), 30);
            U.bar(c.m, I18n.s(c.m, "§d%s теперь %s", "§d%s is now a %s", c.vn(), kindName(kd, I18n.lang(c.m)).toLowerCase()));
         }
      }

      @Override
      public void tick(Link.Ctx c) {
         if (this.cd > 0) {
            this.cd--;
         }

         LivingEntity v = c.v;
         Entity m = LinksC.find(this.mob);
         if (v != null && m != null) {
            if (m.level() != v.level()) {
               Siam.kill(m);
               this.mob = null;
            } else {
               m.setPos(v.getX(), v.getY(), v.getZ());
               m.setYRot(v.getYRot());
               if (m instanceof LivingEntity lm) {
                  lm.setYHeadRot(v.getYHeadRot());
                  lm.setYBodyRot(v.getYRot());
               }

               if (this.kind == 2 && v.getDeltaMovement().y < -0.1) {
                  Siam.safe(v, 10);
               }

               if (c.t % 120 == 0) {
                  U.sound(v, KINDS[this.kind].sound, 1.5F, 1.0F);
               }
            }
         }
      }

      @Override
      public InteractionResult onAttack(Link.Ctx c, ServerPlayer p, Entity target) {
         boolean hitV = c.isV(target) || this.mob != null && target.getUUID().equals(this.mob);
         if (c.isM(p) && hitV) {
            if (this.cd == 0) {
               this.cd = 10;
               this.morph(c);
            }

            return InteractionResult.FAIL;
         } else {
            return InteractionResult.PASS;
         }
      }

      @Override
      public List<UUID> hidden(Link.Ctx c) {
         return this.mob != null && c.v != null ? List.of(c.v.getUUID()) : List.of();
      }

      @Override
      public void end(Link.Ctx c) {
         Entity m = LinksC.find(this.mob);
         if (m != null) {
            Siam.kill(m);
         }

         this.mob = null;

         for (LivingEntity e : new LivingEntity[]{c.a, c.b}) {
            if (e != null) {
               U.unattr(e, Attributes.SCALE, "morph");
            }
         }
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         String now = this.kind >= 0 && this.mob != null
            ? kindName(KINDS[this.kind], I18n.lang(p)).toLowerCase()
            : I18n.s(p, "человек", "human");
         return c.isM(p)
            ? I18n.s(p, "§dБей %s! §fСейчас он: %s", "§dHit %s! §fRight now: %s", c.vn(), now)
            : I18n.s(p, "§dТы сейчас: §f%s", "§dYou are now: §f%s", now);
      }

      static String kindName(LinksC.Morph.Kind kd, String lang) {
         return I18n.EN.equals(lang) ? kd.type.getDescription().getString().toUpperCase() : kd.name;
      }

      record Kind(EntityType<? extends Mob> type, String name, double height, SoundEvent sound) {
         Kind {
         }
      }
   }

   static final class Pocket extends Link {
      boolean held;
      boolean wasSwing;
      long heldAt;
      int throwsN;

      Pocket() {
         super(
            "pocket",
            "Карманный друг",
            "Pocket Friend",
            "{V} крошечный. ПКМ по нему — взять в руку. Взмах рукой — бросить как мяч.",
            "{V} is tiny. Right-click them to pick them up. Swing your arm to throw them like a ball.",
            "Ты крошечный. {M} может взять тебя в руку и бросить. Ты прыгаешь как мяч.",
            "You are tiny. {M} can pick you up and throw you. You bounce like a ball."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.held = false;
         this.throwsN = 0;
      }

      @Override
      public void tick(Link.Ctx c) {
         LivingEntity m = c.m;
         LivingEntity v = c.v;
         if (m != null && v != null) {
            U.scale(v, "pocket", 0.2);
            U.attr(v, Attributes.FALL_DAMAGE_MULTIPLIER, "pocket", -1.0, Operation.ADD_MULTIPLIED_TOTAL);
            boolean sw = m.swinging;
            if (this.held) {
               if (m.level() != v.level() || !m.isAlive() || !v.isAlive()) {
                  this.drop(v);
                  return;
               }

               U.attr(v, Attributes.GRAVITY, "pocket_hold", -1.0, Operation.ADD_MULTIPLIED_TOTAL);
               Vec3 look = m.getLookAngle();
               Vec3 right = new Vec3(-look.z, 0.0, look.x).normalize();
               double s = m.getScale();
               Vec3 hand = m.getEyePosition().add(look.scale(0.85 * s)).add(right.scale(0.42 * s)).add(0.0, -0.45 * s, 0.0);
               Vec3 d = hand.subtract(v.position());
               if (d.length() > 3.0) {
                  U.tp(v, hand.x, hand.y, hand.z);
               } else {
                  U.vel(v, d.scale(0.9));
               }

               if (sw && !this.wasSwing && Siam.now - this.heldAt > 8L) {
                  this.throwIt(c);
               }
            }

            this.wasSwing = sw;
         }
      }

      void drop(LivingEntity v) {
         this.held = false;
         U.unattr(v, Attributes.GRAVITY, "pocket_hold");
      }

      void throwIt(Link.Ctx c) {
         LivingEntity m = c.m;
         LivingEntity v = c.v;
         this.drop(v);
         this.throwsN++;
         Vec3 look = m.getLookAngle();
         U.vel(v, look.scale(2.1).add(0.0, 0.35, 0.0));
         Siam.safe(v, 200);
         Fly.spin(v, 20);
         U.sound(m, SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 1.2F);
         U.sound(v, SoundEvents.WIND_CHARGE_THROW, 1.5F, 1.4F);

         for (int i = 1; i <= 15; i++) {
            Siam.later(i, () -> {
               LivingEntity v2 = Siam.living(v.getUUID());
               if (v2 != null) {
                  U.fx((ServerLevel)v2.level(), ParticleTypes.CRIT, v2.position(), 2, 0.05, 0.0);
               }
            });
         }

         U.title(v, I18n.s(v, "§e§lБРОСОК!", "§e§lTHROW!"), "", 15);
      }

      @Override
      public InteractionResult onUseEntity(Link.Ctx c, ServerPlayer p, Entity target) {
         if (c.isM(p) && c.isV(target) && !this.held) {
            this.held = true;
            this.heldAt = Siam.now;
            U.sound(p, SoundEvents.ITEM_PICKUP, 1.5F, 0.6F);
            U.title(
               target,
               I18n.s(target, "§e§lТЕБЯ ВЗЯЛИ В РУКУ", "§e§lYOU WERE PICKED UP"),
               I18n.s(target, "§f%s держит тебя", "§f%s is holding you", p.getName().getString()),
               30
            );
            return InteractionResult.SUCCESS;
         } else {
            return InteractionResult.PASS;
         }
      }

      @Override
      public InteractionResult onAttack(Link.Ctx c, ServerPlayer p, Entity target) {
         if (this.held && c.isM(p) && c.isV(target)) {
            if (Siam.now - this.heldAt > 8L) {
               this.throwIt(c);
            }

            return InteractionResult.FAIL;
         } else {
            return InteractionResult.PASS;
         }
      }

      @Override
      public void end(Link.Ctx c) {
         this.held = false;

         for (LivingEntity e : new LivingEntity[]{c.a, c.b}) {
            if (e != null) {
               U.unattr(e, Attributes.SCALE, "pocket");
               U.unattr(e, Attributes.GRAVITY, "pocket_hold");
               U.unattr(e, Attributes.FALL_DAMAGE_MULTIPLIER, "pocket");
            }
         }
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         if (c.isM(p)) {
            return this.held
               ? I18n.s(p, "§eДержишь %s. §fВзмах рукой — бросить", "§eYou are holding %s. §fSwing your arm to throw", c.vn())
               : I18n.s(p, "§eПКМ по %s — взять. §fБросков: %d", "§eRight-click %s to pick up. §fThrows: %d", c.vn(), this.throwsN);
         } else {
            return this.held
               ? I18n.s(p, "§eТы в руке у %s", "§eYou are in %s's hand", c.mn())
               : I18n.s(p, "§eТы крошечный. §fБросков: %d", "§eYou are tiny. §fThrows: %d", this.throwsN);
         }
      }
   }

   static final class Sapling extends Link {
      final List<UUID> saplings = new ArrayList<>();
      final Map<UUID, Long> bit = new HashMap<>();
      int total;
      int killed;

      Sapling() {
         super(
            "sapling",
            "Злой саженец",
            "Angry Sapling",
            "Срубишь бревно — за {V} погонится злой саженец. Сколько брёвен — столько саженцев.",
            "Chop a log and an angry sapling chases {V}. Every log — one more sapling.",
            "Каждое бревно, которое срубит {M}, — злой саженец, который бежит за ТОБОЙ. Ударь его, чтобы убить.",
            "Every log {M} chops spawns an angry sapling that runs at YOU. Hit it to kill it."
         );
      }

      @Override
      public void start(Link.Ctx c) {
         this.saplings.clear();
         this.bit.clear();
         this.total = 0;
         this.killed = 0;
      }

      static BlockState saplingFor(BlockState log) {
         String n = log.getBlock().builtInRegistryHolder().key().identifier().getPath();
         if (n.contains("birch")) {
            return Blocks.BIRCH_SAPLING.defaultBlockState();
         } else if (n.contains("spruce")) {
            return Blocks.SPRUCE_SAPLING.defaultBlockState();
         } else if (n.contains("jungle")) {
            return Blocks.JUNGLE_SAPLING.defaultBlockState();
         } else if (n.contains("acacia")) {
            return Blocks.ACACIA_SAPLING.defaultBlockState();
         } else if (n.contains("dark_oak")) {
            return Blocks.DARK_OAK_SAPLING.defaultBlockState();
         } else if (n.contains("cherry")) {
            return Blocks.CHERRY_SAPLING.defaultBlockState();
         } else {
            return n.contains("pale") ? Blocks.PALE_OAK_SAPLING.defaultBlockState() : Blocks.OAK_SAPLING.defaultBlockState();
         }
      }

      @Override
      public void afterBreak(Link.Ctx c, ServerPlayer p, BlockPos pos, BlockState st) {
         if (c.isM(p) && st.is(BlockTags.LOGS) && c.v != null) {
            this.saplings.removeIf(id -> LinksC.find(id) == null);
            if (this.saplings.size() >= 16) {
               U.bar(p, I18n.s(p, "§2Саженцев и так 16. Хватит", "§2There are already 16 saplings. Enough"));
            } else {
               this.spawn(c, pos, st);
            }
         }
      }

      double groundY(ServerLevel l, double x, double z, LivingEntity v) {
         double hy = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(x), (int)Math.floor(z));
         double dx = v.getX() - x;
         double dz = v.getZ() - z;
         return dx * dx + dz * dz < 64.0 && Math.abs(hy - v.getY()) > 2.0 ? v.getY() : hy;
      }

      void spawn(Link.Ctx c, BlockPos pos, BlockState st) {
         LivingEntity v = c.v;
         ServerLevel l = (ServerLevel)v.level();
         Vec3 at = Vec3.atBottomCenterOf(pos);
         if (v.level() != c.m.level() || v.position().distanceTo(at) > 40.0) {
            double a = U.RNG.nextDouble() * Math.PI * 2.0;
            at = new Vec3(v.getX() + Math.cos(a) * 12.0, 0.0, v.getZ() + Math.sin(a) * 12.0);
         }

         at = new Vec3(at.x, this.groundY(l, at.x, at.z, v), at.z);
         var stand = (ArmorStand)EntityType.ARMOR_STAND.create(l, EntitySpawnReason.COMMAND);
         if (stand != null) {
            stand.setInvisible(true);
            stand.setNoGravity(true);
            stand.setSilent(true);
            stand.setCustomName(Component.literal(I18n.s(c.m, "§2Злой саженец ", "§2Angry Sapling ") + c.mn()));
            stand.setCustomNameVisible(true);
            stand.addTag("siam_sapling");
            stand.addTag("siam_invuln");
            U.scale(stand, "sapling", 0.55);
            stand.snapTo(at.x, at.y, at.z, U.RNG.nextFloat() * 360.0F, 0.0F);
            l.addFreshEntity(Siam.tmp(stand));
            Siam.ghost(stand);
            var d = (BlockDisplay)EntityType.BLOCK_DISPLAY.create(l, EntitySpawnReason.COMMAND);
            if (d != null) {
               d.setBlockState(saplingFor(st));
               d.setTransformation(new Transformation(new Vector3f(-0.6F, -0.55F, -0.6F), null, new Vector3f(1.2F, 1.2F, 1.2F), null));
               d.snapTo(at.x, at.y, at.z);
               l.addFreshEntity(Siam.tmp(d));
               d.startRiding(stand, true, false);
            }

            this.saplings.add(stand.getUUID());
            this.total++;
            U.fx(l, ParticleTypes.HAPPY_VILLAGER, at.add(0.0, 0.5, 0.0), 20, 0.4, 0.1);
            U.fx(l, ParticleTypes.POOF, at.add(0.0, 0.5, 0.0), 10, 0.3, 0.05);
            U.sound(l, at, SoundEvents.WITCH_CELEBRATE, 1.5F, 1.7F);
            U.sound(l, at, SoundEvents.GRASS_PLACE, 1.5F, 0.8F);
            U.title(
               v,
               I18n.s(v, "§2§lЗЛОЙ САЖЕНЕЦ!", "§2§lANGRY SAPLING!"),
               I18n.s(v, "§fОн идёт за тобой. Саженцев: %d", "§fIt is coming for you. Saplings: %d", this.saplings.size()),
               30
            );
         }
      }

      void kill(Entity stand) {
         U.fx((ServerLevel)stand.level(), ParticleTypes.POOF, stand.position().add(0.0, 0.4, 0.0), 15, 0.3, 0.05);
         U.fx((ServerLevel)stand.level(), ParticleTypes.COMPOSTER, stand.position().add(0.0, 0.4, 0.0), 15, 0.3, 0.05);
         U.sound(stand, SoundEvents.GRASS_BREAK, 1.5F, 1.0F);

         for (Entity pass : stand.getPassengers()) {
            Siam.kill(pass);
         }

         Siam.kill(stand);
      }

      @Override
      public void tick(Link.Ctx c) {
         LivingEntity v = c.v;

         for (UUID id : new ArrayList<>(this.saplings)) {
            Entity e = LinksC.find(id);
            if (!(e instanceof LivingEntity st && e.isAlive())) {
               this.saplings.remove(id);
            } else if (v != null && v.isAlive() && e.level() == v.level()) {
               ServerLevel l = (ServerLevel)e.level();
               Vec3 to = v.position().subtract(e.position());
               Vec3 flat = new Vec3(to.x, 0.0, to.z);
               double dist = flat.length();
               if (dist > 48.0) {
                  double a = U.RNG.nextDouble() * Math.PI * 2.0;
                  double nx = v.getX() + Math.cos(a) * 14.0;
                  double nz = v.getZ() + Math.sin(a) * 14.0;
                  e.teleportTo(nx, this.groundY(l, nx, nz, v), nz);
               } else {
                  float yaw = (float)(Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0);
                  if (dist > 0.7) {
                     Vec3 step = flat.normalize().scale(Math.min(dist - 0.6, 0.19));
                     double nx = e.getX() + step.x;
                     double nz = e.getZ() + step.z;
                     long tc = Siam.now + id.hashCode();
                     double hop = Math.abs(Math.sin(tc * 0.45)) * 0.35;
                     e.setPos(nx, this.groundY(l, nx, nz, v) + hop, nz);
                  }

                  e.setYRot(yaw);
                  st.setYHeadRot(yaw);
                  st.setYBodyRot(yaw);
                  if (dist < 1.1 && Math.abs(to.y) < 1.8) {
                     Long last = this.bit.get(id);
                     if (last == null || Siam.now - last > 20L) {
                        this.bit.put(id, Siam.now);
                        v.hurtServer(l, l.damageSources().mobAttack(st), 2.0F);
                        U.push(v, flat.normalize().scale(0.4).add(0.0, 0.25, 0.0));
                        U.sound(v, SoundEvents.GRASS_HIT, 2.0F, 0.7F);
                        U.sound(v, SoundEvents.WITCH_CELEBRATE, 1.0F, 1.9F);
                     }
                  }

                  if (c.t % 20 == 0) {
                     U.fx(l, ParticleTypes.COMPOSTER, e.position().add(0.0, 0.6, 0.0), 2, 0.2, 0.02);
                  }

                  if (U.RNG.nextInt(140) == 0) {
                     U.sound(e, SoundEvents.WITCH_CELEBRATE, 0.7F, 1.9F);
                  }
               }
            }
         }
      }

      @Override
      public InteractionResult onAttack(Link.Ctx c, ServerPlayer p, Entity target) {
         if (!target.entityTags().contains("siam_sapling")) {
            return InteractionResult.PASS;
         }

         if (c.isV(p)) {
            this.kill(target);
            this.killed++;
            this.saplings.remove(target.getUUID());
            U.bar(p, I18n.s(p, "§2Саженец убит! §fОсталось: %d", "§2Sapling killed! §fRemaining: %d", this.saplings.size()));
         }

         return InteractionResult.FAIL;
      }

      @Override
      public void end(Link.Ctx c) {
         for (UUID id : this.saplings) {
            Entity e = LinksC.find(id);
            if (e != null) {
               this.kill(e);
            }
         }

         this.saplings.clear();
      }

      @Override
      public String hud(Link.Ctx c, LivingEntity p) {
         return c.isM(p)
            ? I18n.s(p, "§2Руби брёвна! §fСаженцев за %s: %d", "§2Chop logs! §fSaplings on %s: %d", c.vn(), this.saplings.size())
            : I18n.s(p, "§2Злых саженцев за тобой: §f%d §7(бей их!)", "§2Angry saplings chasing you: §f%d §7(hit them!)", this.saplings.size());
      }
   }
}
