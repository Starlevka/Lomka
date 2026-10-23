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

package lomka.starl.mixins.net.minecraft.util;

//? if >=1.21.11 {
import net.minecraft.util.IdentifierPattern;
//?} else if >=1.20 {
/*import net.minecraft.util.ResourceLocationPattern;
*///?}
import lomka.starl.utils.RegexPredicates;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=1.21.11 {
@Mixin(IdentifierPattern.class)
//?} else if >=1.20 {
/*@Mixin(ResourceLocationPattern.class)
*///?} else {
/*@Mixin(targets = "net.minecraft.server.packs.resources.ResourceFilterSection$ResourceLocationPattern")
*///?}
public abstract class MixinResourcePattern {
    
    @Shadow @Final @Mutable private Predicate<String> namespacePredicate;
    @Shadow @Final @Mutable private Predicate<String> pathPredicate;

    // @author Starlev
    // Keep the original predicates for unsupported expressions and custom implementations.
    @Inject(method = "<init>", at = @At("RETURN"))
    private void lomka$specializePredicates(Optional<Pattern> namespace, Optional<Pattern> path, CallbackInfo ci) {
        if (namespace.isPresent()) {
             this.namespacePredicate = RegexPredicates.specialize(namespace.get(), this.namespacePredicate);
        }
        if (path.isPresent()) {
            this.pathPredicate = RegexPredicates.specialize(path.get(), this.pathPredicate);
        }
    }
}