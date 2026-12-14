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

package lomka.starl.mixins.network.compression;

import io.netty.buffer.ByteBuf;
import java.nio.ByteBuffer;
import java.util.zip.Inflater;
import net.minecraft.network.CompressionDecoder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(CompressionDecoder.class)
public abstract class CompressionDecoderM {

    @Shadow @Final private Inflater inflater;

    /**
     * @author Starlev
     * @reason Use internalNioBuffer (Netty's cached wrapper accessor) instead of nioBuffer, which allocates a fresh ByteBuffer.
     */
    @Overwrite
    private void setupInflaterInput(ByteBuf bytebuf) {
        ByteBuffer bytebuffer;
        int readable = bytebuf.readableBytes();

        if (bytebuf.nioBufferCount() > 0) {
            ByteBuffer cached;
            try {
                cached = bytebuf.internalNioBuffer(bytebuf.readerIndex(), readable);
            } catch (UnsupportedOperationException noInternalView) {
                cached = bytebuf.nioBuffer();
            }
            bytebuffer = cached;
            bytebuf.skipBytes(readable);
        } else {
            bytebuffer = ByteBuffer.allocateDirect(readable);
            bytebuf.readBytes(bytebuffer);
            bytebuffer.flip();
        }

        this.inflater.setInput(bytebuffer);
    }
}