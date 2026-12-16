package ru.siam.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.siam.client.SiamClient;

@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
   public PlayerModelMixin() {
   }

   @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
   private void siam$parts(AvatarRenderState state, CallbackInfo ci) {
      PlayerModel m = (PlayerModel)(Object)this;
      int mask = 0;
      if (!SiamClient.parts.isEmpty() && Minecraft.getInstance().level != null) {
         Entity e = Minecraft.getInstance().level.getEntity(state.id);
         if (e != null) {
            mask = SiamClient.parts.getOrDefault(e.getUUID(), 0);
         }
      }

      m.head.visible = (mask & 1) == 0;
      boolean body = (mask & 2) == 0;
      m.body.visible = body;
      m.rightArm.visible = body;
      m.leftArm.visible = body;
      boolean legs = (mask & 4) == 0;
      m.rightLeg.visible = legs;
      m.leftLeg.visible = legs;
      float ly = legs && (mask & 8) != 0 ? 0.45F : 1.0F;
      m.rightLeg.yScale = ly;
      m.leftLeg.yScale = ly;
   }
}
