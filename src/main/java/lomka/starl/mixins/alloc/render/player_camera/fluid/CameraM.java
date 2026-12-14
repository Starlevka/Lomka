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

package lomka.starl.mixins.alloc.render.player_camera.fluid;

//? if <26.1 {
import com.mojang.blaze3d.platform.Window;
import net.minecraft.world.level.BlockGetter;
//?} else {
/*import net.minecraft.client.renderer.Projection;*/
//?}
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
//? if <1.19.3 {
/*import com.mojang.math.Vector3f;*/
//?} else {
import org.joml.Vector3f;
//?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Scalar fluid probes for {@link Camera}.
 */
@Mixin(value = Camera.class, priority = 500)
public abstract class CameraM {

    @Shadow private boolean initialized;
    //? if >=1.21.11 {
    @Shadow private Level level;
    //?} else {
    /*@Shadow private BlockGetter level;*/
    //?}
    @Shadow private Vec3 position;
    @Shadow @Final private BlockPos.MutableBlockPos blockPosition;
    @Shadow @Final private Vector3f forwards;
    @Shadow @Final private Vector3f left;
    @Shadow @Final private Vector3f up;
    //? if >=26.1 {
    /*@Shadow @Final private Projection projection;
    @Shadow @Final private Minecraft minecraft;*/
    //?}

    @Unique private BlockPos.MutableBlockPos lomka$fluidPos;

    //? if >=26.1 {
    /*@Overwrite
    public FogType getFluidInCamera() {
        if (!this.initialized) return FogType.NONE;

        FluidState water = this.level.getFluidState(this.blockPosition);
        if (water.is(FluidTags.WATER)
                && this.position.y < (double) ((float) this.blockPosition.getY()
                        + this.lomka$fluidHeight(water, this.blockPosition))) {
            return FogType.WATER;
        }

        double near = (double) this.projection.zNear();
        double aspect = (double) this.projection.width() / (double) this.projection.height();
        double height = Math.tan((double) ((float) (Integer) this.minecraft.options.fov().get() * 0.017453292F) / 2.0D) * near;
        double width = height * aspect;
        double fx = (double) this.forwards.x() * near;
        double fy = (double) this.forwards.y() * near;
        double fz = (double) this.forwards.z() * near;
        double lx = (double) this.left.x() * width;
        double ly = (double) this.left.y() * width;
        double lz = (double) this.left.z() * width;
        double ux = (double) this.up.x() * height;
        double uy = (double) this.up.y() * height;
        double uz = (double) this.up.z() * height;

        BlockPos.MutableBlockPos fluidPos = this.lomka$fluidPos;
        if (fluidPos == null) {
            this.lomka$fluidPos = fluidPos = new BlockPos.MutableBlockPos();
        }
        for (int i = 0; i < 5; i++) {
            double x = fx, y = fy, z = fz;
            if (i != 0) {
                if (i < 3) {
                    x += ux; y += uy; z += uz;
                } else {
                    x -= ux; y -= uy; z -= uz;
                }
                if ((i & 1) == 1) {
                    x += lx; y += ly; z += lz;
                } else {
                    x -= lx; y -= ly; z -= lz;
                }
            }
            x = this.position.x + x;
            y = this.position.y + y;
            z = this.position.z + z;
            fluidPos.set(x, y, z);

            FluidState fluid = this.level.getFluidState(fluidPos);
            if (fluid.is(FluidTags.LAVA)) {
                if (y <= (double) (this.lomka$fluidHeight(fluid, fluidPos)
                        + (float) fluidPos.getY())) {
                    return FogType.LAVA;
                }
            } else if (this.level.getBlockState(fluidPos).is(Blocks.POWDER_SNOW)) {
                return FogType.POWDER_SNOW;
            }
        }
        return FogType.NONE;
    }*/
    //?} else {
    // Evaluates vanilla's five near-plane probes with local scalar coordinates and a
    // single MutableBlockPos instead of allocating NearPlane, Vec3s, Lists, and BlockPos copies.
    @Overwrite
    public FogType getFluidInCamera() {
        if (!this.initialized) {
            return FogType.NONE;
        }

        FluidState water = this.level.getFluidState(this.blockPosition);
        if (water.is(FluidTags.WATER)
                && this.position.y < (double) ((float) this.blockPosition.getY()
                        + water.getHeight(this.level, this.blockPosition))) {
            return FogType.WATER;
        }

        Minecraft minecraft = Minecraft.getInstance();
        double height = Math.tan((double) ((float) (Integer) minecraft.options.fov().get() * 0.017453292F) / 2.0D)
                * 0.05000000074505806D;
        Window window = minecraft.getWindow();
        double width = height * (double) window.getWidth() / (double) window.getHeight();
        double fx = (double) this.forwards.x() * 0.05000000074505806D;
        double fy = (double) this.forwards.y() * 0.05000000074505806D;
        double fz = (double) this.forwards.z() * 0.05000000074505806D;
        double lx = (double) this.left.x() * width;
        double ly = (double) this.left.y() * width;
        double lz = (double) this.left.z() * width;
        double ux = (double) this.up.x() * height;
        double uy = (double) this.up.y() * height;
        double uz = (double) this.up.z() * height;

        BlockPos.MutableBlockPos checkPos = this.lomka$fluidPos;
        if (checkPos == null) {
            this.lomka$fluidPos = checkPos = new BlockPos.MutableBlockPos();
        }
        for (int i = 0; i < 5; i++) {
            double x = fx, y = fy, z = fz;
            if (i != 0) {
                if (i < 3) {
                    x += ux; y += uy; z += uz;
                } else {
                    x -= ux; y -= uy; z -= uz;
                }
                if ((i & 1) == 1) {
                    x += lx; y += ly; z += lz;
                } else {
                    x -= lx; y -= ly; z -= lz;
                }
            }
            x = this.position.x + x;
            y = this.position.y + y;
            z = this.position.z + z;
            checkPos.set(x, y, z);

            FluidState fs = this.level.getFluidState(checkPos);
            if (fs.is(FluidTags.LAVA)) {
                if (y <= (double) (fs.getHeight(this.level, checkPos) + (float) checkPos.getY())) {
                    return FogType.LAVA;
                }
            } else if (this.level.getBlockState(checkPos).is(Blocks.POWDER_SNOW)) {
                return FogType.POWDER_SNOW;
            }
        }
        return FogType.NONE;
    }
    //?}

    //? if >=26.3 {
    /*@Unique
    private float lomka$fluidHeight(FluidState state, BlockPos pos) {
        return state.getHeightForCamera(this.level, pos);
    }*/
    //?} else if >=26.1 {
    /*@Unique
    private float lomka$fluidHeight(FluidState state, BlockPos pos) {
        return state.getHeight(this.level, pos);
    }*/
    //?}
}
