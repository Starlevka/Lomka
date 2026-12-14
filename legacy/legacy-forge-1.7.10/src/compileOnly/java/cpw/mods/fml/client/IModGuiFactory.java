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

package cpw.mods.fml.client;

import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;

/**
 * Compile-only signatures for the FML GUI extension. The universal Forge artifact exposes
 * obfuscated Minecraft types; these named signatures are never packaged in the mod jar.
 * The implementation uses no runtime category/handler methods.
 */
public interface IModGuiFactory {
    void initialize(Minecraft minecraft);
    Class<? extends GuiScreen> mainConfigGuiClass();
    Set<RuntimeOptionCategoryElement> runtimeGuiCategories();
    RuntimeOptionGuiHandler getHandlerFor(RuntimeOptionCategoryElement element);
    final class RuntimeOptionCategoryElement {}
    interface RuntimeOptionGuiHandler {}
}
