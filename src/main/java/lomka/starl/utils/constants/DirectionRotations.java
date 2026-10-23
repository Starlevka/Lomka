//? if >=1.18 {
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

package lomka.starl.utils.constants;

//? if >=1.19.3 {
import org.joml.Quaternionf;
//?} else {
/*import com.mojang.math.Quaternion;
import com.mojang.math.Vector3f;
*///?}

/**
 * Private rotation templates in DOWN/UP/NORTH/SOUTH/WEST/EAST order. Templates never escape;
 * every caller receives its own mutable result. This holder is outside the mixin package and
 * is initialized only when a rotation needs its components, using the active math-library mode.
 */
public final class DirectionRotations {
    //? if >=1.19.3 {
    private static final Quaternionf[] ROTATIONS = {
        new Quaternionf().rotationX(3.1415927F),
        null,
        new Quaternionf().rotationXYZ(1.5707964F, 0.0F, 3.1415927F),
        new Quaternionf().rotationX(1.5707964F),
        new Quaternionf().rotationXYZ(1.5707964F, 0.0F, 1.5707964F),
        new Quaternionf().rotationXYZ(1.5707964F, 0.0F, -1.5707964F)
    };

    public static void copy(int ordinal, Quaternionf result) {
        result.set(ROTATIONS[ordinal]);
    }
    //?} else {
    /*private static final Quaternion[] ROTATIONS = createRotations();

    private static Quaternion[] createRotations() {
        // Build from private canonical axes, even if a mod changed the public axes before first use.
        Vector3f x = new Vector3f(1.0F, 0.0F, 0.0F);
        Vector3f z = new Vector3f(0.0F, 0.0F, 1.0F);
        Quaternion[] rotations = new Quaternion[6];
        rotations[0] = x.rotationDegrees(180.0F);
        rotations[2] = x.rotationDegrees(90.0F);
        rotations[2].mul(z.rotationDegrees(180.0F));
        rotations[3] = x.rotationDegrees(90.0F);
        rotations[4] = x.rotationDegrees(90.0F);
        rotations[4].mul(z.rotationDegrees(90.0F));
        rotations[5] = x.rotationDegrees(90.0F);
        rotations[5].mul(z.rotationDegrees(-90.0F));
        return rotations;
    }

    public static Quaternion rotation(int ordinal) {
        Vector3f x = Vector3f.XP;
        if (x != null && x.x() == 1.0F
                && Float.floatToRawIntBits(x.y()) == 0 && Float.floatToRawIntBits(x.z()) == 0) {
            if (ordinal == 1) {
                return Quaternion.ONE.copy();
            }
            if (ordinal == 0 || ordinal == 3) {
                return new Quaternion(ROTATIONS[ordinal]);
            }
            Vector3f z = Vector3f.ZP;
            if (z != null && Float.floatToRawIntBits(z.x()) == 0
                    && Float.floatToRawIntBits(z.y()) == 0 && z.z() == 1.0F) {
                return new Quaternion(ROTATIONS[ordinal]);
            }
        }
        return liveRotation(ordinal);
    }

    private static Quaternion liveRotation(int ordinal) {
        // Preserve the original operation order and failure behavior for foreign axis values.
        Quaternion rotation = Vector3f.XP.rotationDegrees(90.0F);
        switch (ordinal) {
            case 0: return Vector3f.XP.rotationDegrees(180.0F);
            case 1: return Quaternion.ONE.copy();
            case 2: rotation.mul(Vector3f.ZP.rotationDegrees(180.0F)); return rotation;
            case 3: return rotation;
            case 4: rotation.mul(Vector3f.ZP.rotationDegrees(90.0F)); return rotation;
            case 5: rotation.mul(Vector3f.ZP.rotationDegrees(-90.0F)); return rotation;
            default: throw new IncompatibleClassChangeError();
        }
    }
    *///?}

    private DirectionRotations() {
    }
}
//?}
