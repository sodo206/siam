package ru.siam;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;

public final class SNet {
   public static void init() {
      PayloadTypeRegistry.clientboundPlay().register(SNet.Banner.TYPE, SNet.Banner.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(SNet.Hud.TYPE, SNet.Hud.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(SNet.View.TYPE, SNet.View.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(SNet.Cam.TYPE, SNet.Cam.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(SNet.Parts.TYPE, SNet.Parts.CODEC);
   }

   public static void send(ServerPlayer p, CustomPacketPayload pl) {
      if (ServerPlayNetworking.canSend(p, pl.type())) {
         ServerPlayNetworking.send(p, pl);
      }
   }

   private SNet() {
   }

   public record Banner(String header, String title, int role, String text, int ticks) implements CustomPacketPayload {
      public static final Type<SNet.Banner> TYPE = new Type(Siam.id("banner"));
      public static final StreamCodec<RegistryFriendlyByteBuf, SNet.Banner> CODEC = CustomPacketPayload.codec((v, b) -> {
         b.writeUtf(v.header);
         b.writeUtf(v.title);
         b.writeVarInt(v.role);
         b.writeUtf(v.text);
         b.writeVarInt(v.ticks);
      }, b -> new SNet.Banner(b.readUtf(), b.readUtf(), b.readVarInt(), b.readUtf(), b.readVarInt()));

      public Banner {
      }

      public Type<SNet.Banner> type() {
         return TYPE;
      }
   }

   public record Cam(int mode) implements CustomPacketPayload {
      public static final Type<SNet.Cam> TYPE = new Type(Siam.id("cam"));
      public static final StreamCodec<RegistryFriendlyByteBuf, SNet.Cam> CODEC = CustomPacketPayload.codec(
         (v, b) -> b.writeVarInt(v.mode), b -> new SNet.Cam(b.readVarInt())
      );

      public Cam {
      }

      public Type<SNet.Cam> type() {
         return TYPE;
      }
   }

   public record Hud(String name, int role, String line, int seconds, boolean paused) implements CustomPacketPayload {
      public static final Type<SNet.Hud> TYPE = new Type(Siam.id("hud"));
      public static final StreamCodec<RegistryFriendlyByteBuf, SNet.Hud> CODEC = CustomPacketPayload.codec((v, b) -> {
         b.writeUtf(v.name);
         b.writeVarInt(v.role);
         b.writeUtf(v.line);
         b.writeVarInt(v.seconds);
         b.writeBoolean(v.paused);
      }, b -> new SNet.Hud(b.readUtf(), b.readVarInt(), b.readUtf(), b.readVarInt(), b.readBoolean()));

      public Hud {
      }

      public Type<SNet.Hud> type() {
         return TYPE;
      }
   }

   public record Parts(List<UUID> ids, List<Integer> masks) implements CustomPacketPayload {
      public static final Type<SNet.Parts> TYPE = new Type(Siam.id("parts"));
      public static final StreamCodec<RegistryFriendlyByteBuf, SNet.Parts> CODEC = CustomPacketPayload.codec((v, b) -> {
         b.writeVarInt(v.ids.size());

         for (int i = 0; i < v.ids.size(); i++) {
            b.writeUUID(v.ids.get(i));
            b.writeVarInt(v.masks.get(i));
         }
      }, b -> {
         int n = b.readVarInt();
         List<UUID> a = new ArrayList<>();
         List<Integer> m = new ArrayList<>();

         for (int i = 0; i < n; i++) {
            a.add(b.readUUID());
            m.add(b.readVarInt());
         }

         return new SNet.Parts(a, m);
      });

      public Parts {
      }

      public Type<SNet.Parts> type() {
         return TYPE;
      }
   }

   public record View(Optional<UUID> eyes, List<UUID> hidden) implements CustomPacketPayload {
      public static final Type<SNet.View> TYPE = new Type(Siam.id("view"));
      public static final StreamCodec<RegistryFriendlyByteBuf, SNet.View> CODEC = CustomPacketPayload.codec((v, b) -> {
         b.writeBoolean(v.eyes.isPresent());
         v.eyes.ifPresent(ux -> b.writeUUID(ux));
         b.writeVarInt(v.hidden.size());

         for (UUID u : v.hidden) {
            b.writeUUID(u);
         }
      }, b -> {
         Optional<UUID> e = b.readBoolean() ? Optional.of(b.readUUID()) : Optional.empty();
         int n = b.readVarInt();
         List<UUID> h = new ArrayList<>();

         for (int i = 0; i < n; i++) {
            h.add(b.readUUID());
         }

         return new SNet.View(e, h);
      });

      public View {
      }

      public Type<SNet.View> type() {
         return TYPE;
      }
   }
}
