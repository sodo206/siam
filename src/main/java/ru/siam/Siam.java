package ru.siam;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AllowDamage;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.After;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Siam implements ModInitializer {
   public static final String MOD_ID = "siam";
   public static final Logger LOG = LoggerFactory.getLogger("siam");
   public static SConfig config = new SConfig();
   public static SState state = new SState();
   public static MinecraftServer server;
   public static UUID dummy;
   private static final List<Siam.Job> jobs = new ArrayList<>();
   public static long now;
   private static final Map<UUID, Long> safe = new HashMap<>();
   public static final String TMP = "siam_tmp";
   private static final Set<UUID> tmp = new HashSet<>();
   private static int startedAt;
   private static int waitTicks = -1;
   private static final Map<UUID, SNet.View> lastView = new HashMap<>();
   private static boolean restarted;

   public Siam() {
   }

   public static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("siam", path);
   }

   public static void later(int ticks, Runnable r) {
      jobs.add(new Siam.Job(now + Math.max(1, ticks), r));
   }

   private static void runJobs() {
      now++;
      List<Siam.Job> due = new ArrayList<>();
      Iterator<Siam.Job> it = jobs.iterator();

      while (it.hasNext()) {
         Siam.Job j = it.next();
         if (j.at <= now) {
            due.add(j);
            it.remove();
         }
      }

      for (Siam.Job j : due) {
         try {
            j.r.run();
         } catch (Exception e) {
            LOG.warn("[Сиам] отложенное дело упало", e);
         }
      }
   }

   public static void safe(Entity e, int ticks) {
      safe.merge(e.getUUID(), now + ticks, Math::max);
   }

   public static void unsafe(Entity e) {
      safe.remove(e.getUUID());
   }

   public static boolean isSafe(Entity e) {
      Long u = safe.get(e.getUUID());
      return u != null && u >= now;
   }

   public static <T extends Entity> T tmp(T e) {
      e.addTag("siam_tmp");
      tmp.add(e.getUUID());
      return e;
   }

   public static void kill(Entity e) {
      if (e != null) {
         tmp.remove(e.getUUID());
         e.discard();
      }
   }

   public static void cmd(String c) {
      if (server != null) {
         server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), c);
      }
   }

   public static void ghost(Entity e) {
      cmd("team add siam_ghost");
      cmd("team modify siam_ghost collisionRule never");
      cmd("team join siam_ghost " + e.getStringUUID());
   }

   public static LivingEntity living(UUID id) {
      if (id != null && server != null) {
         ServerPlayer p = server.getPlayerList().getPlayer(id);
         if (p != null) {
            return p.isRemoved() ? null : p;
         }

         for (ServerLevel l : server.getAllLevels()) {
            if (l.getEntity(id) instanceof LivingEntity le && !le.isRemoved()) {
               return le;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static List<LivingEntity> pair() {
      List<LivingEntity> r = new ArrayList<>();
      if (server == null) {
         return r;
      }

      for (String s : state.order) {
         ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(s));
         if (p != null) {
            r.add(p);
         }

         if (r.size() == 2) {
            return r;
         }
      }

      if (r.size() == 1 && dummy != null) {
         LivingEntity d = living(dummy);
         if (d != null) {
            r.add(d);
         }
      }

      return r;
   }

   public static Link current() {
      return state.current == null ? null : Links.ALL.get(state.current);
   }

   public static Link.Ctx ctx() {
      Link.Ctx c = new Link.Ctx();
      List<LivingEntity> pr = pair();
      if (pr.size() == 2) {
         c.a = pr.get(0);
         c.b = pr.get(1);
         c.level = (ServerLevel)c.a.level();
         if (state.lastM != null) {
            c.m = state.lastM.equals(c.a.getStringUUID()) ? c.a : (state.lastM.equals(c.b.getStringUUID()) ? c.b : null);
            if (c.m != null) {
               c.v = c.other(c.m);
            }
         }
      }

      c.total = config.linkSeconds * 20;
      c.t = c.total - state.ticksLeft;
      return c;
   }

   private static Link.Ctx ready() {
      Link.Ctx c = ctx();
      return c.a != null && c.b != null && current() != null ? c : null;
   }

   public static Link pickNext() {
      List<String> ok = new ArrayList<>();

      for (String k : Links.ALL.keySet()) {
         if (!config.disabled.contains(k)) {
            ok.add(k);
         }
      }

      if (ok.isEmpty()) {
         return null;
      }

      if (state.played == 0 && config.firstLink != null && ok.contains(config.firstLink)) {
         return Links.ALL.get(config.firstLink);
      }

      List<String> left = new ArrayList<>();

      for (String k : ok) {
         if (!state.done.contains(k)) {
            left.add(k);
         }
      }

      if (left.isEmpty()) {
         state.done.clear();
         state.round++;

         for (String k : ok) {
            if (!k.equals(state.current)) {
               left.add(k);
            }
         }

         if (left.isEmpty()) {
            left.addAll(ok);
         }

         LOG.info("[Сиам] все связи пройдены — новый круг {}", state.round);
      }

      return Links.ALL.get(left.get(U.RNG.nextInt(left.size())));
   }

   public static void begin(Link next) {
      Link.Ctx c = ctx();
      Link cur = current();
      if (cur != null) {
         try {
            cur.end(c);
         } catch (Exception e) {
            LOG.warn("[Сиам] конец связи упал", e);
         }
      }

      Fly.clear();
      if (next == null) {
         state.current = null;
         state.save();
         syncAll();
      } else {
         state.current = next.id;
         state.ticksLeft = config.linkSeconds * 20;
         state.played++;
         if (!state.done.contains(next.id)) {
            state.done.add(next.id);
         }

         if (next.roles && c.a != null && c.b != null) {
            LivingEntity m = state.lastM == null ? (U.RNG.nextBoolean() ? c.a : c.b) : (state.lastM.equals(c.a.getStringUUID()) ? c.b : c.a);
            state.lastM = m.getStringUUID();
         }

         state.save();
         c = ctx();
         if (c.a != null) {
            announce(next, c);
         }

         try {
            if (c.a != null && c.b != null) {
               next.start(c);
            }
         } catch (Exception e) {
            LOG.warn("[Сиам] начало связи упало", e);
         }

         syncAll();
         LOG.info("[Сиам] связь: {} ({})", next.name, next.id);
      }
   }

   public static void swap() {
      Link l = current();
      Link.Ctx c = ctx();
      if (l != null && l.roles && c.a != null && c.b != null) {
         try {
            l.end(c);
         } catch (Exception e) {
            LOG.warn("swap", e);
         }

         Fly.clear();
         state.lastM = (c.m == c.a ? c.b : c.a).getStringUUID();
         state.save();
         c = ctx();
         announce(l, c);

         try {
            l.start(c);
         } catch (Exception e) {
            LOG.warn("swap start", e);
         }

         syncAll();
      }
   }

   public static int role(Link l, Link.Ctx c, Entity e) {
      return !l.roles ? 0 : (c.isM(e) ? 1 : 2);
   }

   private static void announce(Link l, Link.Ctx c) {
      for (LivingEntity e : new LivingEntity[]{c.a, c.b}) {
         if (e instanceof ServerPlayer p) {
            int r = role(l, c, p);
            String roleLine = r == 1
               ? I18n.s(p, "§c§lТЫ — МУЧИТЕЛЬ", "§c§lYOU ARE THE PUNISHER")
               : (r == 2 ? I18n.s(p, "§b§lТЫ — ЖЕРТВА", "§b§lYOU ARE THE VICTIM") : I18n.s(p, "§e§lОБЩАЯ СВЯЗЬ", "§e§lSHARED LINK"));
            p.sendSystemMessage(
               Component.literal(
                  "§d§m          §r §d§l"
                     + l.name(I18n.lang(p)).toUpperCase()
                     + " §d§m          \n"
                     + roleLine
                     + "\n§f"
                     + l.text(c, p)
                     + (
                        l.roles
                           ? "\n§7"
                              + (
                                 r == 1
                                    ? c.vn() + I18n.s(p, " видит в чате: ", " sees in chat: ") + l.textOther(c, p)
                                    : c.mn() + I18n.s(p, " видит в чате: ", " sees in chat: ") + l.textOther(c, p)
                              )
                           : ""
                     )
               )
            );
            String header = state.played <= 1
               ? I18n.s(p, "ВЫ СВЯЗАНЫ!", "YOU ARE LINKED!")
               : I18n.s(p, "СВЯЗЬ СМЕНИЛАСЬ!", "THE LINK CHANGED!");
            SNet.send(p, new SNet.Banner(header, l.name(I18n.lang(p)), role(l, c, p), l.text(c, p), 110));
            p.playSound(SoundEvents.ENDER_DRAGON_GROWL, 0.35F, 1.6F);
            p.playSound(SoundEvents.CHAIN_BREAK, 1.0F, 0.6F);
            later(4, () -> p.playSound(SoundEvents.ANVIL_LAND, 0.6F, 1.4F));
            later(10, () -> p.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.7F, 1.2F));
         }
      }

      if (c.same()) {
         Vec3 a = c.a.position().add(0.0, 1.0, 0.0);
         Vec3 b = c.b.position().add(0.0, 1.0, 0.0);
         double d = a.distanceTo(b);
         int n = (int)Math.min(80.0, d * 2.0);

         for (int i = 0; i <= n; i++) {
            U.fx(c.level, ParticleTypes.END_ROD, a.lerp(b, (double)i / Math.max(1, n)), 2, 0.05, 0.02);
         }
      }
   }

   public static void syncAll() {
      if (server != null) {
         Link l = current();
         Link.Ctx c = ctx();

         for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (l == null) {
               SNet.send(
                  p,
                  new SNet.Hud(
                     "",
                     0,
                     c.b == null
                        ? I18n.s(p, "§7Ждём второго близнеца...", "§7Waiting for a second twin...")
                        : I18n.s(p, "§7Связь начнётся через %d с", "§7The link starts in %d s", Math.max(0, waitTicks / 20)),
                     0,
                     false
                  )
               );
            } else {
               String line = null;

               try {
                  line = c.a != null ? l.hud(c, p) : null;
               } catch (Exception e) {
                  LOG.warn("hud", e);
               }

               if (line == null) {
                  line = c.b == null
                     ? I18n.s(p, "§7Ждём второго близнеца...", "§7Waiting for a second twin...")
                     : (
                        l.roles
                           ? (c.isM(p)
                              ? I18n.s(p, "§cЖертва: §f%s", "§cVictim: §f%s", c.vn())
                              : I18n.s(p, "§bМучитель: §f%s", "§bPunisher: §f%s", c.mn()))
                           : I18n.s(p, "§7С тобой: §f%s", "§7Linked with: §f%s", U.name(c.other(p)))
                     );
               }

               SNet.send(p, new SNet.Hud(l.name(I18n.lang(p)), role(l, c, p), line, state.ticksLeft / 20, state.paused));
            }

            UUID eyes = null;
            List<UUID> hidden = new ArrayList<>(Always2.hidden());
            if (l != null && c.a != null && c.b != null) {
               try {
                  eyes = l.eyesOf(c, p);

                  for (UUID u : l.hidden(c)) {
                     if (!hidden.contains(u)) {
                        hidden.add(u);
                     }
                  }
               } catch (Exception e) {
                  LOG.warn("view", e);
               }
            }

            SNet.View v = new SNet.View(Optional.ofNullable(eyes), hidden);
            if (!Objects.equals(lastView.get(p.getUUID()), v)) {
               lastView.put(p.getUUID(), v);
               SNet.send(p, v);
            }
         }
      }
   }

   private static void tick(MinecraftServer s) {
      runJobs();
      Fly.tick(s);
      if (now % 200L == 0L) {
         safe.values().removeIf(u -> u < now);
      }

      Link.Ctx c = ctx();
      boolean two = c.a != null && c.b != null;
      Link l = current();
      if (!two) {
         waitTicks = -1;
         if (now % 20L == 0L) {
            syncAll();
         }
      } else {
         if (l == null) {
            try {
               Always.tick(c);
            } catch (Exception e) {
               LOG.warn("[Сиам] правила упали", e);
            }

            keepDummy();
         }

         if (l == null) {
            if (state.paused) {
               if (now % 20L == 0L) {
                  syncAll();
               }
            } else {
               if (waitTicks < 0) {
                  waitTicks = config.firstLinkSec * 20;
               }

               if (--waitTicks <= 0) {
                  waitTicks = -1;
                  begin(pickNext());
               }

               if (now % 20L == 0L) {
                  syncAll();
               }
            }
         } else {
            try {
               l.tick(c);
            } catch (Exception e) {
               LOG.warn("[Сиам] связь {} упала в тике", l.id, e);
            }

            try {
               Always.tick(c);
            } catch (Exception e) {
               LOG.warn("[Сиам] правила упали", e);
            }

            keepDummy();
            if (!state.paused) {
               state.ticksLeft--;
               int sec = state.ticksLeft / 20;
               if (state.ticksLeft % 20 == 0 && sec <= 5 && sec >= 1) {
                  for (LivingEntity e : new LivingEntity[]{c.a, c.b}) {
                     if (e instanceof ServerPlayer p) {
                        p.playSound((SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), 1.0F, 0.8F + (5 - sec) * 0.15F);
                     }
                  }
               }

               if (state.ticksLeft <= 0) {
                  begin(pickNext());
                  return;
               }
            }

            if (now % 10L == 0L) {
               syncAll();
            }

            if (now % 1200L == 0L) {
               state.save();
            }
         }
      }
   }

   public void onInitialize() {
      SNet.init();
      SCommands.init();
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)s -> {
         server = s;
         config = SConfig.load();
         state = SState.load(s.getWorldPath(LevelResource.ROOT).resolve("siam.json"));
         jobs.clear();
         safe.clear();
         tmp.clear();
         lastView.clear();
         Fly.clear();
         Always.reset();
         dummy = state.dummy == null ? null : UUID.fromString(state.dummy);
         waitTicks = -1;
         cmd("gamerule keep_inventory true");
         LOG.info("[Сиам] загружено, связь: {}", state.current);
      });
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)s -> {
         Link l = current();
         if (l != null) {
            try {
               l.end(ctx());
            } catch (Exception e) {
               LOG.warn("end", e);
            }
         }

         state.save();
         server = null;
      });
      ServerTickEvents.END_SERVER_TICK.register((EndTick)s -> {
         if (!restarted && current() != null) {
            Link.Ctx c = ctx();
            if (c.a != null && c.b != null) {
               restarted = true;

               try {
                  current().start(c);
               } catch (Exception e) {
                  LOG.warn("restart", e);
               }
            }
         }

         tick(s);
      });
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)s -> restarted = false);
      ServerEntityEvents.ENTITY_LOAD.register((Load)(e, level) -> {
         if (e.entityTags().contains("siam_tmp") && !tmp.contains(e.getUUID())) {
            e.discard();
         }
      });
      ServerLivingEntityEvents.ALLOW_DAMAGE.register((AllowDamage)(e, src, amount) -> {
         if (!isSafe(e) || !src.is(DamageTypeTags.IS_FALL) && !src.is(DamageTypeTags.IS_EXPLOSION) && !src.is(DamageTypes.FLY_INTO_WALL)) {
            if (e.entityTags().contains("siam_tmp") && e.entityTags().contains("siam_invuln")) {
               return false;
            }

            if (dummy != null && e.getUUID().equals(dummy) && amount >= e.getHealth()) {
               e.setHealth(e.getMaxHealth());
               return false;
            }

            Link.Ctx c = ready();
            if (c == null) {
               return true;
            }

            try {
               return current().allowDamage(c, e, src, amount);
            } catch (Exception ex) {
               LOG.warn("dmg", ex);
               return true;
            }
         } else {
            return false;
         }
      });
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, world, hand, entity, hit) -> {
         if (player instanceof ServerPlayer sp) {
            Link.Ctx c0 = ctx();
            if (c0.a != null && c0.b != null) {
               InteractionResult r = Always.onAttack(c0, sp, entity);
               if (r != InteractionResult.PASS) {
                  return r;
               }
            }

            Link.Ctx c = ready();
            if (c == null) {
               return InteractionResult.PASS;
            }

            try {
               return current().onAttack(c, sp, entity);
            } catch (Exception ex) {
               LOG.warn("attack", ex);
               return InteractionResult.PASS;
            }
         } else {
            return InteractionResult.PASS;
         }
      });
      UseItemCallback.EVENT.register((UseItemCallback)(player, world, hand) -> {
         if (player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND) {
            Link.Ctx c = ready();
            if (c == null) {
               return InteractionResult.PASS;
            }

            try {
               return current().onUseItem(c, sp, sp.getItemInHand(hand));
            } catch (Exception ex) {
               LOG.warn("use", ex);
               return InteractionResult.PASS;
            }
         } else {
            return InteractionResult.PASS;
         }
      });
      UseEntityCallback.EVENT.register((UseEntityCallback)(player, world, hand, entity, hit) -> {
         if (player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND) {
            Link.Ctx c0 = ctx();
            if (c0.a != null && c0.b != null && c0.inPair(sp)) {
               try {
                  Always2.onFeed(c0, sp, entity, sp.getItemInHand(hand));
               } catch (Exception ex) {
                  LOG.warn("feed", ex);
               }
            }

            Link.Ctx c = ready();
            if (c == null) {
               return InteractionResult.PASS;
            }

            try {
               return current().onUseEntity(c, sp, entity);
            } catch (Exception ex) {
               LOG.warn("useEntity", ex);
               return InteractionResult.PASS;
            }
         } else {
            return InteractionResult.PASS;
         }
      });
      UseBlockCallback.EVENT.register((UseBlockCallback)(player, world, hand, hit) -> {
         if (player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND) {
            Link.Ctx c = ready();
            if (c == null) {
               return InteractionResult.PASS;
            }

            try {
               return current().onUseBlock(c, sp, sp.getItemInHand(hand), hit);
            } catch (Exception ex) {
               LOG.warn("useBlock", ex);
               return InteractionResult.PASS;
            }
         } else {
            return InteractionResult.PASS;
         }
      });
      PlayerBlockBreakEvents.BEFORE.register((Before)(world, player, pos, st, be) -> {
         if (player instanceof ServerPlayer sp) {
            Link.Ctx c = ready();
            if (c == null) {
               return true;
            }

            try {
               return current().beforeBreak(c, sp, pos, st);
            } catch (Exception ex) {
               LOG.warn("break", ex);
               return true;
            }
         } else {
            return true;
         }
      });
      PlayerBlockBreakEvents.AFTER.register((After)(world, player, pos, st, be) -> {
         if (player instanceof ServerPlayer sp) {
            Link.Ctx c0 = ctx();
            if (c0.a != null && c0.b != null && c0.inPair(sp)) {
               try {
                  Always2.afterBreak(c0, sp, pos, st);
               } catch (Exception ex) {
                  LOG.warn("leaves", ex);
               }
            }

            Link.Ctx c = ready();
            if (c != null) {
               try {
                  current().afterBreak(c, sp, pos, st);
               } catch (Exception ex) {
                  LOG.warn("afterBreak", ex);
               }
            }
         }
      });
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(entity, source) -> {
         if (source.getEntity() instanceof ServerPlayer killer) {
            Link.Ctx c0 = ctx();
            if (c0.a != null && c0.b != null && c0.inPair(killer)) {
               try {
                  Always2.onKill(c0, killer, entity);
               } catch (Exception ex) {
                  LOG.warn("kill", ex);
               }
            }
         }
      });
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, s) -> s.execute(() -> {
         ServerPlayer p = handler.player;
         if (!state.order.contains(p.getStringUUID())) {
            state.order.add(p.getStringUUID());
            state.save();
         }

         Always.resendParts();
         if (!state.told.contains(p.getStringUUID())) {
            state.told.add(p.getStringUUID());
            state.save();
            later(100, () -> tellRules(p));
         }

         lastView.remove(p.getUUID());
         if (Boolean.getBoolean("siam.devtest")) {
            DevTest.schedule(p);
         }
      }));
   }

   public static void tellRules(ServerPlayer p) {
      String lang = I18n.lang(p);
      StringBuilder sb = new StringBuilder(
         I18n.s(lang, "§d§m          §r §d§lСИАМСКИЕ БЛИЗНЕЦЫ §d§m          \n", "§d§m          §r §d§lSIAMESE TWINS §d§m          \n")
      );
      sb.append(
         I18n.s(
            lang,
            "§fКаждые %d минут между вами новая связь. Один — Мучитель, другой — Жертва, потом наоборот.\n",
            "§fEvery %d minutes you get a new link. One is the Punisher, the other the Victim, then it swaps.\n",
            config.linkSeconds / 60
         )
      );
      sb.append(I18n.s(lang, "§e§lВСЕГДА, ПОВЕРХ СВЯЗЕЙ:", "§e§lALWAYS, ON TOP OF LINKS:"));

      for (String r : Always.rules(lang)) {
         sb.append("\n§7• ").append(r);
      }

      for (String r : Always2.rules(lang)) {
         sb.append("\n§7• ").append(r);
      }

      sb.append(I18n.s(lang, "\n§7Повторить: /siam rules. Играешь один — /siam dummy", "\n§7Repeat: /siam rules. Playing alone — /siam dummy"));
      p.sendSystemMessage(Component.literal(sb.toString()));
   }

   private static void keepDummy() {
      if (dummy != null && now % 20L == 0L) {
         LivingEntity d = living(dummy);
         if (d != null) {
            d.setHealth(d.getMaxHealth());
            d.clearFire();
            if (d.getY() < d.level().getMinY() + 5) {
               ServerPlayer p = server.getPlayerList().getPlayers().isEmpty() ? null : (ServerPlayer)server.getPlayerList().getPlayers().get(0);
               if (p != null) {
                  U.tp(d, p.getX() + 2.0, p.getY(), p.getZ());
               }
            }
         }
      }
   }

   private record Job(long at, Runnable r) {
      private Job {
      }
   }
}
