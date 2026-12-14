//$ if >=1.12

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

package lomka.starl.mixins.resources.packs.fallback;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import com.google.common.collect.Lists;
import net.minecraft.client.resources.FallbackResourceManager;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.SimpleResource;
import net.minecraft.client.resources.data.MetadataSerializer;
import net.minecraft.util.ResourceLocation;

/**
 * Reuses the {@code .mcmeta} identifier during 1.12.2 resource lookup.
 *
 * <p>The single-resource walk creates it on the first metadata check and reuses
 * it for subsequent packs even when metadata is absent. The multi-resource walk
 * creates it only after finding the requested resource, then reuses it across packs.
 * No identifier is cached between requests.
 *
 * <p>Iteration order, the highest-priority-pack-wins selection, the debug-logging wrapper in
 * {@code getInputStream}, and the {@link FileNotFoundException} on a total miss are all
 * unchanged. {@code checkResourcePath} is still called first in both methods, so the
 * {@code ".."} rejection happens before anything else, exactly as before.
 */
@Mixin(FallbackResourceManager.class)
public abstract class FallbackResourceManagerM {

	@Shadow @Final protected List<IResourcePack> resourcePacks;

	@Shadow @Final private MetadataSerializer frmMetadataSerializer;

	@Shadow
	protected abstract InputStream getInputStream(ResourceLocation location, IResourcePack pack)
			throws IOException;

	@Shadow
	private void checkResourcePath(ResourceLocation location) throws IOException {
		throw new AssertionError();
	}

	@Shadow
	private static ResourceLocation getLocationMcmeta(ResourceLocation location) {
		throw new AssertionError();
	}

	/**
	 * @author Starlev
	 * @reason Reuses one metadata identifier across the fallback walk, including
	 *         metadata misses, instead of recreating it for each pack.
	 */
	@Overwrite
	public IResource getResource(ResourceLocation location) throws IOException {
		this.checkResourcePath(location);

		IResourcePack metadataPack = null;
		ResourceLocation metadataLocation = null;

		for (int i = this.resourcePacks.size() - 1; i >= 0; --i) {
			IResourcePack pack = this.resourcePacks.get(i);

			if (metadataPack == null) {
				if (metadataLocation == null) {
					metadataLocation = getLocationMcmeta(location);
				}
				if (pack.resourceExists(metadataLocation)) {
					metadataPack = pack;
				}
			}

			if (!pack.resourceExists(location)) {
				continue;
			}

			InputStream metadata = metadataPack != null
					? this.getInputStream(metadataLocation, metadataPack)
					: null;

			return new SimpleResource(pack.getPackName(), location, this.getInputStream(location, pack), metadata,
					this.frmMetadataSerializer);
		}

		throw new FileNotFoundException(location.toString());
	}

	/**
	 * @author Starlev
	 * @reason Creates the metadata identifier at most once, only after finding
	 *         a pack containing the requested resource.
	 */
	@Overwrite
	public List<IResource> getAllResources(ResourceLocation location) throws IOException {
		this.checkResourcePath(location);

		List<IResource> resources = Lists.newArrayList();
		ResourceLocation metadataLocation = null;
		boolean metadataResolved = false;

		for (IResourcePack pack : this.resourcePacks) {
			if (!pack.resourceExists(location)) {
				continue;
			}

			InputStream metadata = null;
			if (!metadataResolved) {
				metadataLocation = getLocationMcmeta(location);
				metadataResolved = true;
			}

			if (pack.resourceExists(metadataLocation)) {
				metadata = this.getInputStream(metadataLocation, pack);
			}

			resources.add(new SimpleResource(pack.getPackName(), location, this.getInputStream(location, pack),
					metadata, this.frmMetadataSerializer));
		}

		if (resources.isEmpty()) {
			throw new FileNotFoundException(location.toString());
		}

		return resources;
	}
}
//$ end
