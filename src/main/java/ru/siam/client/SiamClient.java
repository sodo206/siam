package ru.siam.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.Entity;
import ru.siam.SNet;
import ru.siam.Siam;

public class SiamClient implements ClientModInitializer {
   public static final Set<UUID> hidden = new HashSet<>();
   public static final Map<UUID, Integer> parts = new HashMap<>();
   static UUID eyes;
   static SNet.Hud hud;
   static long hudAt;

   public SiamClient() {
   }

   public void onInitializeClient() {
      ClientPlayNetworking.registerGlobalReceiver(SNet.Banner.TYPE, (p, ctx) -> Banner.show(p));
      ClientPlayNetworking.registerGlobalReceiver(SNet.Hud.TYPE, (p, ctx) -> {
         hud = p;
         hudAt = System.currentTimeMillis();
      });
      ClientPlayNetworking.registerGlobalReceiver(SNet.View.TYPE, (p, ctx) -> {
         eyes = p.eyes().orElse(null);
         hidden.clear();
         hidden.addAll(p.hidden());
      });
      ClientPlayNetworking.registerGlobalReceiver(
         SNet.Cam.TYPE, (p, ctx) -> ctx.client().options.setCameraType(CameraType.values()[Math.floorMod(p.mode(), CameraType.values().length)])
      );
      ClientPlayNetworking.registerGlobalReceiver(SNet.Parts.TYPE, (p, ctx) -> {
         parts.clear();

         for (int i = 0; i < p.ids().size(); i++) {
            if (p.masks().get(i) != 0) {
               parts.put(p.ids().get(i), p.masks().get(i));
            }
         }
      });
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> {
         eyes = null;
         hidden.clear();
         hud = null;
         parts.clear();
      });
      HudElementRegistry.addLast(Siam.id("banner"), Banner::render);
      HudElementRegistry.addLast(Siam.id("panel"), Panel::render);
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)mc -> {
         if (mc.player != null && mc.level != null) {
            Entity want = mc.player;
            if (eyes != null) {
               for (Entity e : mc.level.entitiesForRendering()) {
                  if (e.getUUID().equals(eyes)) {
                     want = e;
                     break;
                  }
               }
            }

            if (mc.getCameraEntity() != want) {
               mc.setCameraEntity(want);
            }
         }
      });
   }
}
