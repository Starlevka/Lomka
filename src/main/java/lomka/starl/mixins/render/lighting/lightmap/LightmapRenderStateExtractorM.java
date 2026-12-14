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

package lomka.starl.mixins.render.lighting.lightmap;

import lomka.starl.common.render.lighting.LightmapMath;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.EndFlashState;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LightmapRenderStateExtractor.class, priority = 500) // prob Iris/VulkanMod compability too
public abstract class LightmapRenderStateExtractorM {

    @Shadow @Final private GameRenderer renderer;
    @Shadow @Final private Minecraft minecraft;
    @Shadow private boolean needsUpdate;
    @Shadow private float blockLightFlicker;

    @Unique private Vector3f lomka$blockLightTint;
    @Unique private Vector3f lomka$skyLightColor;
    @Unique private Vector3f lomka$ambientColor;
    @Unique private Vector3f lomka$nightVisionColor;

    // Runs after vanilla's early exits (!needsUpdate / null world) so idle frames
    // avoid CallbackInfo allocation while dirty updates reuse cached vectors.
    @Inject(
        method = "extract",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/util/profiling/Profiler;get()Lnet/minecraft/util/profiling/ProfilerFiller;"),
        cancellable = true
    )
    private void lomka$extract(LightmapRenderState renderState, float partialTicks, CallbackInfo ci) {
        if (this.lomka$blockLightTint == null) {
            this.lomka$blockLightTint = new Vector3f();
            this.lomka$skyLightColor = new Vector3f();
            this.lomka$ambientColor = new Vector3f();
            this.lomka$nightVisionColor = new Vector3f();
        }
        ClientLevel level = this.minecraft.level;
        LocalPlayer player = this.minecraft.player;
        ProfilerFiller profiler = Profiler.get();

        profiler.push("lightmap");
        //? if >=26.2 {
        /*Camera camera = this.renderer.mainCamera();
        *///?} else {
        Camera camera = this.renderer.getMainCamera();
        //?}

        renderState.blockFactor = this.blockLightFlicker + 1.4F;

        int blockTint = (Integer) camera.attributeProbe().getValue(EnvironmentAttributes.BLOCK_LIGHT_TINT, partialTicks);
        LightmapMath.setRgb24(this.lomka$blockLightTint, blockTint);
        renderState.blockLightTint = this.lomka$blockLightTint;

        renderState.skyFactor = (Float) camera.attributeProbe().getValue(EnvironmentAttributes.SKY_LIGHT_FACTOR, partialTicks);

        int skyColor = (Integer) camera.attributeProbe().getValue(EnvironmentAttributes.SKY_LIGHT_COLOR, partialTicks);
        LightmapMath.setRgb24(this.lomka$skyLightColor, skyColor);
        renderState.skyLightColor = this.lomka$skyLightColor;

        EndFlashState endFlashState = level.endFlashState();

        if (endFlashState != null && !(Boolean) this.minecraft.options.hideLightningFlash().get()) {
            //? if >=26.2 {
            /*boolean createWorldFog = this.minecraft.gui.hud.getBossOverlay().shouldCreateWorldFog();
            *///?} else {
            boolean createWorldFog = this.minecraft.gui.getBossOverlay().shouldCreateWorldFog();
            //?}
            renderState.skyFactor = LightmapMath.applyEndFlash(
                    renderState.skyFactor,
                    endFlashState.getIntensity(partialTicks),
                    createWorldFog
            );
        }

        int ambient = (Integer) camera.attributeProbe().getValue(EnvironmentAttributes.AMBIENT_LIGHT_COLOR, partialTicks);
        LightmapMath.setRgb24(this.lomka$ambientColor, ambient);
        renderState.ambientColor = this.lomka$ambientColor;

        float gamma = ((Double) this.minecraft.options.gamma().get()).floatValue();
        float darknessEffectScaleOption = ((Double) this.minecraft.options.darknessEffectScale().get()).floatValue();
        float darknessEffectBrightnessModifier = player.getEffectBlendFactor(MobEffects.DARKNESS, partialTicks) * darknessEffectScaleOption;

        renderState.brightness = Math.max(0.0F, gamma - darknessEffectBrightnessModifier);
        renderState.darknessEffectScale = this.calculateDarknessScale(player, darknessEffectBrightnessModifier, partialTicks) * darknessEffectScaleOption;
        renderState.nightVisionEffectIntensity = LightmapMath.nightVisionIntensity(player, partialTicks);

        int nightColor = (Integer) camera.attributeProbe().getValue(EnvironmentAttributes.NIGHT_VISION_COLOR, partialTicks);
        LightmapMath.setRgb24(this.lomka$nightVisionColor, nightColor);
        renderState.nightVisionColor = this.lomka$nightVisionColor;

        //? if >=26.2 {
        /*renderState.bossOverlayWorldDarkening = this.renderer.bossOverlayWorldDarkening(partialTicks);
        *///?} else {
        renderState.bossOverlayWorldDarkening = this.renderer.getBossOverlayWorldDarkening(partialTicks);
        //?}

        profiler.pop();
        this.needsUpdate = false;
        ci.cancel();
    }

    @Shadow
    private float calculateDarknessScale(LivingEntity livingEntity, float f, float f1) {
        throw new AssertionError();
    }
}
