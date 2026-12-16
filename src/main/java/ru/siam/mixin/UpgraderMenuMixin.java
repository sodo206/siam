package ru.siam.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.siam.Always;

@Pseudo
@Mixin(targets = "net.execheinz.upgrader.menu.UpgraderMenu")
public abstract class UpgraderMenuMixin {
   @Shadow(remap = false)
   private Player player;
   @Shadow(remap = false)
   private boolean pendingWin;

   public UpgraderMenuMixin() {
   }

   @Inject(method = "applyResult", at = @At("HEAD"), remap = false, require = 0)
   private void siam$result(CallbackInfo ci) {
      if (!this.pendingWin && this.player instanceof ServerPlayer sp) {
         Always.onUpgraderLose(sp);
      }
   }
}
