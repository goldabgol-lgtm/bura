package com.example.cleanloading.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin {
    // Отменяется только полоса прогресса: квадрат чанков и заголовок рисует ванильный код.
    // Метод ищется по сигнатуре (любое имя): graphics, left, top, width, height, progress.
    @Inject(method = "*(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIF)V",
            at = @At("HEAD"), cancellable = true)
    private void cleanloading$percentInsteadOfBar(GuiGraphicsExtractor graphics, int left, int top,
                                                  int width, int height, float progress, CallbackInfo ci) {
        Font font = Minecraft.getInstance().font;
        int percent = Mth.clamp(Mth.floor(progress * 100.0F), 0, 100);
        graphics.centeredText(font, percent + "%", left + width / 2, top, 0xFFFFFFFF);
        ci.cancel();
    }
}
