package ru.siam;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;

public final class Items2 {
   public static ItemStack make(Item item, int n, String kind, String name, String... lore) {
      ItemStack s = new ItemStack(item, n);
      CompoundTag t = new CompoundTag();
      t.putString("siam", kind);
      s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
      s.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(st -> st.withItalic(false)));
      if (lore.length > 0) {
         List<Component> l = new ArrayList<>();

         for (String x : lore) {
            l.add(Component.literal(x).withStyle(st -> st.withItalic(false)));
         }

         s.set(DataComponents.LORE, new ItemLore(l));
      }

      return s;
   }

   public static boolean is(ItemStack s, String kind) {
      if (s != null && !s.isEmpty()) {
         CustomData cd = (CustomData)s.get(DataComponents.CUSTOM_DATA);
         return cd != null && kind.equals(cd.copyTag().getStringOr("siam", ""));
      } else {
         return false;
      }
   }

   public static boolean has(LivingEntity e, String kind) {
      if (e instanceof ServerPlayer p) {
         Inventory inv = p.getInventory();

         for (int i = 0; i < inv.getContainerSize(); i++) {
            if (is(inv.getItem(i), kind)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static void give(LivingEntity e, ItemStack s) {
      if (e instanceof ServerPlayer p) {
         if (!p.getInventory().add(s)) {
            ItemEntity ie = new ItemEntity(p.level(), p.getX(), p.getY() + 0.5, p.getZ(), s);
            ie.setNoPickUpDelay();
            p.level().addFreshEntity(ie);
         }
      }
   }

   public static void removeAll(LivingEntity e, String kind) {
      if (e instanceof ServerPlayer p) {
         Inventory inv = p.getInventory();

         for (int i = 0; i < inv.getContainerSize(); i++) {
            if (is(inv.getItem(i), kind)) {
               inv.setItem(i, ItemStack.EMPTY);
            }
         }
      }
   }

   public static ItemStack head(LivingEntity who) {
      ItemStack s = new ItemStack(Items.PLAYER_HEAD);
      if (who instanceof ServerPlayer p) {
         s.set(DataComponents.PROFILE, ResolvableProfile.createResolved(p.getGameProfile()));
      } else if (who instanceof Mannequin mq) {
         s.set(DataComponents.PROFILE, mq.getProfile());
      } else {
         s.set(DataComponents.PROFILE, ResolvableProfile.createUnresolved(U.name(who)));
      }

      return s;
   }

   private Items2() {
   }
}
