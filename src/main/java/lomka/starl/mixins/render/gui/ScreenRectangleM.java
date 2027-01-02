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

package lomka.starl.mixins.render.gui;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.navigation.ScreenRectangle;
//? if >=1.21.11 {
import org.joml.Matrix3x2fc;
//?} else {
/*import org.joml.Matrix3x2f;*/
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Avoids allocating new {@link ScreenRectangle} and {@code Vector2f} instances on identity transforms and contained intersections. */
@Mixin(ScreenRectangle.class)
public abstract class ScreenRectangleM {

    @Shadow public abstract int left();
    @Shadow public abstract int top();
    @Shadow public abstract int right();
    @Shadow public abstract int bottom();

    //? if >=1.21.11 {
    @WrapMethod(method = "transformAxisAligned")
    private ScreenRectangle lomka$identityTransformAxisAligned(Matrix3x2fc pose, Operation<ScreenRectangle> original) {
        if (pose != null
            && pose.m00() == 1.0F && pose.m11() == 1.0F
            && pose.m01() == 0.0F && pose.m10() == 0.0F
            && pose.m20() == 0.0F && pose.m21() == 0.0F) {
            return (ScreenRectangle) (Object) this;
        }
        return original.call(pose);
    }

    @WrapMethod(method = "transformMaxBounds")
    private ScreenRectangle lomka$identityTransformMaxBounds(Matrix3x2fc pose, Operation<ScreenRectangle> original) {
        if (pose != null
            && pose.m00() == 1.0F && pose.m11() == 1.0F
            && pose.m01() == 0.0F && pose.m10() == 0.0F
            && pose.m20() == 0.0F && pose.m21() == 0.0F
            && this.left() <= this.right() && this.top() <= this.bottom()) {
            return (ScreenRectangle) (Object) this;
        }
        return original.call(pose);
    }
    //?} else {
    /*@WrapMethod(method = "transformAxisAligned")
    private ScreenRectangle lomka$identityTransformAxisAligned(Matrix3x2f pose, Operation<ScreenRectangle> original) {
        if (pose != null
            && pose.m00() == 1.0F && pose.m11() == 1.0F
            && pose.m01() == 0.0F && pose.m10() == 0.0F
            && pose.m20() == 0.0F && pose.m21() == 0.0F) {
            return (ScreenRectangle) (Object) this;
        }
        return original.call(pose);
    }

    @WrapMethod(method = "transformMaxBounds")
    private ScreenRectangle lomka$identityTransformMaxBounds(Matrix3x2f pose, Operation<ScreenRectangle> original) {
        if (pose != null
            && pose.m00() == 1.0F && pose.m11() == 1.0F
            && pose.m01() == 0.0F && pose.m10() == 0.0F
            && pose.m20() == 0.0F && pose.m21() == 0.0F
            && this.left() <= this.right() && this.top() <= this.bottom()) {
            return (ScreenRectangle) (Object) this;
        }
        return original.call(pose);
    }*/
    //?}

    @WrapMethod(method = "intersection")
    private ScreenRectangle lomka$fastIntersection(ScreenRectangle other, Operation<ScreenRectangle> original) {
        if (other == null) {
            return original.call((Object) null);
        }
        int al = this.left();
        int at = this.top();
        int ar = this.right();
        int ab = this.bottom();
        int bl = other.left();
        int bt = other.top();
        int br = other.right();
        int bb = other.bottom();
        int l = Math.max(al, bl);
        int t = Math.max(at, bt);
        int r = Math.min(ar, br);
        int b = Math.min(ab, bb);
        if (l >= r || t >= b) {
            return null;
        }
        if (l == al && t == at && r == ar && b == ab) {
            return (ScreenRectangle) (Object) this;
        }
        if (l == bl && t == bt && r == br && b == bb) {
            return other;
        }
        return original.call(other);
    }
}
