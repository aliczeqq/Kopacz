package pl.autokopacz.mixin;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.autokopacz.AutoKopacz;

@Mixin(MinecraftClient.class)
public class ClientMixin {
    // bez tego gra przerywa kopanie, gdy nie trzymasz myszki
    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void autokopacz$keepMining(boolean breaking, CallbackInfo ci) {
        if (AutoKopacz.on) ci.cancel();
    }
}
