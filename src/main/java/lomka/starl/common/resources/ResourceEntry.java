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

package lomka.starl.common.resources;

import net.minecraft.server.packs.PackResources;

/** One resolved pack entry: the pack it came from, a supplier for its bytes, and the pack's index in the fallback list. */
public final class ResourceEntry<S> {

    public final PackResources source;
    public final S resource;
    public final int packIndex;

    public ResourceEntry(PackResources source, S resource, int packIndex) {
        this.source = source;
        this.resource = resource;
        this.packIndex = packIndex;
    }
}
