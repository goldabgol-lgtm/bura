package com.example.cleanloading.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin extends Screen {
    @Shadow
    private LevelLoadTracker loadTracker;

    @Shadow
    private float smoothedProgress;

    protected LevelLoadingScreenMixin(Component title) {
        super(title);
    }

    // Фон рисует extractBackground(): игра вызывает его сама ДО этого метода.
    // Повторный вызов отсюда наложил бы фон и размытие второй раз.
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void cleanloading$textOnly(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                       float partialTick, CallbackInfo ci) {
        Component status;
        if (this.loadTracker.hasProgress()) {
            int percent = Mth.clamp(Mth.floor(this.smoothedProgress * 100.0F), 0, 100);
            status = Component.translatableWithFallback(
                    "menu.preparingSpawn", "Preparing spawn area: %s%%", percent);
        } else {
            status = Component.translatable("multiplayer.downloadingTerrain");
        }

        graphics.centeredText(this.font, status,
                this.width / 2, this.height / 2 - this.font.lineHeight / 2, 0xFFFFFFFF);
        ci.cancel();
    }
}
