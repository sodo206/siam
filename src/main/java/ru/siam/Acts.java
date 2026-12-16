package ru.siam;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class Acts {
   static String run(String what, String lang) {
      Link.Ctx c = Siam.ctx();
      if (c.a != null && c.b != null) {
         LivingEntity me = c.a instanceof ServerPlayer ? c.a : c.b;
         LivingEntity tw = c.other(me);
         switch (what) {
            case "fire":
               Always.fireRing(tw, me);
               return I18n.pick(lang, "двойник поджёг огнивом", "the dummy used flint and steel");
            case "water":
               Always.splash(tw, me);
               return I18n.pick(lang, "двойник вылил воду", "the dummy poured water");
            case "milk":
               Always.bury(tw, me);
               return I18n.pick(lang, "двойник выпил молоко", "the dummy drank milk");
            case "shears":
               Always.shears(tw, me);
               return I18n.pick(lang, "двойник ударил тебя ножницами", "the dummy hit you with shears");
            case "upgrader":
               Always.upgraderBad(tw, me, U.RNG.nextInt(Always.BAD.length));
               return I18n.pick(lang, "двойник проиграл в апгрейдере", "the dummy lost in the upgrader");
            case "leaves":
               Always2.shaft(tw, me);
               return I18n.pick(lang, "двойник сломал листву", "the dummy broke leaves");
            case "kill":
               Always2.avenger(tw, me, EntityType.PIG, false);
               return I18n.pick(lang, "двойник убил свинью", "the dummy killed a pig");
            case "feed":
               Cow cow = (Cow)EntityType.COW.create(c.level, EntitySpawnReason.COMMAND);
               if (cow == null) {
                  return I18n.pick(lang, "не вышло", "failed");
               }

               cow.snapTo(tw.getX() + 2.0, tw.getY(), tw.getZ(), 0.0F, 0.0F);
               c.level.addFreshEntity(cow);
               Always2.wedding(tw, me, cow);
               return I18n.pick(lang, "двойник покормил корову", "the dummy fed a cow");
            case "armor":
               EquipmentSlot[] slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
               ItemStack[] items = new ItemStack[]{
                  new ItemStack(Items.IRON_HELMET), new ItemStack(Items.IRON_CHESTPLATE), new ItemStack(Items.IRON_LEGGINGS), new ItemStack(Items.IRON_BOOTS)
               };

               for (int i = 0; i < 4; i++) {
                  if (tw.getItemBySlot(slots[i]).isEmpty()) {
                     tw.setItemSlot(slots[i], items[i]);
                     return I18n.s(lang, "двойник надел %s", "the dummy put on %s", items[i].getHoverName().getString());
                  }
               }

               for (EquipmentSlot s : slots) {
                  tw.setItemSlot(s, ItemStack.EMPTY);
               }

               return I18n.pick(lang, "двойник снял всю броню", "the dummy took off all armor");
            default:
               Link l = Siam.current();
               if (l == null) {
                  return I18n.pick(lang, "связи сейчас нет", "there is no link right now");
               } else {
                  boolean twinM = c.isM(tw);
                  switch (l.id) {
                     case "rubber": {
                        Vec3 d = me.getLookAngle();
                        U.tp(tw, me.getX() + d.x * 31.0, me.getY() + 1.0, me.getZ() + d.z * 31.0);
                        return I18n.pick(lang, "двойник убежал на 31 блок", "the dummy ran 31 blocks away");
                     }
                     case "cannon":
                        ((LinksA.Cannon)l).next = 61;
                        return I18n.pick(lang, "выстрел через 3 секунды", "shot in 3 seconds");
                     case "magnet": {
                        Vec3 d = me.getLookAngle();
                        U.tp(tw, me.getX() + d.x * 15.0, me.getY() + 1.0, me.getZ() + d.z * 15.0);
                        return I18n.pick(lang, "двойник в 15 блоках", "the dummy is 15 blocks away");
                     }
                     case "potato":
                        LinksA.Potato p = (LinksA.Potato)l;
                        if (tw.getUUID().equals(p.holder)) {
                           p.holder = me.getUUID();
                           p.passCd = 20;
                           U.title(me, I18n.s(me, "§c§lБОМБА ТЕПЕРЬ У ТЕБЯ!", "§c§lNOW YOU HAVE THE BOMB!"), "", 25);
                           return I18n.pick(lang, "двойник отдал бомбу тебе", "the dummy passed the bomb to you");
                        }

                        return I18n.pick(lang, "бомба у тебя — ударь двойника", "you have the bomb — hit the dummy");
                     default:
                        if (!l.roles) {
                           l.act(c);
                           return I18n.pick(lang, "сделано", "done");
                        } else if (!twinM) {
                           return I18n.pick(
                              lang,
                              "двойник сейчас Жертва — делай сам. /siam swap — поменяться ролями",
                              "the dummy is the Victim right now — do it yourself. /siam swap — swap roles"
                           );
                        } else {
                           switch (l.id) {
                              case "fool":
                                 me.hurtServer(c.level, c.level.damageSources().lava(), 3.0F);
                                 break;
                              case "remote":
                                 ((LinksB.Remote)l).press(c, tw, U.RNG.nextInt(LinksB.Remote.NAMES.length));
                                 break;
                              case "voodoo":
                                 ((LinksB.Voodoo)l).slap(c, tw);
                                 break;
                              case "catapult":
                                 ((LinksB.Catapult)l).launch(c);
                                 break;
                              case "homerun":
                                 ((LinksB.HomeRun)l).hit(c, tw);
                                 break;
                              case "balloon":
                                 ((LinksB.Balloon)l).bite(c);
                                 break;
                              case "shadow":
                                 double a = U.RNG.nextDouble() * Math.PI * 2.0;
                                 U.tp(tw, tw.getX() + Math.cos(a) * 3.0, tw.getY(), tw.getZ() + Math.sin(a) * 3.0);
                                 break;
                              case "morph":
                                 ((LinksC.Morph)l).morph(c);
                                 break;
                              case "sapling":
                                 ((LinksC.Sapling)l).spawn(c, tw.blockPosition().offset(3, 0, 0), Blocks.OAK_LOG.defaultBlockState());
                                 break;
                              case "pocket":
                                 LinksC.Pocket pk = (LinksC.Pocket)l;
                                 if (pk.held) {
                                    pk.throwIt(c);
                                 } else {
                                    pk.held = true;
                                    pk.heldAt = Siam.now - 20L;
                                 }
                                 break;
                              case "leash":
                                 ((LinksC.Leash)l).bark(c, tw);
                                 break;
                              default:
                                 l.act(c);
                           }

                           return I18n.pick(lang, "двойник сделал ход", "the dummy made a move");
                        }
                  }
               }
         }
      } else {
         return I18n.pick(lang, "нет пары. Сначала /siam dummy", "no pair. Use /siam dummy first");
      }
   }

   private Acts() {
   }
}
