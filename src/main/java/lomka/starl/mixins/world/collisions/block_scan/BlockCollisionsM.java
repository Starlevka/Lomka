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

package lomka.starl.mixins.world.collisions.block_scan;

import com.google.common.collect.AbstractIterator;
//? if >=1.20 {
import java.util.function.BiFunction;
//?}
import lomka.starl.common.world.collisions.BlockCollisionsCheck;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Cursor3D;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Defers {@code Shapes.create(box)} until a potentially intersecting non-cube block is reached, caches section. */
@Mixin(BlockCollisions.class)
//? if >=1.20 {
public abstract class BlockCollisionsM<T> extends AbstractIterator<T> implements BlockCollisionsCheck.CollisionSource {
//?} else {
/*public abstract class BlockCollisionsM extends AbstractIterator<VoxelShape> implements BlockCollisionsCheck.CollisionSource {*/
//?}

    @Shadow @Final private AABB box;
    @Shadow @Final private CollisionContext context;
    @Shadow @Final private Cursor3D cursor;
    @Shadow @Final private BlockPos.MutableBlockPos pos;
    @Shadow @Final @Mutable private VoxelShape entityShape;
    @Shadow @Final private CollisionGetter collisionGetter;
    @Shadow @Final private boolean onlySuffocatingBlocks;
    @Shadow private BlockGetter cachedBlockGetter;
    //? if >=1.20 {
    @Shadow @Final private BiFunction<BlockPos.MutableBlockPos, VoxelShape, T> resultProvider;
    //?}

    @Unique private int lomka$cachedChunkX;
    @Unique private int lomka$cachedChunkZ;

    //? if >=1.21.4 {
    @Redirect(
            method = "<init>(Lnet/minecraft/world/level/CollisionGetter;Lnet/minecraft/world/phys/shapes/CollisionContext;Lnet/minecraft/world/phys/AABB;ZLjava/util/function/BiFunction;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/shapes/Shapes;create(Lnet/minecraft/world/phys/AABB;)Lnet/minecraft/world/phys/shapes/VoxelShape;")
    )
    //?} else if >=1.20 {
    /*@Redirect(
            method = "<init>(Lnet/minecraft/world/level/CollisionGetter;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;ZLjava/util/function/BiFunction;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/shapes/Shapes;create(Lnet/minecraft/world/phys/AABB;)Lnet/minecraft/world/phys/shapes/VoxelShape;")
    )*/
    //?} else {
    /*@Redirect(
            method = "<init>(Lnet/minecraft/world/level/CollisionGetter;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Z)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/shapes/Shapes;create(Lnet/minecraft/world/phys/AABB;)Lnet/minecraft/world/phys/shapes/VoxelShape;")
    )*/
    //?}
    private VoxelShape lomka$deferEntityShape(AABB aabb) {
        return null;
    }

    /**
     * @author Starlev
     * @reason Caches section coordinates directly as {@code int}s instead of packing and comparing {@code ChunkPos.asLong(x, z)}.
     */
    @Overwrite
    private BlockGetter getChunk(int i, int j) {
        int k = SectionPos.blockToSectionCoord(i);
        int l = SectionPos.blockToSectionCoord(j);
        if (this.cachedBlockGetter != null && k == this.lomka$cachedChunkX && l == this.lomka$cachedChunkZ) {
            return this.cachedBlockGetter;
        }
        BlockGetter blockgetter = this.collisionGetter.getChunkForCollisions(k, l);
        this.cachedBlockGetter = blockgetter;
        this.lomka$cachedChunkX = k;
        this.lomka$cachedChunkZ = l;
        return blockgetter;
    }

    @Override
    @Unique
    public BlockGetter lomka$getChunk(int i, int j) {
        return this.getChunk(i, j);
    }

    @Override
    @Unique
    public VoxelShape lomka$getOrCreateEntityShape() {
        VoxelShape shape = this.entityShape;
        if (shape == null) {
            shape = Shapes.create(this.box);
            this.entityShape = shape;
        }
        return shape;
    }

    /**
     * @author Starlev
     * @reason Skips empty shapes and non-overlapping bounds before allocating moved {@code VoxelShape} wrappers and {@code this.entityShape}.
     */
    @Override
    @Overwrite
    //? if >=1.20 {
    protected T computeNext() {
    //?} else {
    /*protected VoxelShape computeNext() {*/
    //?}
        VoxelShape moved = BlockCollisionsCheck.nextCollisionShape(
                this,
                this.cursor,
                this.pos,
                this.box,
                this.context,
                this.collisionGetter,
                this.onlySuffocatingBlocks
        );
        if (moved == null) {
            return this.endOfData();
        }
        //? if >=1.20 {
        return this.resultProvider.apply(this.pos, moved);
        //?} else {
        /*return moved;*/
        //?}
    }
}
