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

package lomka.starl.mixins.alloc.nbt.bulk_read;

import java.io.DataInput;
import java.io.IOException;
import lomka.starl.common.alloc.nbt.NbtBulkReader;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.NbtAccounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(targets = "net.minecraft.nbt.LongArrayTag$1")
public class LongArrayTagM {

    /**
     * @author Starlev
     * @reason Vanilla reads the array element by element, so every long costs eight read() calls on a DataInputStream.
     */
    //? if >=1.21 {
    @Overwrite
    public LongArrayTag load(DataInput datainput, NbtAccounter nbtaccounter) throws IOException {
        nbtaccounter.accountBytes(24L);
        int count = datainput.readInt();

        nbtaccounter.accountBytes(8L, (long) count);
        return new LongArrayTag(NbtBulkReader.readLongs(datainput, count));
    }
    //? } else if >=1.20 {
    /*@Overwrite
    public LongArrayTag load(DataInput datainput, int i, NbtAccounter nbtaccounter) throws IOException {
        nbtaccounter.accountBytes(24L);
        int count = datainput.readInt();

        nbtaccounter.accountBytes(8L * (long) count);
        return new LongArrayTag(NbtBulkReader.readLongs(datainput, count));
    }
    *///? } else {
    /*@Overwrite
    public LongArrayTag load(DataInput datainput, int i, NbtAccounter nbtaccounter) throws IOException {
        nbtaccounter.accountBits(192L);
        int count = datainput.readInt();

        nbtaccounter.accountBits(64L * (long) count);
        return new LongArrayTag(NbtBulkReader.readLongs(datainput, count));
    }
    *///?}
}
