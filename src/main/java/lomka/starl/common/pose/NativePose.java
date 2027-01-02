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

/*
 * Arithmetic adapted from JOML Matrix3f, Copyright (c) 2015-2026 JOML.
 * JOML is MIT-licensed; the notice is shipped in META-INF/licenses/JOML.txt.
 */

package lomka.starl.common.pose;

//? if >=1.19.3 {
import com.sun.management.HotSpotDiagnosticMXBean;
import java.lang.management.ManagementFactory;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionfc;
//? }

/**
 * Pose-stack helpers: fast axis-aligned/general quaternion rotation preserving JOML matrix
 * properties, and allocation-free normal-matrix operations guarded for hardware FMA.
 */
public final class NativePose {

    private NativePose() {}

    //? if >=1.19.3 {
    private static final boolean HAS_HW_FMA = detectHardwareFma();
    private static final int TRANSLATION_OR_IDENTITY =
        Matrix4fc.PROPERTY_IDENTITY | Matrix4fc.PROPERTY_TRANSLATION;
    private static final int ROTATION_PROPS =
        Matrix4fc.PROPERTY_AFFINE | Matrix4fc.PROPERTY_ORTHONORMAL;
    private static final int ROTATE_CLEAR_MASK =
        ~(Matrix4fc.PROPERTY_PERSPECTIVE | Matrix4fc.PROPERTY_IDENTITY | Matrix4fc.PROPERTY_TRANSLATION);

    private static boolean detectHardwareFma() {
        try {
            HotSpotDiagnosticMXBean bean =
                ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class);
            if (bean != null) {
                return Boolean.parseBoolean(bean.getVMOption("UseFMA").getValue());
            }
        } catch (Throwable ignored) {
        }
        return false;
    }
    //? }

    //? if >=1.21 {
    /** Matches out.set(m).invert().transpose(), with identity/translation/orthonormal fast paths. */
    public static Matrix3f normal(Matrix4f m, Matrix3f out) {
        int props = m.properties();
        if ((props & TRANSLATION_OR_IDENTITY) != 0) {
            return out.identity();
        }
        if ((props & Matrix4fc.PROPERTY_ORTHONORMAL) != 0) {
            out.m00 = m.m00(); out.m01 = m.m01(); out.m02 = m.m02();
            out.m10 = m.m10(); out.m11 = m.m11(); out.m12 = m.m12();
            out.m20 = m.m20(); out.m21 = m.m21(); out.m22 = m.m22();
            return out;
        }
        return HAS_HW_FMA ? normalSlowFma(m, out) : normalSlowPlain(m, out);
    }

    private static Matrix3f normalSlowFma(Matrix4f m, Matrix3f out) {
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02();
        float m10 = m.m10(), m11 = m.m11(), m12 = m.m12();
        float m20 = m.m20(), m21 = m.m21(), m22 = m.m22();

        float a = Math.fma(-m01, m10, m00 * m11);
        float b = Math.fma(-m00, m12, m02 * m10);
        float c = Math.fma(-m02, m11, m01 * m12);

        float invDet = 1.0F / Math.fma(a, m22, Math.fma(b, m21, c * m20));

        // Write column 2 first to free a, b, c and reduce XMM register pressure.
        out.m20 = c * invDet;
        out.m21 = b * invDet;
        out.m22 = a * invDet;

        out.m00 = Math.fma(-m21, m12, m11 * m22) * invDet;
        out.m01 = Math.fma(-m10, m22, m20 * m12) * invDet;
        out.m02 = Math.fma(-m20, m11, m10 * m21) * invDet;

        out.m10 = Math.fma(-m01, m22, m21 * m02) * invDet;
        out.m11 = Math.fma(-m20, m02, m00 * m22) * invDet;
        out.m12 = Math.fma(-m00, m21, m20 * m01) * invDet;
        return out;
    }

    private static Matrix3f normalSlowPlain(Matrix4f m, Matrix3f out) {
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02();
        float m10 = m.m10(), m11 = m.m11(), m12 = m.m12();
        float m20 = m.m20(), m21 = m.m21(), m22 = m.m22();

        float a = m00 * m11 - m01 * m10;
        float b = m02 * m10 - m00 * m12;
        float c = m01 * m12 - m02 * m11;

        float invDet = 1.0F / (a * m22 + b * m21 + c * m20);

        out.m20 = c * invDet;
        out.m21 = b * invDet;
        out.m22 = a * invDet;

        out.m00 = (m11 * m22 - m21 * m12) * invDet;
        out.m01 = (m20 * m12 - m10 * m22) * invDet;
        out.m02 = (m10 * m21 - m20 * m11) * invDet;

        out.m10 = (m21 * m02 - m01 * m22) * invDet;
        out.m11 = (m00 * m22 - m20 * m02) * invDet;
        out.m12 = (m20 * m01 - m00 * m21) * invDet;
        return out;
    }

    /** Matches normal.mul(new Matrix3f(right)) without temporary matrix allocation or register spills. */
    public static Matrix3f multiplyNormal(Matrix3f normal, Matrix4fc right) {
        float n00 = normal.m00, n01 = normal.m01, n02 = normal.m02;
        float n10 = normal.m10, n11 = normal.m11, n12 = normal.m12;
        float n20 = normal.m20, n21 = normal.m21, n22 = normal.m22;
        if (HAS_HW_FMA) {
            multiplyNormalFmaCols(normal, n00, n01, n02, n10, n11, n12, n20, n21, n22, right);
        } else {
            multiplyNormalPlainCols(normal, n00, n01, n02, n10, n11, n12, n20, n21, n22, right);
        }
        return normal;
    }

    private static void multiplyNormalFmaCols(
            Matrix3f n,
            float n00, float n01, float n02,
            float n10, float n11, float n12,
            float n20, float n21, float n22,
            Matrix4fc right
    ) {
        float r0 = right.m00(), r1 = right.m01(), r2 = right.m02();
        n.m00 = Math.fma(n00, r0, Math.fma(n10, r1, n20 * r2));
        n.m01 = Math.fma(n01, r0, Math.fma(n11, r1, n21 * r2));
        n.m02 = Math.fma(n02, r0, Math.fma(n12, r1, n22 * r2));

        r0 = right.m10(); r1 = right.m11(); r2 = right.m12();
        n.m10 = Math.fma(n00, r0, Math.fma(n10, r1, n20 * r2));
        n.m11 = Math.fma(n01, r0, Math.fma(n11, r1, n21 * r2));
        n.m12 = Math.fma(n02, r0, Math.fma(n12, r1, n22 * r2));

        r0 = right.m20(); r1 = right.m21(); r2 = right.m22();
        n.m20 = Math.fma(n00, r0, Math.fma(n10, r1, n20 * r2));
        n.m21 = Math.fma(n01, r0, Math.fma(n11, r1, n21 * r2));
        n.m22 = Math.fma(n02, r0, Math.fma(n12, r1, n22 * r2));
    }

    private static void multiplyNormalPlainCols(
            Matrix3f n,
            float n00, float n01, float n02,
            float n10, float n11, float n12,
            float n20, float n21, float n22,
            Matrix4fc right
    ) {
        float r0 = right.m00(), r1 = right.m01(), r2 = right.m02();
        n.m00 = n00 * r0 + n10 * r1 + n20 * r2;
        n.m01 = n01 * r0 + n11 * r1 + n21 * r2;
        n.m02 = n02 * r0 + n12 * r1 + n22 * r2;

        r0 = right.m10(); r1 = right.m11(); r2 = right.m12();
        n.m10 = n00 * r0 + n10 * r1 + n20 * r2;
        n.m11 = n01 * r0 + n11 * r1 + n21 * r2;
        n.m12 = n02 * r0 + n12 * r1 + n22 * r2;

        r0 = right.m20(); r1 = right.m21(); r2 = right.m22();
        n.m20 = n00 * r0 + n10 * r1 + n20 * r2;
        n.m21 = n01 * r0 + n11 * r1 + n21 * r2;
        n.m22 = n02 * r0 + n12 * r1 + n22 * r2;
    }
    //? }

    //? if >=1.19.3 {
    /** Y-first decision tree with identity exit, 1e-5F unit tolerance (catches 90/-90/270 deg), and shared 3x3 rotation matrix. */
    public static void mulPose(Matrix4f pose, Matrix3f normal, Quaternionfc q) {
        float x = q.x();
        float y = q.y();
        float z = q.z();
        float w = q.w();

        if (x == 0.0F) {
            if (z == 0.0F) {
                float w2 = w * w;
                if (y == 0.0F) {
                    if (w2 != 1.0F) {
                        rotateGeneral(pose, normal, 0.0F, 0.0F, 0.0F, w);
                    }
                    return;
                }
                float y2 = y * y;
                if (Math.abs((w2 + y2) - 1.0F) <= 1.0E-5F) {
                    rotateY(pose, normal, 2.0F * y * w, w2 - y2);
                    return;
                }
                rotateGeneral(pose, normal, 0.0F, y, 0.0F, w);
                return;
            }
            if (y == 0.0F) {
                float z2 = z * z;
                float w2 = w * w;
                if (Math.abs((w2 + z2) - 1.0F) <= 1.0E-5F) {
                    rotateZ(pose, normal, 2.0F * z * w, w2 - z2);
                    return;
                }
                rotateGeneral(pose, normal, 0.0F, 0.0F, z, w);
                return;
            }
        } else if (y == 0.0F && z == 0.0F) {
            float x2 = x * x;
            float w2 = w * w;
            if (Math.abs((w2 + x2) - 1.0F) <= 1.0E-5F) {
                rotateX(pose, normal, 2.0F * x * w, w2 - x2);
                return;
            }
            rotateGeneral(pose, normal, x, 0.0F, 0.0F, w);
            return;
        }
        rotateGeneral(pose, normal, x, y, z, w);
    }

    private static void rotateY(Matrix4f m, Matrix3f n, float s, float c) {
        float ns = -s;
        int props = m.properties();
        if ((props & TRANSLATION_OR_IDENTITY) != 0) {
            m.m00(c).m02(ns).m20(s).m22(c).assume(ROTATION_PROPS);
            rotateNormalY(n, s, ns, c);
            return;
        }
        rotateYFull(m, n, s, ns, c, props);
    }

    private static void rotateYFull(Matrix4f m, Matrix3f n, float s, float ns, float c, int props) {
        if ((props & Matrix4fc.PROPERTY_AFFINE) != 0) {
            float m00 = m.m00(), m01 = m.m01(), m02 = m.m02();
            float m20 = m.m20(), m21 = m.m21(), m22 = m.m22();
            if (HAS_HW_FMA) {
                m.m00(Math.fma(m00, c, m20 * ns)).m01(Math.fma(m01, c, m21 * ns)).m02(Math.fma(m02, c, m22 * ns))
                 .m20(Math.fma(m00, s, m20 * c)).m21(Math.fma(m01, s, m21 * c)).m22(Math.fma(m02, s, m22 * c))
                 .assume(props & ROTATE_CLEAR_MASK);
            } else {
                m.m00(m00 * c + m20 * ns).m01(m01 * c + m21 * ns).m02(m02 * c + m22 * ns)
                 .m20(m00 * s + m20 * c).m21(m01 * s + m21 * c).m22(m02 * s + m22 * c)
                 .assume(props & ROTATE_CLEAR_MASK);
            }
        } else {
            rotateYGeneric(m, s, ns, c, props);
        }
        rotateNormalY(n, s, ns, c);
    }

    private static void rotateYGeneric(Matrix4f m, float s, float ns, float c, int props) {
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02(), m03 = m.m03();
        float m20 = m.m20(), m21 = m.m21(), m22 = m.m22(), m23 = m.m23();
        if (HAS_HW_FMA) {
            m.m00(Math.fma(m00, c, m20 * ns)).m01(Math.fma(m01, c, m21 * ns)).m02(Math.fma(m02, c, m22 * ns)).m03(Math.fma(m03, c, m23 * ns))
             .m20(Math.fma(m00, s, m20 * c)).m21(Math.fma(m01, s, m21 * c)).m22(Math.fma(m02, s, m22 * c)).m23(Math.fma(m03, s, m23 * c))
             .assume(props & ROTATE_CLEAR_MASK);
        } else {
            m.m00(m00 * c + m20 * ns).m01(m01 * c + m21 * ns).m02(m02 * c + m22 * ns).m03(m03 * c + m23 * ns)
             .m20(m00 * s + m20 * c).m21(m01 * s + m21 * c).m22(m02 * s + m22 * c).m23(m03 * s + m23 * c)
             .assume(props & ROTATE_CLEAR_MASK);
        }
    }

    private static void rotateNormalY(Matrix3f n, float s, float ns, float c) {
        float n00 = n.m00, n01 = n.m01, n02 = n.m02;
        float n20 = n.m20, n21 = n.m21, n22 = n.m22;
        if (HAS_HW_FMA) {
            n.m00 = Math.fma(n00, c, n20 * ns); n.m01 = Math.fma(n01, c, n21 * ns); n.m02 = Math.fma(n02, c, n22 * ns);
            n.m20 = Math.fma(n00, s, n20 * c); n.m21 = Math.fma(n01, s, n21 * c); n.m22 = Math.fma(n02, s, n22 * c);
        } else {
            n.m00 = n00 * c + n20 * ns; n.m01 = n01 * c + n21 * ns; n.m02 = n02 * c + n22 * ns;
            n.m20 = n00 * s + n20 * c; n.m21 = n01 * s + n21 * c; n.m22 = n02 * s + n22 * c;
        }
    }

    private static void rotateX(Matrix4f m, Matrix3f n, float s, float c) {
        float ns = -s;
        int props = m.properties();
        if ((props & TRANSLATION_OR_IDENTITY) != 0) {
            m.m11(c).m12(s).m21(ns).m22(c).assume(ROTATION_PROPS);
            rotateNormalX(n, s, ns, c);
            return;
        }
        rotateXFull(m, n, s, ns, c, props);
    }

    private static void rotateXFull(Matrix4f m, Matrix3f n, float s, float ns, float c, int props) {
        if ((props & Matrix4fc.PROPERTY_AFFINE) != 0) {
            float m10 = m.m10(), m11 = m.m11(), m12 = m.m12();
            float m20 = m.m20(), m21 = m.m21(), m22 = m.m22();
            if (HAS_HW_FMA) {
                m.m10(Math.fma(m10, c, m20 * s)).m11(Math.fma(m11, c, m21 * s)).m12(Math.fma(m12, c, m22 * s))
                 .m20(Math.fma(m10, ns, m20 * c)).m21(Math.fma(m11, ns, m21 * c)).m22(Math.fma(m12, ns, m22 * c))
                 .assume(props & ROTATE_CLEAR_MASK);
            } else {
                m.m10(m10 * c + m20 * s).m11(m11 * c + m21 * s).m12(m12 * c + m22 * s)
                 .m20(m10 * ns + m20 * c).m21(m11 * ns + m21 * c).m22(m12 * ns + m22 * c)
                 .assume(props & ROTATE_CLEAR_MASK);
            }
        } else {
            rotateXGeneric(m, s, ns, c, props);
        }
        rotateNormalX(n, s, ns, c);
    }

    private static void rotateXGeneric(Matrix4f m, float s, float ns, float c, int props) {
        float m10 = m.m10(), m11 = m.m11(), m12 = m.m12(), m13 = m.m13();
        float m20 = m.m20(), m21 = m.m21(), m22 = m.m22(), m23 = m.m23();
        if (HAS_HW_FMA) {
            m.m10(Math.fma(m10, c, m20 * s)).m11(Math.fma(m11, c, m21 * s)).m12(Math.fma(m12, c, m22 * s)).m13(Math.fma(m13, c, m23 * s))
             .m20(Math.fma(m10, ns, m20 * c)).m21(Math.fma(m11, ns, m21 * c)).m22(Math.fma(m12, ns, m22 * c)).m23(Math.fma(m13, ns, m23 * c))
             .assume(props & ROTATE_CLEAR_MASK);
        } else {
            m.m10(m10 * c + m20 * s).m11(m11 * c + m21 * s).m12(m12 * c + m22 * s).m13(m13 * c + m23 * s)
             .m20(m10 * ns + m20 * c).m21(m11 * ns + m21 * c).m22(m12 * ns + m22 * c).m23(m13 * ns + m23 * c)
             .assume(props & ROTATE_CLEAR_MASK);
        }
    }

    private static void rotateNormalX(Matrix3f n, float s, float ns, float c) {
        float n10 = n.m10, n11 = n.m11, n12 = n.m12;
        float n20 = n.m20, n21 = n.m21, n22 = n.m22;
        if (HAS_HW_FMA) {
            n.m10 = Math.fma(n10, c, n20 * s); n.m11 = Math.fma(n11, c, n21 * s); n.m12 = Math.fma(n12, c, n22 * s);
            n.m20 = Math.fma(n10, ns, n20 * c); n.m21 = Math.fma(n11, ns, n21 * c); n.m22 = Math.fma(n12, ns, n22 * c);
        } else {
            n.m10 = n10 * c + n20 * s; n.m11 = n11 * c + n21 * s; n.m12 = n12 * c + n22 * s;
            n.m20 = n10 * ns + n20 * c; n.m21 = n11 * ns + n21 * c; n.m22 = n12 * ns + n22 * c;
        }
    }

    private static void rotateZ(Matrix4f m, Matrix3f n, float s, float c) {
        float ns = -s;
        int props = m.properties();
        if ((props & TRANSLATION_OR_IDENTITY) != 0) {
            m.m00(c).m01(s).m10(ns).m11(c).assume(ROTATION_PROPS);
            rotateNormalZ(n, s, ns, c);
            return;
        }
        rotateZFull(m, n, s, ns, c, props);
    }

    private static void rotateZFull(Matrix4f m, Matrix3f n, float s, float ns, float c, int props) {
        if ((props & Matrix4fc.PROPERTY_AFFINE) != 0) {
            float m00 = m.m00(), m01 = m.m01(), m02 = m.m02();
            float m10 = m.m10(), m11 = m.m11(), m12 = m.m12();
            if (HAS_HW_FMA) {
                m.m00(Math.fma(m00, c, m10 * s)).m01(Math.fma(m01, c, m11 * s)).m02(Math.fma(m02, c, m12 * s))
                 .m10(Math.fma(m00, ns, m10 * c)).m11(Math.fma(m01, ns, m11 * c)).m12(Math.fma(m02, ns, m12 * c))
                 .assume(props & ROTATE_CLEAR_MASK);
            } else {
                m.m00(m00 * c + m10 * s).m01(m01 * c + m11 * s).m02(m02 * c + m12 * s)
                 .m10(m00 * ns + m10 * c).m11(m01 * ns + m11 * c).m12(m02 * ns + m12 * c)
                 .assume(props & ROTATE_CLEAR_MASK);
            }
        } else {
            rotateZGeneric(m, s, ns, c, props);
        }
        rotateNormalZ(n, s, ns, c);
    }

    private static void rotateZGeneric(Matrix4f m, float s, float ns, float c, int props) {
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02(), m03 = m.m03();
        float m10 = m.m10(), m11 = m.m11(), m12 = m.m12(), m13 = m.m13();
        if (HAS_HW_FMA) {
            m.m00(Math.fma(m00, c, m10 * s)).m01(Math.fma(m01, c, m11 * s)).m02(Math.fma(m02, c, m12 * s)).m03(Math.fma(m03, c, m13 * s))
             .m10(Math.fma(m00, ns, m10 * c)).m11(Math.fma(m01, ns, m11 * c)).m12(Math.fma(m02, ns, m12 * c)).m13(Math.fma(m03, ns, m13 * c))
             .assume(props & ROTATE_CLEAR_MASK);
        } else {
            m.m00(m00 * c + m10 * s).m01(m01 * c + m11 * s).m02(m02 * c + m12 * s).m03(m03 * c + m13 * s)
             .m10(m00 * ns + m10 * c).m11(m01 * ns + m11 * c).m12(m02 * ns + m12 * c).m13(m03 * ns + m13 * c)
             .assume(props & ROTATE_CLEAR_MASK);
        }
    }

    private static void rotateNormalZ(Matrix3f n, float s, float ns, float c) {
        float n00 = n.m00, n01 = n.m01, n02 = n.m02;
        float n10 = n.m10, n11 = n.m11, n12 = n.m12;
        if (HAS_HW_FMA) {
            n.m00 = Math.fma(n00, c, n10 * s); n.m01 = Math.fma(n01, c, n11 * s); n.m02 = Math.fma(n02, c, n12 * s);
            n.m10 = Math.fma(n00, ns, n10 * c); n.m11 = Math.fma(n01, ns, n11 * c); n.m12 = Math.fma(n02, ns, n12 * c);
        } else {
            n.m00 = n00 * c + n10 * s; n.m01 = n01 * c + n11 * s; n.m02 = n02 * c + n12 * s;
            n.m10 = n00 * ns + n10 * c; n.m11 = n01 * ns + n11 * c; n.m12 = n02 * ns + n12 * c;
        }
    }

    // Shared 3x3 rotation matrix for both pose and normal on general 3D quaternions.
    private static void rotateGeneral(Matrix4f m, Matrix3f n, float x, float y, float z, float w) {
        float w2 = w * w, x2 = x * x, y2 = y * y, z2 = z * z;
        float dzw = 2.0F * z * w, dxy = 2.0F * x * y, dxz = 2.0F * x * z;
        float dyw = 2.0F * y * w, dyz = 2.0F * y * z, dxw = 2.0F * x * w;

        float rm00 = w2 + x2 - z2 - y2, rm01 = dxy + dzw, rm02 = dxz - dyw;
        float rm10 = dxy - dzw, rm11 = y2 - z2 + w2 - x2, rm12 = dyz + dxw;
        float rm20 = dyw + dxz, rm21 = dyz - dxw, rm22 = z2 - y2 - x2 + w2;

        int props = m.properties();
        if ((props & TRANSLATION_OR_IDENTITY) != 0) {
            m.m00(rm00).m01(rm01).m02(rm02)
             .m10(rm10).m11(rm11).m12(rm12)
             .m20(rm20).m21(rm21).m22(rm22)
             .assume(ROTATION_PROPS);
        } else if ((props & Matrix4fc.PROPERTY_AFFINE) != 0) {
            if (HAS_HW_FMA) {
                rotateMatrix4AffineFma(m, rm00, rm01, rm02, rm10, rm11, rm12, rm20, rm21, rm22, props);
            } else {
                rotateMatrix4AffinePlain(m, rm00, rm01, rm02, rm10, rm11, rm12, rm20, rm21, rm22, props);
            }
        } else {
            rotateMatrix4Generic(m, rm00, rm01, rm02, rm10, rm11, rm12, rm20, rm21, rm22, props);
        }
        if (HAS_HW_FMA) {
            rotateMatrix3Fma(n, rm00, rm01, rm02, rm10, rm11, rm12, rm20, rm21, rm22);
        } else {
            rotateMatrix3Plain(n, rm00, rm01, rm02, rm10, rm11, rm12, rm20, rm21, rm22);
        }
    }

    private static void rotateMatrix4AffineFma(Matrix4f m,
            float rm00, float rm01, float rm02,
            float rm10, float rm11, float rm12,
            float rm20, float rm21, float rm22, int props) {
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02();
        float m10 = m.m10(), m11 = m.m11(), m12 = m.m12();
        float m20 = m.m20(), m21 = m.m21(), m22 = m.m22();
        m.m00(Math.fma(m00, rm00, Math.fma(m10, rm01, m20 * rm02)))
         .m01(Math.fma(m01, rm00, Math.fma(m11, rm01, m21 * rm02)))
         .m02(Math.fma(m02, rm00, Math.fma(m12, rm01, m22 * rm02)))
         .m10(Math.fma(m00, rm10, Math.fma(m10, rm11, m20 * rm12)))
         .m11(Math.fma(m01, rm10, Math.fma(m11, rm11, m21 * rm12)))
         .m12(Math.fma(m02, rm10, Math.fma(m12, rm11, m22 * rm12)))
         .m20(Math.fma(m00, rm20, Math.fma(m10, rm21, m20 * rm22)))
         .m21(Math.fma(m01, rm20, Math.fma(m11, rm21, m21 * rm22)))
         .m22(Math.fma(m02, rm20, Math.fma(m12, rm21, m22 * rm22)))
         .assume(props & ROTATE_CLEAR_MASK);
    }

    private static void rotateMatrix4AffinePlain(Matrix4f m,
            float rm00, float rm01, float rm02,
            float rm10, float rm11, float rm12,
            float rm20, float rm21, float rm22, int props) {
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02();
        float m10 = m.m10(), m11 = m.m11(), m12 = m.m12();
        float m20 = m.m20(), m21 = m.m21(), m22 = m.m22();
        m.m00(m00 * rm00 + m10 * rm01 + m20 * rm02)
         .m01(m01 * rm00 + m11 * rm01 + m21 * rm02)
         .m02(m02 * rm00 + m12 * rm01 + m22 * rm02)
         .m10(m00 * rm10 + m10 * rm11 + m20 * rm12)
         .m11(m01 * rm10 + m11 * rm11 + m21 * rm12)
         .m12(m02 * rm10 + m12 * rm11 + m22 * rm12)
         .m20(m00 * rm20 + m10 * rm21 + m20 * rm22)
         .m21(m01 * rm20 + m11 * rm21 + m21 * rm22)
         .m22(m02 * rm20 + m12 * rm21 + m22 * rm22)
         .assume(props & ROTATE_CLEAR_MASK);
    }

    private static void rotateMatrix4Generic(Matrix4f m,
            float rm00, float rm01, float rm02,
            float rm10, float rm11, float rm12,
            float rm20, float rm21, float rm22, int props) {
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02(), m03 = m.m03();
        float m10 = m.m10(), m11 = m.m11(), m12 = m.m12(), m13 = m.m13();
        float m20 = m.m20(), m21 = m.m21(), m22 = m.m22(), m23 = m.m23();
        if (HAS_HW_FMA) {
            m.m00(Math.fma(m00, rm00, Math.fma(m10, rm01, m20 * rm02)))
             .m01(Math.fma(m01, rm00, Math.fma(m11, rm01, m21 * rm02)))
             .m02(Math.fma(m02, rm00, Math.fma(m12, rm01, m22 * rm02)))
             .m03(Math.fma(m03, rm00, Math.fma(m13, rm01, m23 * rm02)))
             .m10(Math.fma(m00, rm10, Math.fma(m10, rm11, m20 * rm12)))
             .m11(Math.fma(m01, rm10, Math.fma(m11, rm11, m21 * rm12)))
             .m12(Math.fma(m02, rm10, Math.fma(m12, rm11, m22 * rm12)))
             .m13(Math.fma(m03, rm10, Math.fma(m13, rm11, m23 * rm12)))
             .m20(Math.fma(m00, rm20, Math.fma(m10, rm21, m20 * rm22)))
             .m21(Math.fma(m01, rm20, Math.fma(m11, rm21, m21 * rm22)))
             .m22(Math.fma(m02, rm20, Math.fma(m12, rm21, m22 * rm22)))
             .m23(Math.fma(m03, rm20, Math.fma(m13, rm21, m23 * rm22)))
             .assume(props & ROTATE_CLEAR_MASK);
        } else {
            m.m00(m00 * rm00 + m10 * rm01 + m20 * rm02)
             .m01(m01 * rm00 + m11 * rm01 + m21 * rm02)
             .m02(m02 * rm00 + m12 * rm01 + m22 * rm02)
             .m03(m03 * rm00 + m13 * rm01 + m23 * rm02)
             .m10(m00 * rm10 + m10 * rm11 + m20 * rm12)
             .m11(m01 * rm10 + m11 * rm11 + m21 * rm12)
             .m12(m02 * rm10 + m12 * rm11 + m22 * rm12)
             .m13(m03 * rm10 + m13 * rm11 + m23 * rm12)
             .m20(m00 * rm20 + m10 * rm21 + m20 * rm22)
             .m21(m01 * rm20 + m11 * rm21 + m21 * rm22)
             .m22(m02 * rm20 + m12 * rm21 + m22 * rm22)
             .m23(m03 * rm20 + m13 * rm21 + m23 * rm22)
             .assume(props & ROTATE_CLEAR_MASK);
        }
    }

    private static void rotateMatrix3Fma(Matrix3f n,
            float rm00, float rm01, float rm02,
            float rm10, float rm11, float rm12,
            float rm20, float rm21, float rm22) {
        float n00 = n.m00, n01 = n.m01, n02 = n.m02;
        float n10 = n.m10, n11 = n.m11, n12 = n.m12;
        float n20 = n.m20, n21 = n.m21, n22 = n.m22;
        n.m00 = Math.fma(n00, rm00, Math.fma(n10, rm01, n20 * rm02));
        n.m01 = Math.fma(n01, rm00, Math.fma(n11, rm01, n21 * rm02));
        n.m02 = Math.fma(n02, rm00, Math.fma(n12, rm01, n22 * rm02));
        n.m10 = Math.fma(n00, rm10, Math.fma(n10, rm11, n20 * rm12));
        n.m11 = Math.fma(n01, rm10, Math.fma(n11, rm11, n21 * rm12));
        n.m12 = Math.fma(n02, rm10, Math.fma(n12, rm11, n22 * rm12));
        n.m20 = Math.fma(n00, rm20, Math.fma(n10, rm21, n20 * rm22));
        n.m21 = Math.fma(n01, rm20, Math.fma(n11, rm21, n21 * rm22));
        n.m22 = Math.fma(n02, rm20, Math.fma(n12, rm21, n22 * rm22));
    }

    private static void rotateMatrix3Plain(Matrix3f n,
            float rm00, float rm01, float rm02,
            float rm10, float rm11, float rm12,
            float rm20, float rm21, float rm22) {
        float n00 = n.m00, n01 = n.m01, n02 = n.m02;
        float n10 = n.m10, n11 = n.m11, n12 = n.m12;
        float n20 = n.m20, n21 = n.m21, n22 = n.m22;
        n.m00 = n00 * rm00 + n10 * rm01 + n20 * rm02;
        n.m01 = n01 * rm00 + n11 * rm01 + n21 * rm02;
        n.m02 = n02 * rm00 + n12 * rm01 + n22 * rm02;
        n.m10 = n00 * rm10 + n10 * rm11 + n20 * rm12;
        n.m11 = n01 * rm10 + n11 * rm11 + n21 * rm12;
        n.m12 = n02 * rm10 + n12 * rm11 + n22 * rm12;
        n.m20 = n00 * rm20 + n10 * rm21 + n20 * rm22;
        n.m21 = n01 * rm20 + n11 * rm21 + n21 * rm22;
        n.m22 = n02 * rm20 + n12 * rm21 + n22 * rm22;
    }
    //? }
}
