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

package lomka.starl.mixins.resources.packs.zip;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.resource.metadata.ResourceMetadataSection;
import net.minecraft.client.resource.metadata.ResourceMetadataSerializers;
import net.minecraft.client.resource.pack.CustomResourcePack;
//$ if >=1.8
import net.minecraft.resource.Identifier;
//$ else
import net.minecraft.client.resource.Identifier;
//$ end
import org.apache.commons.io.IOUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Caches parsed {@code pack.mcmeta} JSON per resource pack and replaces {@code String.format}
 * path construction in {@link CustomResourcePack} with direct concatenation.
 */
@Mixin(CustomResourcePack.class)
public abstract class CustomResourcePackM {

    @Shadow
    protected abstract InputStream openResource(String name) throws IOException;

    @Unique private JsonObject lomka$packMetadata;
    @Unique private boolean lomka$packMetadataRead;

    /**
     * @author Starlev
     * @reason Parses {@code pack.mcmeta} once per pack instance while keeping per-section parsing and exception wrapping intact.
     */
    @Overwrite
    public <T extends ResourceMetadataSection> T getMetadataSection(ResourceMetadataSerializers serializers, String section)
            throws IOException {
        return serializers.readMetadata(section, this.lomka$packMetadataJson());
    }

    private JsonObject lomka$packMetadataJson() throws IOException {
        JsonObject metadata = this.lomka$packMetadata;
        if (metadata == null && !this.lomka$packMetadataRead) {
            BufferedReader reader = null;
            try {
                reader = new BufferedReader(new InputStreamReader(this.openResource("pack.mcmeta"), StandardCharsets.UTF_8));
                metadata = new JsonParser().parse((Reader) reader).getAsJsonObject();
            } catch (RuntimeException exception) {
                try {
                    throw new JsonParseException(exception);
                } catch (Throwable throwable) {
                    IOUtils.closeQuietly(reader);
                    throw throwable;
                }
            }
            IOUtils.closeQuietly(reader);
            this.lomka$packMetadata = metadata;
            this.lomka$packMetadataRead = true;
        }
        return metadata;
    }

    /**
     * @author Starlev
     * @reason Replaces {@code String.format("%s/%s/%s", ...)} with direct string concatenation.
     */
    @Overwrite
    private static String getPathToResource(Identifier id) {
        return "assets/" + id.getNamespace() + "/" + id.getPath();
    }
}
