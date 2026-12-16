package ru.siam;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class DevTest {
   private static ServerPlayer p;
   private static int t = -1;
   private static boolean registered;
   private static final TreeMap<Integer, List<Runnable>> plan = new TreeMap<>();
   private static Vec3 base;
   static final int OFF = 90;

   static void log(String m, Object... a) {
      Siam.LOG.info("[devtest] " + m, a);
   }

   static void at(int tick, Runnable r) {
      plan.computeIfAbsent(tick, k -> new ArrayList<>()).add(r);
   }

   static void schedule(ServerPlayer player) {
      p = player;
      t = 0;
      plan.clear();
      if (!registered) {
         registered = true;
         ServerTickEvents.END_SERVER_TICK.register((EndTick)s -> {
            if (t >= 0) {
               t++;
               List<Runnable> rs = plan.remove(t);
               if (rs != null) {
                  for (Runnable r : rs) {
                     try {
                        r.run();
                     } catch (Exception e) {
                        Siam.LOG.error("[devtest] ошибка", e);
                     }
                  }
               }

               if (p != null && t % 20 == 0) {
                  p.setHealth(p.getMaxHealth());
                  p.getFoodData().setFoodLevel(Math.max(p.getFoodData().getFoodLevel(), 10));
               }

               LivingEntity d = Siam.living(Siam.dummy);
               if (d != null && t % 20 == 0) {
                  d.setHealth(d.getMaxHealth());
               }

               if (plan.isEmpty() && t > 100) {
                  log("DONE");
                  t = -1;
               }
            }
         });
      }

      build();
   }

   static ServerLevel l() {
      return p.level();
   }

   static LivingEntity dummy() {
      return Siam.living(Siam.dummy);
   }

   static Link.Ctx c() {
      return Siam.ctx();
   }

   static Vec3 ground(double x, double z) {
      int y = l().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(x), (int)Math.floor(z));
      return new Vec3(x, y, z);
   }

   static void face(LivingEntity from, Vec3 to) {
      Vec3 d = to.subtract(from.getEyePosition());
      float yaw = (float)(Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0);
      float pitch = (float)(-Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
      Vec3 pos = from.position();
      U.tpLook(from, pos.x, pos.y, pos.z, yaw, pitch);
   }

   static void place(double dist) {
      Vec3 a = ground(base.x, base.z);
      Vec3 b = ground(base.x + dist, base.z);
      U.tp(p, a.x, a.y, a.z);
      LivingEntity d = dummy();
      if (d != null) {
         U.tp(d, b.x, b.y, b.z);
      }
   }

   static void cam(int mode) {
      SNet.send(p, new SNet.Cam(mode));
   }

   static void roleM(boolean player) {
      Link.Ctx c = c();
      if (c.m != null) {
         if (c.isM(p) != player) {
            Siam.swap();
         }
      }
   }

   static void shot(String tag) {
      LivingEntity d = dummy();
      log("SHOT " + tag + " p={} d={} dv={}", p.position(), d == null ? null : d.position(), d == null ? null : d.getDeltaMovement());
   }

   static void build() {
      List<String> ids = new ArrayList<>(Links.ALL.keySet());
      ids.add("always");

      try {
         Path f = Path.of("devlinks");
         if (Files.exists(f)) {
            String s = Files.readString(f).trim();
            if (!s.isEmpty()) {
               ids = List.of(s.split("[ ,\n]+"));
            }
         }
      } catch (Exception var5) {
      }

      at(
         40,
         () -> {
            Siam.state.paused = true;
            p.setGameMode(GameType.SURVIVAL);
            Siam.cmd("time set day");
            Siam.cmd("weather clear");
            Siam.cmd("gamerule advance_time false");
            Siam.cmd("gamerule spawn_mobs false");
            base = new Vec3(p.getX() + 0.5, 0.0, p.getZ() + 0.5);
            int bx = (int)Math.floor(base.x);
            int bz = (int)Math.floor(base.z);
            Siam.cmd("fill " + (bx - 32) + " 170 " + (bz - 32) + " " + (bx + 32) + " 170 " + (bz + 32) + " grass_block");
            Siam.cmd("fill " + (bx - 32) + " 171 " + (bz - 32) + " " + (bx + 32) + " 190 " + (bz + 32) + " air");
            U.tp(p, base.x, 171.0, base.z);
            Vec3 b = ground(base.x + 6.0, base.z);
            Siam.cmd(
               "summon minecraft:mannequin "
                  + b.x
                  + " 171 "
                  + b.z
                  + " {profile:{name:\"NorthKenza\"},CustomName:\"NorthKenza\",CustomNameVisible:1b,Tags:[\"siam_dummy\"]}"
            );
         }
      );
      at(45, () -> {
         for (Entity e : l().getAllEntities()) {
            if (e.entityTags().contains("siam_dummy")) {
               Siam.dummy = e.getUUID();
            }
         }

         log("манекен {}", Siam.dummy);
         p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 999999, 3, false, false));
         LivingEntity d = dummy();
         if (d != null) {
            d.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 999999, 3, false, false));
         }

         cam(1);
         U.attr(p, Attributes.CAMERA_DISTANCE, "test", 7.0, Operation.ADD_VALUE);
      });
      int T = 60;

      for (String id : ids) {
         int t0 = T;
         T += scene(id, t0);
      }

      at(T + 20, () -> log("конец сценария"));
   }

   static void begin(String id) {
      Siam.begin(Links.ALL.get(id));
      Siam.state.paused = true;
   }

   static int scene(String id, int s) {
      at(s, () -> {
         place(6.0);
         cam(1);
      });
      at(s + 2, () -> {
         if (Links.ALL.containsKey(id)) {
            LivingEntity d = dummy();
            if (d != null) {
               face(p, d.position().add(0.0, 1.0, 0.0));
            }

            boolean playerV = id.equals("graffiti") || id.equals("faces") || id.equals("homerun") || id.equals("anvil");
            if (d != null) {
               Siam.state.lastM = playerV ? p.getStringUUID() : d.getStringUUID();
            }

            begin(id);
         }
      });
      at(s + 30, () -> shot(id + "0"));
      switch (id) {
         case "rubber":
            at(s + 90 + 60, () -> {
               place(31.0);
               face(p, dummy().position().add(0.0, 1.0, 0.0));
            });
            at(s + 90 + 66, () -> shot("rubber1"));
            at(s + 90 + 84, () -> shot("rubber2"));
            return 250;
         case "cannon":
            at(s + 90 + 40, () -> {
               place(30.0);
               ((LinksA.Cannon)Links.ALL.get("cannon")).next = 62;
               ((LinksA.Cannon)Links.ALL.get("cannon")).aShoots = true;
               face(p, dummy().position().add(0.0, 1.0, 0.0));
            });
            at(s + 90 + 70, () -> shot("cannon1"));
            at(s + 90 + 120, () -> shot("cannon2"));
            at(s + 90 + 150, () -> shot("cannon3"));
            return 290;
         case "magnet":
            at(s + 90 + 40, () -> place(14.0));
            at(s + 90 + 70, () -> shot("magnet1"));
            at(s + 90 + 200, () -> shot("magnet2"));
            return 330;
         case "potato":
            LinksA.Potato pt = (LinksA.Potato)Links.ALL.get("potato");
            at(s + 90 + 40, () -> {
               place(2.5);
               pt.holder = p.getUUID();
               pt.passCd = 0;
               face(p, dummy().position().add(0.0, 1.0, 0.0));
            });
            at(s + 90 + 45, () -> shot("potato1"));
            at(s + 90 + 60, () -> pt.onAttack(c(), p, dummy()));
            at(s + 90 + 66, () -> shot("potato2"));
            at(s + 90 + 70, () -> pt.timer = 4);
            at(s + 90 + 80, () -> shot("potato3"));
            return 230;
         case "eyes":
            at(s + 90 + 35, () -> cam(0));
            at(s + 90 + 60, () -> shot("eyes1"));
            at(s + 90 + 70, () -> cam(1));
            return 180;
         case "fool":
            at(s + 90 + 40, () -> {
               place(5.0);
               BlockPos f = p.blockPosition().below();
               l().setBlock(f, Blocks.LAVA.defaultBlockState(), 3);
               l().setBlock(f.above(), Blocks.LAVA.defaultBlockState(), 3);
            });
            at(s + 90 + 70, () -> shot("fool1"));
            at(s + 90 + 90, () -> {
               BlockPos f = p.blockPosition();

               for (int dy = -2; dy <= 1; dy++) {
                  for (int dx = -1; dx <= 1; dx++) {
                     for (int dz = -1; dz <= 1; dz++) {
                        BlockPos q = f.offset(dx, dy, dz);
                        if (!l().getFluidState(q).isEmpty()) {
                           l().setBlock(q, dy < 0 ? Blocks.DIRT.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
                        }
                     }
                  }
               }

               p.clearFire();
            });
            return 210;
         case "remote":
            LinksB.Remote r = (LinksB.Remote)Links.ALL.get("remote");
            at(s + 90 + 40, () -> {
               place(5.0);
               face(p, dummy().position().add(0.0, 1.0, 0.0));
               r.press(c(), p, 4);
            });
            at(s + 90 + 70, () -> shot("remote1"));
            at(s + 90 + 90, () -> r.press(c(), p, 1));
            at(s + 90 + 100, () -> shot("remote2"));
            at(s + 90 + 110, () -> r.press(c(), p, 6));
            at(s + 90 + 113, () -> shot("remote3"));
            at(s + 90 + 130, () -> r.press(c(), p, 0));
            at(s + 90 + 145, () -> shot("remote4"));
            return 290;
         case "voodoo":
            at(s + 90 + 40, () -> {
               place(5.0);
               BlockPos lp = BlockPos.containing(ground(base.x - 3.0, base.z + 2.0)).below();
               l().setBlock(lp, Blocks.LAVA.defaultBlockState(), 3);
               ItemEntity ie = new ItemEntity(l(), lp.getX() + 0.5, lp.getY() + 1.5, lp.getZ() + 0.5, ((LinksB.Voodoo)Links.ALL.get("voodoo")).doll(c()));
               l().addFreshEntity(ie);
               face(p, dummy().position().add(0.0, 1.0, 0.0));
            });
            at(s + 90 + 75, () -> shot("voodoo1"));
            at(s + 90 + 90, () -> {
               for (ItemEntity ie : l().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(20.0), x -> Items2.is(x.getItem(), "doll"))) {
                  ie.discard();
               }

               BlockPos lp = BlockPos.containing(ground(base.x - 3.0, base.z + 2.0)).below();
               l().setBlock(lp, Blocks.DIRT.defaultBlockState(), 3);
               dummy().clearFire();
               ItemEntity ie = new ItemEntity(l(), base.x - 2.0, p.getY() + 12.0, base.z - 2.0, ((LinksB.Voodoo)Links.ALL.get("voodoo")).doll(c()));
               l().addFreshEntity(ie);
            });
            at(s + 90 + 128, () -> shot("voodoo2"));
            return 260;
         case "catapult":
            at(s + 90 + 40, () -> {
               place(5.0);
               p.awardStat(Stats.JUMP);
            });
            at(s + 90 + 52, () -> shot("catapult1"));
            return 220;
         case "homerun":
            at(s + 90 + 40, () -> {
               place(2.5);
               face(p, dummy().position().add(0.0, 1.0, 0.0));
               ((LinksB.HomeRun)Links.ALL.get("homerun")).hit(c(), dummy());
            });
            at(s + 90 + 62, () -> shot("homerun1"));
            at(s + 90 + 90, () -> shot("homerun2"));
            at(s + 90 + 125, () -> shot("homerun3"));
            return 240;
         case "balloon":
            LinksB.Balloon b = (LinksB.Balloon)Links.ALL.get("balloon");

            for (int i = 0; i < 8; i++) {
               at(s + 90 + 40 + i * 6, () -> b.bite(c()));
            }

            at(s + 90 + 40, () -> {
               place(7.0);
               face(p, dummy().position().add(0.0, 2.0, 0.0));
            });
            at(s + 90 + 100, () -> shot("balloon1"));
            at(s + 90 + 110, () -> {
               b.bite(c());
               b.bite(c());
            });
            at(s + 90 + 114, () -> shot("balloon2"));
            return 260;
         case "shadow":
            at(s + 90 + 40, () -> place(3.0));

            for (int i = 0; i < 30; i++) {
               int k = i;
               at(s + 90 + 45 + i * 2, () -> {
                  Vec3 g = ground(base.x - k * 0.4, base.z + Math.sin(k / 5.0) * 3.0);
                  U.tp(p, g.x, g.y, g.z);
               });
            }

            at(s + 90 + 110, () -> shot("shadow1"));
            return 230;
         case "morph":
            at(s + 90 + 40, () -> {
               place(4.0);
               face(p, dummy().position().add(0.0, 1.0, 0.0));
               Links.ALL.get("morph").onAttack(c(), p, dummy());
            });
            at(s + 90 + 60, () -> shot("morph1"));
            at(s + 90 + 75, () -> Links.ALL.get("morph").onAttack(c(), p, dummy()));
            at(s + 90 + 95, () -> shot("morph2"));
            return 220;
         case "giant":
            at(s + 90 + 40, () -> {
               place(8.0);
               face(p, dummy().position());
            });
            at(s + 90 + 70, () -> shot("giant1"));
            at(s + 90 + 75, () -> roleM(false));
            at(s + 90 + 100, () -> {
               place(5.0);
               face(p, dummy().position().add(0.0, 6.0, 0.0));
            });
            at(s + 90 + 120, () -> shot("giant2"));
            return 240;
         case "sapling":
            at(s + 90 + 40, () -> place(10.0));

            for (int i = 0; i < 3; i++) {
               at(
                  s + 90 + 45 + i * 10,
                  () -> Links.ALL.get("sapling").afterBreak(c(), p, BlockPos.containing(p.position().add(1.0, 0.0, 1.0)), Blocks.OAK_LOG.defaultBlockState())
               );
            }

            at(s + 90 + 100, () -> shot("sapling1"));
            at(s + 90 + 120, () -> {
               LivingEntity d = dummy();
               U.tp(p, d.getX() + 4.0, d.getY(), d.getZ() + 3.0);
               face(p, d.position());
               cam(0);
            });
            at(s + 90 + 130, () -> shot("sapling2"));
            at(s + 90 + 140, () -> cam(1));
            return 250;
         case "graffiti":
            at(s + 90 + 40, () -> {
               place(5.0);
               BlockPos w = BlockPos.containing(p.position()).offset(0, 0, -2);
               l().setBlock(w, Blocks.STONE.defaultBlockState(), 3);
               l().setBlock(w.above(), Blocks.STONE.defaultBlockState(), 3);
               l().setBlock(w.east(), Blocks.STONE.defaultBlockState(), 3);
               l().setBlock(w.east().above(), Blocks.STONE.defaultBlockState(), 3);
               face(p, Vec3.atCenterOf(w.above()));
            });
            at(s + 90 + 45, () -> {
               BlockPos w = BlockPos.containing(p.position()).offset(0, 0, -2);
               Links.ALL.get("graffiti").beforeBreak(c(), p, w.above(), Blocks.STONE.defaultBlockState());
               Links.ALL.get("graffiti").beforeBreak(c(), p, w.east(), Blocks.STONE.defaultBlockState());
            });
            at(s + 90 + 50, () -> cam(0));
            at(s + 90 + 60, () -> shot("graffiti1"));
            at(s + 90 + 70, () -> cam(1));
            return 180;
         case "faces":
            at(s + 90 + 40, () -> {
               place(5.0);
               p.getInventory().setItem(p.getInventory().getSelectedSlot(), new ItemStack(Items.COBBLESTONE, 32));
            });

            for (int i = 0; i < 5; i++) {
               int k = i;
               at(
                  s + 90 + 45 + i * 3,
                  () -> {
                     BlockPos g = BlockPos.containing(ground(base.x - 2.0 + k, base.z - 3.0)).below();
                     Links.ALL
                        .get("faces")
                        .onUseBlock(c(), p, p.getMainHandItem(), new BlockHitResult(Vec3.atCenterOf(g).add(0.0, 0.5, 0.0), Direction.UP, g, false));
                  }
               );
            }

            at(s + 90 + 65, () -> face(p, ground(base.x, base.z - 3.0)));
            at(s + 90 + 70, () -> cam(0));
            at(s + 90 + 72, () -> {
               BlockPos g = BlockPos.containing(ground(base.x - 2.0, base.z - 3.0)).below().above();

               for (int dy = -2; dy <= 2; dy++) {
                  if (l().getBlockEntity(g.above(dy)) instanceof SkullBlockEntity be) {
                     log("голова {}: {}", g.above(dy), be.getOwnerProfile());
                  }
               }
            });
            at(s + 90 + 80, () -> shot("faces1"));
            at(s + 90 + 90, () -> cam(1));
            return 200;
         case "pocket":
            LinksC.Pocket pk = (LinksC.Pocket)Links.ALL.get("pocket");
            at(s + 90 + 40, () -> {
               place(2.0);
               pk.onUseEntity(c(), p, dummy());
            });
            at(s + 90 + 60, () -> shot("pocket1"));
            at(s + 90 + 70, () -> pk.throwIt(c()));
            at(s + 90 + 78, () -> shot("pocket2"));
            return 220;
         case "leash":
            at(s + 90 + 40, () -> place(3.0));
            at(s + 90 + 50, () -> cam(2));
            at(s + 90 + 60, () -> shot("leash1"));
            at(s + 90 + 70, () -> {
               Vec3 g = ground(base.x - 9.0, base.z);
               U.tp(p, g.x, g.y, g.z);
               face(p, dummy().position().add(0.0, 1.0, 0.0));
            });
            at(s + 90 + 82, () -> shot("leash2"));
            at(s + 90 + 90, () -> Links.ALL.get("leash").onUseItem(c(), p, Items2.make(Items.BONE, 1, "whistle", "x")));
            at(s + 90 + 104, () -> shot("leash3"));
            at(s + 90 + 110, () -> cam(1));
            return 230;
         case "anvil":
            at(s + 90 + 40, () -> place(4.0));
            at(s + 90 + 70, () -> {
               Acts.run("link", I18n.RU);
               face(p, p.position().add(1.0, 8.0, 0.0));
               cam(0);
            });
            at(s + 90 + 76, () -> shot("anvil1"));
            at(s + 90 + 100, () -> cam(1));
            at(s + 90 + 110, () -> shot("anvil2"));
            return 220;
         case "gravity":
            at(s + 90 + 40, () -> {
               place(5.0);
               Acts.run("link", I18n.RU);
            });
            at(s + 90 + 80, () -> shot("gravity1"));
            at(s + 90 + 90, () -> Acts.run("link", I18n.RU));
            at(s + 90 + 130, () -> shot("gravity2"));
            return 240;
         case "always":
            at(s + 90 + 40, () -> {
               place(4.0);
               face(p, dummy().position().add(0.0, 1.0, 0.0));
               Always.fireRing(p, dummy());
            });
            at(s + 90 + 50, () -> shot("always1"));
            at(
               s + 90 + 60,
               () -> {
                  p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                  p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                  Siam.cmd(
                     "fill "
                        + (int)dummy().getX()
                        + " "
                        + (int)dummy().getY()
                        + " "
                        + (int)dummy().getZ()
                        + " "
                        + (int)dummy().getX()
                        + " "
                        + (int)dummy().getY()
                        + " "
                        + (int)dummy().getZ()
                        + " air replace fire"
                  );
               }
            );
            at(s + 90 + 66, () -> {
               Siam.cmd("fill ~-4 ~-1 ~-4 ~4 ~2 ~4 air replace fire");
               LivingEntity d = dummy();
               U.tp(p, d.getX() - 2.5, d.getY(), d.getZ());
               face(p, d.position().add(0.0, 1.0, 0.0));
               cam(0);
            });
            at(s + 90 + 75, () -> shot("always2"));
            at(s + 90 + 80, () -> cam(1));
            at(s + 90 + 85, () -> Acts.run("water", I18n.RU));
            at(s + 90 + 92, () -> shot("always3"));
            at(s + 90 + 120, () -> Acts.run("upgrader", I18n.RU));
            at(s + 90 + 128, () -> shot("always4"));
            at(s + 90 + 150, () -> Acts.run("milk", I18n.RU));
            at(s + 90 + 158, () -> shot("always5"));
            at(s + 90 + 170, () -> {
               place(4.0);
               Acts.run("shears", I18n.RU);
            });
            at(s + 90 + 185, () -> shot("always6"));
            at(s + 90 + 190, () -> Siam.safe(p, 300));
            return 390;
         case "always2":
            at(s + 90 + 30, () -> {
               place(5.0);
               face(p, dummy().position().add(0.0, 1.0, 0.0));
               Acts.run("kill", I18n.RU);
            });
            at(s + 90 + 70, () -> shot("al_kill1"));
            at(s + 90 + 130, () -> shot("al_kill2"));
            at(s + 90 + 150, () -> {
               LivingEntity d = dummy();
               Cow cow = (Cow)EntityType.COW.create(l(), EntitySpawnReason.COMMAND);
               cow.snapTo(p.getX() - 8.0, p.getY(), p.getZ(), 0.0F, 0.0F);
               l().addFreshEntity(cow);
               ItemStack wheat = new ItemStack(Items.WHEAT);
               Always2.onFeed(c(), p, cow, wheat);
               face(p, d.position().add(0.0, 1.0, 0.0));
            });
            at(s + 90 + 175, () -> shot("al_feed1"));
            at(s + 90 + 260, () -> shot("al_feed2"));
            at(
               s + 90 + 290,
               () -> {
                  place(5.0);
                  Siam.cmd(
                     "fill "
                        + (int)Math.floor(base.x)
                        + " 160 "
                        + (int)Math.floor(base.z)
                        + " "
                        + (int)Math.floor(base.x)
                        + " 169 "
                        + (int)Math.floor(base.z)
                        + " stone"
                  );
               }
            );
            at(s + 90 + 295, () -> {
               BlockPos lp = p.blockPosition().offset(0, 2, 2);
               l().setBlock(lp, Blocks.OAK_LEAVES.defaultBlockState(), 3);
               Always2.afterBreak(c(), p, lp, Blocks.OAK_LEAVES.defaultBlockState());
            });
            at(s + 90 + 305, () -> shot("al_leaves1"));
            return 430;
         case "picker":
            at(s + 90 + 10, () -> {
               StringBuilder sb = new StringBuilder();

               for (int i = 0; i < 46; i++) {
                  Link n = Siam.pickNext();
                  Siam.begin(n);
                  Siam.state.paused = true;
                  sb.append(n.id).append(i != 0 && (i - 0) % 23 == 22 ? " | " : " ");
               }

               log("порядок: {}", sb);
            });
            return 130;
         default:
            return 170;
      }
   }

   private DevTest() {
   }
}
