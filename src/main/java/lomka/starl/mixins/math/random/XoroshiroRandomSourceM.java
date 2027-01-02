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

package lomka.starl.mixins.math.random;

//? if >=1.21.4 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.util.RandomSource;
//?} else {
/*import net.minecraft.world.level.levelgen.MarsagliaPolarGaussian;*/
//?}
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.Xoroshiro128PlusPlus;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
//? if <1.21.4 {
/*import org.spongepowered.asm.mixin.Final;*/
//?}
import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.4 {
import org.spongepowered.asm.mixin.Overwrite;
//?}
import org.spongepowered.asm.mixin.Shadow;
//? if >=1.21.4 {
import org.spongepowered.asm.mixin.Unique;
//?}
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reseeds the existing {@link Xoroshiro128PlusPlus} generator in place via direct Stafford13
 * mixing, and on >=1.21.4 also skips allocating the cyclic {@code MarsagliaPolarGaussian} helper
 * so HotSpot C2 can scalar-replace short-lived instances created via {@code PositionalRandomFactory#at}.
 */
@Mixin(XoroshiroRandomSource.class)
public abstract class XoroshiroRandomSourceM {

    //? if >=1.21.4 {
    @Unique private static final double LOMKA$DOUBLE_UNIT_2X = 0x1.0p-52; // 2.0 * 2^-53, exact in IEEE-754
    //?}

    @Shadow private Xoroshiro128PlusPlus randomNumberGenerator;

    //? if >=1.21.4 {
    @Unique private double lomka$nextNextGaussian;
    @Unique private boolean lomka$haveNextNextGaussian;

    @WrapOperation(
            method = "<init>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/util/RandomSource;)Lnet/minecraft/world/level/levelgen/MarsagliaPolarGaussian;"
            )
    )
    private net.minecraft.world.level.levelgen.MarsagliaPolarGaussian lomka$skipGaussianAlloc(
            RandomSource self,
            Operation<net.minecraft.world.level.levelgen.MarsagliaPolarGaussian> original
    ) {
        return null;
    }
    //?} else {
    /*@Shadow @Final private MarsagliaPolarGaussian gaussianSource;*/
    //?}

    /*
     * mixStafford13 is a bijection on 64-bit longs with mixStafford13(0) == 0, and GOLDEN_RATIO_64 != 0,
     * so (seedLo | seedHi) can never be 0 for any 64-bit seed. Direct mixing avoids the two Seed128bit
     * records and 6-level inline chain of upgradeSeedTo128bit while staying bit-identical.
     */
    @Inject(
            method = "setSeed",
            at = @At("HEAD"),
            cancellable = true // Compatibility with C2ME OpenCL probably
    )
    private void lomka$reseedInPlace(long seed, CallbackInfo ci) {
        //? if >=1.21.4 {
        this.lomka$haveNextNextGaussian = false;
        long unmixedLo = seed ^ RandomSupport.SILVER_RATIO_64;
        long seedLo = RandomSupport.mixStafford13(unmixedLo);
        long seedHi = RandomSupport.mixStafford13(unmixedLo + RandomSupport.GOLDEN_RATIO_64);
        Xoroshiro128PlusPlus generator = this.randomNumberGenerator;
        if (generator == null) {
            this.randomNumberGenerator = new Xoroshiro128PlusPlus(seedLo, seedHi);
        } else {
            generator.seedLo = seedLo;
            generator.seedHi = seedHi;
        }
        ci.cancel();
        //?} else {
        /*Xoroshiro128PlusPlus generator = this.randomNumberGenerator;
        if (generator == null) {
            return;
        }

        long unmixedLo = seed ^ RandomSupport.SILVER_RATIO_64;
        generator.seedLo = RandomSupport.mixStafford13(unmixedLo);
        generator.seedHi = RandomSupport.mixStafford13(unmixedLo + RandomSupport.GOLDEN_RATIO_64);

        this.gaussianSource.reset();
        ci.cancel();*/
        //?}
    }

    //? if >=1.21.4 {
    /**
     * @author Starlev
     * @reason Inlines Marsaglia polar Gaussian generation without the cyclic helper object or CallbackInfoReturnable boxing.
     */
    @Overwrite
    public double nextGaussian() {
        if (this.lomka$haveNextNextGaussian) {
            this.lomka$haveNextNextGaussian = false;
            return this.lomka$nextNextGaussian;
        }
        Xoroshiro128PlusPlus generator = this.randomNumberGenerator;
        long l = generator.seedLo;
        long m = generator.seedHi;
        double d;
        double e;
        double f;
        do {
            long n1 = Long.rotateLeft(l + m, 17) + l;
            m ^= l;
            l = Long.rotateLeft(l, 49) ^ m ^ (m << 21);
            m = Long.rotateLeft(m, 28);

            long n2 = Long.rotateLeft(l + m, 17) + l;
            m ^= l;
            l = Long.rotateLeft(l, 49) ^ m ^ (m << 21);
            m = Long.rotateLeft(m, 28);

            d = (double) (n1 >>> 11) * LOMKA$DOUBLE_UNIT_2X - 1.0D;
            e = (double) (n2 >>> 11) * LOMKA$DOUBLE_UNIT_2X - 1.0D;
            f = d * d + e * e;
        } while (f >= 1.0D || f == 0.0D);

        generator.seedLo = l;
        generator.seedHi = m;
        double g = Math.sqrt(-2.0D * Math.log(f) / f);
        this.lomka$nextNextGaussian = e * g;
        this.lomka$haveNextNextGaussian = true;
        return d * g;
    }

    /**
     * @author Starlev
     * @reason Advances Xoroshiro128++ state in local registers without computing discarded outputs.
     */
    @Overwrite
    public void consumeCount(int count) {
        if (count > 0) {
            Xoroshiro128PlusPlus generator = this.randomNumberGenerator;
            long l = generator.seedLo;
            long m = generator.seedHi;
            for (int j = 0; j < count; j++) {
                m ^= l;
                l = Long.rotateLeft(l, 49) ^ m ^ (m << 21);
                m = Long.rotateLeft(m, 28);
            }
            generator.seedLo = l;
            generator.seedHi = m;
        }
    }
    //?}
}
