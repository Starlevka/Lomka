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

import java.util.Objects;
import net.minecraft.network.chat.ClickEvent;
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
            h = 31 * h + Objects.hashCode(this.bold);
            h = 31 * h + Objects.hashCode(this.italic);
            h = 31 * h + Objects.hashCode(this.underlined);
            h = 31 * h + Objects.hashCode(this.strikethrough);
            h = 31 * h + Objects.hashCode(this.obfuscated);
            h = 31 * h + Objects.hashCode(this.clickEvent);
            h = 31 * h + Objects.hashCode(this.hoverEvent);
            h = 31 * h + Objects.hashCode(this.insertion);
            //? if >=1.21.4 {
            h = 31 * h + Objects.hashCode(this.shadowColor);
            //?}
            if (h == 0) h = 1;
            this.lomka$hashCode = h;
        }
        return h;
    }
}
