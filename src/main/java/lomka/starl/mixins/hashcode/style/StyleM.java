/*
 * This file is part of Lomka (https://github.com/Starlevka/Lomka)
 * Copyright (C) 2026 Starlev (a.k.a. Starlevka) and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, version 3 of the License only.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package lomka.starl.mixins.hashcode.style;

//? if fabric || (neoforge && >=1.21.4) {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
//?} else {
/*import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;*/
//?}
import java.util.Objects;
import lomka.starl.common.text.StyleTable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
//? if >=1.21.9 {
import net.minecraft.network.chat.FontDescription;
//?} else {
/*import net.minecraft.resources.ResourceLocation;*/
//?}
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Style.class)
public abstract class StyleM {
    
    //? if >=1.21.4 {
    @Shadow @Final private Integer shadowColor;
    //?}
    @Shadow @Final private TextColor color;
    @Shadow @Final private Boolean bold;
    @Shadow @Final private Boolean italic;
    @Shadow @Final private Boolean underlined;
    @Shadow @Final private Boolean strikethrough;
    @Shadow @Final private Boolean obfuscated;
    @Shadow @Final private ClickEvent clickEvent;
    @Shadow @Final private HoverEvent hoverEvent;
    @Shadow @Final private String insertion;
    //? if >=1.21.9 {
    @Shadow @Final private FontDescription font;
    //?} else {
    /*@Shadow @Final private ResourceLocation font;*/
    //?}

    @Unique private int lomka$hashCode;

    /**
     * @author Starlev
     * @reason Replaces Objects.hash(...) Object[] allocation and lazily caches the immutable Style hashCode.
     */
    @Overwrite
    public int hashCode() {
        int h = this.lomka$hashCode;
        if (h == 0) {
            h = 31 + Objects.hashCode(this.color);
            //? if >=1.21.4 {
            h = 31 * h + Objects.hashCode(this.shadowColor);
            //?}
            h = 31 * h + Objects.hashCode(this.bold);
            h = 31 * h + Objects.hashCode(this.italic);
            h = 31 * h + Objects.hashCode(this.underlined);
            h = 31 * h + Objects.hashCode(this.strikethrough);
            h = 31 * h + Objects.hashCode(this.obfuscated);
            h = 31 * h + Objects.hashCode(this.clickEvent);
            h = 31 * h + Objects.hashCode(this.hoverEvent);
            h = 31 * h + Objects.hashCode(this.insertion);
            if (h == 0) h = 1;
            this.lomka$hashCode = h;
        }
        return h;
    }

    //? if fabric || (neoforge && >=1.21.4) {
    @WrapMethod(method = "applyLegacyFormat")
    private Style lomka$fastApplyLegacyFormat(ChatFormatting formatting, Operation<Style> original) {
        if (formatting == null) {
            return original.call((Object) null);
        }
        if (formatting == ChatFormatting.RESET) {
            return Style.EMPTY;
        }
        if (StyleTable.isColor(formatting)) {
            if (
                //? if >=1.21.4 {
                this.shadowColor == null &&
                //?}
                this.clickEvent == null
                && this.hoverEvent == null
                && this.insertion == null
                && this.font == null
            ) {
                Style canonical = StyleTable.getLegacyFromEmpty(formatting);
                if (canonical != null) {
                    return canonical;
                }
            }
            return original.call(formatting);
        }
        if ((Object) this == Style.EMPTY) {
            Style canonical = StyleTable.getLegacyFromEmpty(formatting);
            if (canonical != null) {
                return canonical;
            }
        }
        if (this.lomka$alreadyHasFormat(formatting)) {
            return (Style) (Object) this;
        }
        return original.call(formatting);
    }

    @WrapMethod(method = "applyFormat")
    private Style lomka$fastApplyFormat(ChatFormatting formatting, Operation<Style> original) {
        if (formatting == null) {
            return original.call((Object) null);
        }
        if (formatting == ChatFormatting.RESET) {
            return Style.EMPTY;
        }
        if ((Object) this == Style.EMPTY) {
            Style canonical = StyleTable.getFormatFromEmpty(formatting);
            if (canonical != null) {
                return canonical;
            }
        }
        if (StyleTable.isColor(formatting)) {
            TextColor tc = TextColor.fromLegacyFormat(formatting);
            if (Objects.equals(this.color, tc)) {
                return (Style) (Object) this;
            }
            return original.call(formatting);
        }
        if (this.lomka$alreadyHasFormat(formatting)) {
            return (Style) (Object) this;
        }
        return original.call(formatting);
    }

    @WrapMethod(method = "applyTo")
    private Style lomka$fastApplyTo(Style parent, Operation<Style> original) {
        if (parent == null) {
            return original.call((Object) null);
        }
        if ((Object) this == Style.EMPTY) {
            return parent;
        }
        if (parent == Style.EMPTY || parent == (Object) this) {
            return (Style) (Object) this;
        }
        StyleM p = (StyleM) (Object) parent;
        if ((this.color != null || p.color == null)
            //? if >=1.21.4 {
            && (this.shadowColor != null || p.shadowColor == null)
            //?}
            && (this.bold != null || p.bold == null)
            && (this.italic != null || p.italic == null)
            && (this.underlined != null || p.underlined == null)
            && (this.strikethrough != null || p.strikethrough == null)
            && (this.obfuscated != null || p.obfuscated == null)
            && (this.clickEvent != null || p.clickEvent == null)
            && (this.hoverEvent != null || p.hoverEvent == null)
            && (this.insertion != null || p.insertion == null)
            && (this.font != null || p.font == null)) {
            return (Style) (Object) this;
        }
        return original.call(parent);
    }
    //?} else {
    /*@Inject(method = "applyLegacyFormat", at = @At("HEAD"), cancellable = true)
    private void lomka$fastApplyLegacyFormat(ChatFormatting formatting, CallbackInfoReturnable<Style> cir) {
        if (formatting == null) {
            return;
        }
        if (formatting == ChatFormatting.RESET) {
            cir.setReturnValue(Style.EMPTY);
            return;
        }
        if (StyleTable.isColor(formatting)) {
            if (
                //? if >=1.21.4 {
                this.shadowColor == null &&
                //?}
                this.clickEvent == null
                && this.hoverEvent == null
                && this.insertion == null
                && this.font == null
            ) {
                Style canonical = StyleTable.getLegacyFromEmpty(formatting);
                if (canonical != null) {
                    cir.setReturnValue(canonical);
                }
            }
            return;
        }
        if ((Object) this == Style.EMPTY) {
            Style canonical = StyleTable.getLegacyFromEmpty(formatting);
            if (canonical != null) {
                cir.setReturnValue(canonical);
            }
            return;
        }
        if (this.lomka$alreadyHasFormat(formatting)) {
            cir.setReturnValue((Style) (Object) this);
        }
    }

    @Inject(method = "applyFormat", at = @At("HEAD"), cancellable = true)
    private void lomka$fastApplyFormat(ChatFormatting formatting, CallbackInfoReturnable<Style> cir) {
        if (formatting == null) {
            return;
        }
        if (formatting == ChatFormatting.RESET) {
            cir.setReturnValue(Style.EMPTY);
            return;
        }
        if ((Object) this == Style.EMPTY) {
            Style canonical = StyleTable.getFormatFromEmpty(formatting);
            if (canonical != null) {
                cir.setReturnValue(canonical);
            }
            return;
        }
        if (StyleTable.isColor(formatting)) {
            TextColor tc = TextColor.fromLegacyFormat(formatting);
            if (Objects.equals(this.color, tc)) {
                cir.setReturnValue((Style) (Object) this);
            }
            return;
        }
        if (this.lomka$alreadyHasFormat(formatting)) {
            cir.setReturnValue((Style) (Object) this);
        }
    }

    @Inject(method = "applyTo", at = @At("HEAD"), cancellable = true)
    private void lomka$fastApplyTo(Style parent, CallbackInfoReturnable<Style> cir) {
        if (parent == null) {
            return;
        }
        if ((Object) this == Style.EMPTY) {
            cir.setReturnValue(parent);
            return;
        }
        if (parent == Style.EMPTY || parent == (Object) this) {
            cir.setReturnValue((Style) (Object) this);
            return;
        }
        StyleM p = (StyleM) (Object) parent;
        if ((this.color != null || p.color == null)
            //? if >=1.21.4 {
            && (this.shadowColor != null || p.shadowColor == null)
            //?}
            && (this.bold != null || p.bold == null)
            && (this.italic != null || p.italic == null)
            && (this.underlined != null || p.underlined == null)
            && (this.strikethrough != null || p.strikethrough == null)
            && (this.obfuscated != null || p.obfuscated == null)
            && (this.clickEvent != null || p.clickEvent == null)
            && (this.hoverEvent != null || p.hoverEvent == null)
            && (this.insertion != null || p.insertion == null)
            && (this.font != null || p.font == null)) {
            cir.setReturnValue((Style) (Object) this);
        }
    }*/
    //?}

    @Unique
    private boolean lomka$alreadyHasFormat(ChatFormatting formatting) {
        if (formatting == ChatFormatting.BOLD) {
            return this.bold == Boolean.TRUE;
        }
        if (formatting == ChatFormatting.ITALIC) {
            return this.italic == Boolean.TRUE;
        }
        if (formatting == ChatFormatting.UNDERLINE) {
            return this.underlined == Boolean.TRUE;
        }
        if (formatting == ChatFormatting.STRIKETHROUGH) {
            return this.strikethrough == Boolean.TRUE;
        }
        if (formatting == ChatFormatting.OBFUSCATED) {
            return this.obfuscated == Boolean.TRUE;
        }
        return false;
    }
}
