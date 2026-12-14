//? if >=1.21 {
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

package lomka.starl.common.render.frustum;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import org.joml.FrustumIntersection;
import org.joml.Vector4f;

/** Access to JOML's existing planes without replacing its intersection object. */
public final class NativeFrustum {

    private static final MethodHandles.Lookup LOOKUP = lookup();
    private static final VarHandle PLANES = field("planes", Vector4f[].class);
    private static final VarHandle NXX = field("nxX", float.class);
    private static final VarHandle NXY = field("nxY", float.class);
    private static final VarHandle NXZ = field("nxZ", float.class);
    private static final VarHandle NXW = field("nxW", float.class);
    private static final VarHandle PXX = field("pxX", float.class);
    private static final VarHandle PXY = field("pxY", float.class);
    private static final VarHandle PXZ = field("pxZ", float.class);
    private static final VarHandle PXW = field("pxW", float.class);
    private static final VarHandle NYX = field("nyX", float.class);
    private static final VarHandle NYY = field("nyY", float.class);
    private static final VarHandle NYZ = field("nyZ", float.class);
    private static final VarHandle NYW = field("nyW", float.class);
    private static final VarHandle PYX = field("pyX", float.class);
    private static final VarHandle PYY = field("pyY", float.class);
    private static final VarHandle PYZ = field("pyZ", float.class);
    private static final VarHandle PYW = field("pyW", float.class);
    private static final VarHandle NZX = field("nzX", float.class);
    private static final VarHandle NZY = field("nzY", float.class);
    private static final VarHandle NZZ = field("nzZ", float.class);
    private static final VarHandle NZW = field("nzW", float.class);
    private static final VarHandle PZX = field("pzX", float.class);
    private static final VarHandle PZY = field("pzY", float.class);
    private static final VarHandle PZZ = field("pzZ", float.class);
    private static final VarHandle PZW = field("pzW", float.class);
    private static final boolean CAN_COPY = PLANES != null
        && NXX != null
        && NXY != null
        && NXZ != null
        && NXW != null
        && PXX != null
        && PXY != null
        && PXZ != null
        && PXW != null
        && NYX != null
        && NYY != null
        && NYZ != null
        && NYW != null
        && PYX != null
        && PYY != null
        && PYZ != null
        && PYW != null
        && NZX != null
        && NZY != null
        && NZZ != null
        && NZW != null
        && PZX != null
        && PZY != null
        && PZZ != null
        && PZW != null;

    private NativeFrustum() {}

    private static MethodHandles.Lookup lookup() {
        try {
            return MethodHandles.privateLookupIn(FrustumIntersection.class, MethodHandles.lookup());
        } catch (IllegalAccessException | RuntimeException exception) {
            return null;
        }
    }

    private static VarHandle field(String name, Class<?> type) {
        if (LOOKUP == null) return null;
        try {
            VarHandle handle = LOOKUP.findVarHandle(FrustumIntersection.class, name, type);
            return type == float.class && !handle.isAccessModeSupported(VarHandle.AccessMode.SET)
                ? null : handle;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return null;
        }
    }

    /** Returns null when direct plane access is unavailable; callers use JOML instead. */
    public static Vector4f[] planes(FrustumIntersection intersection) {
        if (PLANES == null) return null;
        Vector4f[] planes = (Vector4f[]) PLANES.get(intersection);
        if (planes == null || planes.length != 6) return null;
        for (int i = 0; i < 6; i++) if (planes[i] == null) return null;
        return planes;
    }

    /** Copies values only; the destination keeps its intersection, array and vector identities. */
    public static boolean copy(FrustumIntersection source, FrustumIntersection target) {
        if (!CAN_COPY) return false;
        Vector4f[] from = planes(source);
        Vector4f[] to = planes(target);
        if (from == null || to == null) return false;
        if (source == target) return true;
        NXX.set(target, (float) NXX.get(source));
        NXY.set(target, (float) NXY.get(source));
        NXZ.set(target, (float) NXZ.get(source));
        NXW.set(target, (float) NXW.get(source));
        PXX.set(target, (float) PXX.get(source));
        PXY.set(target, (float) PXY.get(source));
        PXZ.set(target, (float) PXZ.get(source));
        PXW.set(target, (float) PXW.get(source));
        NYX.set(target, (float) NYX.get(source));
        NYY.set(target, (float) NYY.get(source));
        NYZ.set(target, (float) NYZ.get(source));
        NYW.set(target, (float) NYW.get(source));
        PYX.set(target, (float) PYX.get(source));
        PYY.set(target, (float) PYY.get(source));
        PYZ.set(target, (float) PYZ.get(source));
        PYW.set(target, (float) PYW.get(source));
        NZX.set(target, (float) NZX.get(source));
        NZY.set(target, (float) NZY.get(source));
        NZZ.set(target, (float) NZZ.get(source));
        NZW.set(target, (float) NZW.get(source));
        PZX.set(target, (float) PZX.get(source));
        PZY.set(target, (float) PZY.get(source));
        PZZ.set(target, (float) PZZ.get(source));
        PZW.set(target, (float) PZW.get(source));
        for (int i = 0; i < 6; i++) to[i].set(from[i]);
        return true;
    }

    /** Nearest-corner tests, in the same arithmetic order as JOML's inside classification. */
    public static boolean fullyInside(Vector4f[] planes,
        float minX, float minY, float minZ, float maxX, float maxY, float maxZ
    ) {
        return planeInside(planes[0], minX, minY, minZ, maxX, maxY, maxZ)
            && planeInside(planes[1], minX, minY, minZ, maxX, maxY, maxZ)
            && planeInside(planes[2], minX, minY, minZ, maxX, maxY, maxZ)
            && planeInside(planes[3], minX, minY, minZ, maxX, maxY, maxZ)
            && planeInside(planes[4], minX, minY, minZ, maxX, maxY, maxZ)
            && planeInside(planes[5], minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static boolean planeInside(Vector4f p,
        float minX, float minY, float minZ, float maxX, float maxY, float maxZ
    ) {
        return p.x * (p.x < 0 ? maxX : minX)
             + p.y * (p.y < 0 ? maxY : minY)
             + p.z * (p.z < 0 ? maxZ : minZ) >= -p.w;
    }
}
//? }
