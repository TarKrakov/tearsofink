package com.tarkrakov.tearsofink.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tarkrakov.tearsofink.client.prologue.DiaryScreen;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EditBox.class)
abstract class DiarySearchTextMixin {
	@WrapOperation(method = "renderWidget", at = @At(value = "INVOKE", target =
			"Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)I"))
	private int tearsOfInk$searchInk(GuiGraphics graphics, Font font, FormattedCharSequence text,
			int x, int y, int color, Operation<Integer> original) {
		if ((Object) this instanceof DiaryScreen.ParchmentSearch) {
			return graphics.drawString(font, text, x, y, color, false);
		}
		return original.call(graphics, font, text, x, y, color);
	}
}
