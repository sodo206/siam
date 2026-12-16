package ru.siam.mixin.client;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.siam.client.SiamClient;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
   public EntityRenderDispatcherMixin() {
   }

   @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
   private <E extends Entity> void siam$hide(E entity, Frustum culler, double x, double y, double z, float pt, CallbackInfoReturnable<Boolean> cir) {
      if (!SiamClient.hidden.isEmpty() && SiamClient.hidden.contains(entity.getUUID())) {
         cir.setReturnValue(false);
      }
   }
}
