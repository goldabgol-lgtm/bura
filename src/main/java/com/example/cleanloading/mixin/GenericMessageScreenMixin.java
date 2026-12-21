package com.example.cleanloading.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GenericMessageScreen.class)
public abstract class GenericMessageScreenMixin extends Screen {
    @Unique
    private static final Identifier CLEANLOADING$DIRT =
            Identifier.withDefaultNamespace("textures/block/dirt.png");

    protected GenericMessageScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void cleanloading$plainSavingScreen(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                                float partialTick, CallbackInfo ci) {
        // GenericMessageScreen используется и для других сообщений: их не трогаем
        if (!(this.title.getContents() instanceof TranslatableContents contents)
                || !"menu.savingLevel".equals(contents.getKey())) {
            return;
        }

        // Рамку и подложку рисует текстовый виджет экрана: скрываем его
        for (GuiEventListener child : this.children()) {
            if (child instanceof AbstractWidget widget) {
                widget.visible = false;
            }
        }

        // Затемнённая земля плиткой 32x32, как в 1.13–1.17
        graphics.blit(RenderPipelines.GUI_TEXTURED, CLEANLOADING$DIRT,
                0, 0, 0.0F, 0.0F, this.width, this.height, 32, 32, 0xFF404040);
        graphics.centeredText(this.font, this.title,
                this.width / 2, this.height / 2 - this.font.lineHeight / 2, 0xFFFFFFFF);
        ci.cancel();
    }
}
