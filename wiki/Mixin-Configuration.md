# Mixin Configuration

This page documents every optimization patch Lomka applies to **Minecraft 1.16.5 - 26.3**, and how to
toggle them for the next Minecraft launch via `config/lomka-mixins.properties`.

For the legacy Forge builds (1.7.10 - 1.12.2) see
[Mixin Configuration (legacy)](https://github.com/Starlevka/Lomka/wiki/Mixin-Configuration-Legacy).

## How it works

The config file is created on first launch with a short notice and no entries. Every line
you add controls a patch or its required dependency group:

```properties
# fully qualified mixin name=true|false
net.minecraft.core.MixinCursor3D=false
```

Rules:

- **Missing keys always mean enabled.** You only need entries for patches you want to
  turn OFF. New mixins added by an update work automatically without editing the file.
- Key names are flexible: the fully qualified mixin name, the name without the
  `lomka.starl.mixins.` prefix, or just the simple class name (`MixinCursor3D`) all
  resolve to the same patch.
- Only `true` / `1` enable. Anything else (including typos like `flase`) disables the
  patch; non-boolean garbage is reported in the log.
- Keys that do not exist in your installed build are ignored and reported as unknown.
- Disabled patches are summarized at startup (a warning, like the unknown-key report):
  `[Lomka/MixinConfig] Disabled 1 mixin(s): MixinCursor3D`
- Deleting the file restores the all-enabled default on next launch.

**Warning:** disabling patches reduces performance and may change behavior.


### Compatibility with other mods

Some Lomka patches replace a whole vanilla method. When another mod patches the *same*
method with an injection anchored to an instruction inside it, our replacement takes that
anchor away and the other mod's mixin fails to apply - which is a launch crash for mods
that declare their mixins as required, not a warning.

There is no way for a mod to switch another mod's mixin off, so Lomka steps aside
instead. When a competing mod owns the same anchor, that patch is skipped for the launch
and reported in the log:

```
[Lomka/MixinConfig] Skipping net.minecraft.client.model.MixinModel - Polydium MixinModelPoseReset owns the same mixin anchor and our overwrite would break it
```

Currently arbitrated:

| Lomka patch | Competing mod |
|---|---|
| `net.minecraft.client.model.MixinModel` | Polydium |
| `net.minecraft.client.renderer.MixinDynamicUniformStorage` | Polydium |
| `com.mojang.renderpearl.backend.opengl.MixinFrameBufferCache` (+ its `MixinCacheKey` dependency) | ZakoOpt |

The detection needs no configuration: Lomka looks for the competing mod's mixin class on
the classpath and for its mixin config in the Mixin environment. A patch that a competing
mod merely re-implements in a *different* method is not affected - the list above only
contains patches that overwrite a method somebody else also patches.

The in-game editor still lists these patches, because they are active whenever the
competing mod is not installed. Turning one off by hand has no additional effect while
the competing mod is present.


### In-game editor

Open **Mods → Lomka → Configure** through **Mod Menu** on Fabric/Ornithe, or the built-in
Forge/NeoForge mod list. Mod Menu is optional; the properties file also works without it.
No additional configuration-screen library is required.

The scrolling list groups patches by what they do, not by the vanilla package they live in, and each
area has its own heading in this page under **Patch areas**. Eleven areas are used, in this order:

| Area | Covers |
|---|---|
| Audio | sound playback, streaming, listener orientation |
| Rendering | GPU pipeline, shaders, uniforms, framebuffers, lightmaps, textures, chunk build queue |
| Models and meshes | vertex formats, mesh buffers, pose stack, model baking |
| Entities and camera | per-entity and per-frame draws, animations, held items, camera |
| World and chunks | chunk storage, lighting, collision shapes, coordinates |
| Network | packet buffers, compression, tags, chunk packets |
| Data and NBT | NBT bulk reads, identifiers, holder-set codecs, id maps |
| Resource packs | pack indexing, filtering, resource reloads |
| Math | `Mth`, colors, collections, general utilities |
| Game loop and threads | tick loop, input, task scheduling, worldgen RNG |
| Other | anything a future version adds that is not listed above |

Within an area, patches are sorted by their displayed label. A patch that no area lists is shown
under **Other** rather than being hidden, so new patches always stay reachable.

Each row carries a green **on** or red **off** toggle immediately to the left of the patch name.
The toggle sits next to the name instead of on a far-right column so it reads as belonging to the
row it toggles, and the area headings are aligned to the same edge as the names. Hover the toggle
for a short explanation in the selected language
(English/Russian shipped). Descriptions use `lomka.config.mixin.<full mixin key>.description` in
the standard language files, so resource packs can translate or override them; area headings use
`lomka.config.<area id>`. **Defaults** resets
the patches available in this build; **Done** or Escape saves and returns to the mod list.
Changes require a full Minecraft restart; resource reloads and world changes do not reapply mixins.
The restart reminder compares edited values with the startup snapshot, including after reopening
the menu. A failed save keeps the screen open and logs the error; **Discard** leaves without saving.
Unknown keys are preserved. Simply visiting the menu does not rewrite the file.

On a dedicated server, edit the same properties file; the plugin does not load GUI classes.

### Patches that have to be toggled as a group

`LomkaMixinPlugin` resolves these dependent patches as one option. Disabling any packaged member
disables the whole group. The menu shows one switch per group and keeps service accessors hidden.
Overrides for members absent from the current build do not disable the available patch.

| Patch | Requires | Failure if only the first is enabled |
|---|---|---|
| `net.minecraft.client.animation.MixinKeyframeAnimation` | `net.minecraft.client.animation.MixinEntry` | `ClassCastException` when applying an animation |
| `com.mojang.renderpearl.backend.opengl.MixinFrameBufferCache` | `com.mojang.renderpearl.backend.opengl.MixinCacheKey` | `ClassCastException` on any framebuffer cache lookup (26.2+) |
| `net.minecraft.world.level.block.state.MixinBlockStateBase` | `accessor.InvokerBlockBehaviour` | `ClassCastException` on the collision-shape fallback |
| `net.minecraft.client.renderer.texture.MixinTextureAtlas` | `accessor.AbstractTextureAccessor` | `ClassCastException` on the texture read (1.21.6 - 1.21.10 only) |
| `net.minecraft.client.renderer.texture.MixinTextureAtlasMip` | `net.minecraft.client.renderer.texture.MixinSpriteContents` | `ClassCastException` after an atlas upload |

`MixinHeightmap` is the counter-example that works: it probes `IPalettedContainer` with an
`instanceof` and keeps a correct vanilla fallback, so the dependency there is optional.

`accessor.*` entries are internal access bridges. The menu controls required bridges together
with their optimization. The chunk compile queue uses AW/AT access to the task cancellation flag
and no longer needs an invoker mixin.

## Versions

Supported game versions: **1.16.5 · 1.18.2 · 1.19.2 · 1.20-1.20.1 · 1.21-1.21.1 · 1.21.4 · 1.21.6-1.21.8 · 1.21.9-1.21.10 · 1.21.11 · 26.1-26.1.2 · 26.2 · 26.3**

In the tables below, **Versions** shows which builds contain the patch: `all` means
every supported version, `1.21.6+` means that version and newer, and ranges like
`1.21.6-1.21.11` are inclusive over the supported list above. A key outside your game
version simply does not exist in your jar — the config loader ignores it with an
`unknown key` log line. Nothing breaks.

**1.16.5** (Fabric only) and **1.18.2** (Fabric + Forge) carry a reduced patch set - **23** and **28**
patches. What they ship, in full:

- **1.16.5** — 23 patches. Client: `MixinChannel`, `MixinKey`, `MixinSoundEngine`,
  `MixinMaterial`, `MixinMinecraft`, `MixinRenderTarget`. Common: `MixinMth`, `MixinARGB`,
  `MixinUtil`, `MixinBlockPos`, `MixinCursor3D`, `MixinVec3i`, `MixinSectionPos`,
  `MixinIntArrayTag`, `MixinLongArrayTag`, `MixinCompressionEncoder`,
  `MixinHeightmap`, `MixinLayerLightSectionStorage`, `MixinBitSetDiscreteVoxelShape`,
  `MixinDiscreteVoxelShape`, `MixinVoxelShape`, `MixinAABB`, `MixinChunkStatus`.
- **1.18.2** — the 1.16.5 set plus `MixinAutoStorageIndexBuffer`, `MixinDirection`,
  `MixinBlockStateBase`, `accessor.InvokerBlockBehaviour` and `MixinPalettedContainer` (28 total).

## Shared helpers

Non-mixin code lives in three places:

- `lomka.starl.utils` — six shared helpers outside mixins (they live outside the mixin
  package on purpose: a class inside a configured mixin package cannot be loaded by the
  loader). The former pure-math/LUT classes (MthCalcs, ColorCalcs, WorldCalcs, VertexMaths,
  ColorsCache, ClockWiseCache) were inlined directly into the mixins that used them back in 0.5.x.
  - `cache/UniformPaletteCache` — immutable `(Data, value)` holder behind `MixinPalettedContainer`'s uniform fast path
  - `constants/DirectionTables` — flat clockwise/counter-clockwise `Direction` LUTs, read by `MixinDirection`
  - `constants/DirectionRotations` — private quaternion templates for `MixinDirection`; fresh results, with live-constant fallback before JOML (1.18.2+)
  - `math/AxisPoseRotate` — PoseStack scratch math for `MixinPoseStack` / `MixinPose`
  - `math/BlockStepSweep` — the DDA block sweep behind `MixinBlockGetter`
  - `pack/ResourceEntry` — resolved pack entry (source, byte supplier, fallback index) for `MixinFallbackResourceManager`
- `lomka.starl.duck` — bridge interfaces implemented by one patch so another can
  call into the vanilla class without an accessor:
  - `IBitSetDiscreteVoxelShape` (`lomka$storage` / `lomka$index` / `lomka$setBounds`) — implemented and consumed by `MixinBitSetDiscreteVoxelShape`
  - `IDiscreteVoxelShape` (`lomka$boxes`) — the cached box decomposition by `MixinDiscreteVoxelShape`, replayed by `MixinVoxelShape`
  - `IFrameBufferCacheKey` (`lomka$reset`) — implemented by `MixinCacheKey`, consumed by `MixinFrameBufferCache` for the zero-alloc probe key

  - `IHeightmap` (`lomka$setHeightAt`) — implemented and consumed by `MixinHeightmap` (`primeHeightmaps`)
  - `IKeyframeAnimationEntry` (`lomka$apply` with caller scratch vector) — implemented by `MixinEntry`, consumed by `MixinKeyframeAnimation`
  - `IPalettedContainer` (`lomka$uniformValue`) — implemented by `MixinPalettedContainer`, consumed by `MixinHeightmap` for the uniform-section check
  - `ISpriteContents` (`lomka$releaseUnusedMipLevels`) — implemented by `MixinSpriteContents`, consumed by `MixinTextureAtlasMip`
- `lomka.starl.config.LomkaMixinPlugin` — the `plugin` from `lomka.mixins.json5`; reads
  `config/lomka-mixins.properties` and answers `shouldApplyMixin` (never imports Minecraft classes).
  It also sets `joml.fastmath`, `joml.sinLookup` and `joml.sinLookup.bits=11` before JOML
  initializes, unless you set them yourself with `-D`.

## Patch areas

The sections below list every patch. The menu groups them into the eleven areas described under
[In-game editor](#in-game-editor); each area heading below names the area a section appears under,
so the page and the screen can be read together.

- **Audio** → [Audio mixins](#audio-mixins)
- **Rendering** → [Blaze3D mixins](#blaze3d-mixins), [Client rendering and logic mixins](#client-rendering-and-logic-mixins)
- **Models and meshes** → [Models mixins](#models-mixins)
- **Entities and camera** → [Entities and camera mixins](#entities-and-camera-mixins)
- **World and chunks** → [World logic mixins](#world-logic-mixins)
- **Network** → [Network mixins](#network-mixins), [Network tags](#network-tags)
- **Data and NBT** → [Resource identifiers and codecs](#resource-identifiers-and-codecs), [Data mixins](#data-mixins)
- **Resource packs** → [Resource packs mixins](#resource-packs-mixins)
- **Math** → [Utils mixins](#utils-mixins)
- **Game loop and threads** → [Game loop and threads mixins](#game-loop-and-threads-mixins)
- [Accessor mixins](#accessor-mixins) are hidden from the menu: each is a service bridge another
  patch depends on, toggled together with it.
- [Removed mixins](#removed-mixins) are documented so they are not re-added.

The wiki keeps a few finer sections than the menu, because the menu groups by what a player
would switch off and this page documents the patch itself. Where a section belongs to an area,
the section says so and lists which menu row it appears under.

## Audio mixins

Shown under **Audio** in the menu.

| Key | Description | Versions |
|---|---|---|
| `com.mojang.blaze3d.audio.MixinChannel` | Passes sound positions as primitives instead of allocating `float[3]` | all |
| `com.mojang.blaze3d.audio.MixinListener` | Reuses cached orientation buffers for listener updates | 1.21+ |
| `net.minecraft.client.sounds.MixinJOrbisAudioStream` | Reuses the two ogg decode output containers (`float[1][][]`, `int[channels]`) instead of allocating them per decoded chunk | 1.21+ |
| `net.minecraft.client.sounds.MixinChunkedSampleByteBuf` | One growing native direct buffer instead of per-chunk reallocations during audio streaming | 1.21+ |
| `net.minecraft.client.sounds.MixinSoundEngine` | Serves an already acquired channel handle from a small pool so playing a sound no longer waits for the sound thread | all |

## Blaze3D mixins

The `com.mojang.blaze3d.*` and `com.mojang.renderpearl.*` patches. In the menu they split by
function: the pipeline and buffer work sits under **Rendering**, the vertex and pose work under
**Models and meshes**.

| Key | Description | Versions |
|---|---|---|
| `com.mojang.blaze3d.buffers.MixinGpuBuffer` | Caches the full-buffer slice instead of allocating one per `slice()` call | 1.21.6-26.1 |
| `com.mojang.blaze3d.buffers.MixinStd140Builder` | Bitwise std140 alignment (power-of-two fast path) instead of a division chain, when writing uniform blocks | 1.21.6+ |
| `com.mojang.blaze3d.buffers.MixinStd140SizeCalculator` | The same alignment shortcut for the size-calculating half of the uniform builder | 1.21.6+ |
| `com.mojang.blaze3d.opengl.MixinGlProgram` | Replaces the per-draw uniform-name map with a fastutil open-addressing map | 1.21-26.2 |
| `com.mojang.renderpearl.backend.opengl.MixinFrameBufferCache` | Reuses a probe CacheKey + exact-length `int[]` to resolve FBO hits with zero allocation | 26.2+ |
| `com.mojang.renderpearl.backend.opengl.MixinCacheKey` | Duck for in-place probe key reset (`lomka$reset`) | 26.2+ |
| `com.mojang.blaze3d.pipeline.MixinRenderTarget` | Hardware `glBlitFramebuffer(NEAREST)` present instead of the blit-shader fullscreen quad; zero allocations, no mid-frame program switch | <1.21.4 |
| `com.mojang.blaze3d.platform.MixinLighting` | Caches one UBO slice per light entry and skips the redundant GPU upload when the light level did not change | 1.21.6+ |
| `com.mojang.blaze3d.platform.MixinTextureUtil` | Uses propagated colors as BFS visitation markers in `solidify`, removing the distance array while preserving pixel results and tie order during cutout texture preparation | 1.21.11-26.3 |
| `com.mojang.blaze3d.platform.MixinKey` | Computes the two-element `Objects.hash` result directly, without the temporary `Object[]` and the boxed key code, for keybinding lookups | all |
| `com.mojang.blaze3d.systems.MixinAutoStorageIndexBuffer` | Grows the shared index buffer x4 with a 16k-index warm start; fewer mid-frame stalls | 1.18.2+ |
| `com.mojang.blaze3d.vertex.MixinPoseStack` | Sparse X/Y/Z quaternion rotate via `math/AxisPoseRotate` instead of a full matrix multiply; on 1.19.2 (Mojang math) per-stack scratch matrices instead of per-call allocations | 1.19.2-26.2 |
| `com.mojang.blaze3d.vertex.MixinPose` | Thread-local scratch matrix reuse in `mulPose` for orthonormal poses (display entities) | 1.21-1.21.11 |
| `com.mojang.blaze3d.vertex.MixinBufferBuilder` | Wider per-vertex stores while feeding vertices (BSWAP/ROR color packing, `memPutInt` color, `memPutLong` UV) | 1.21+ |
| `com.mojang.blaze3d.vertex.MixinByteBufferBuilder` | Inlined `reserve` fast path and 8 MB growth steps for mesh building buffers (low priority, stays compatible with VulkanMod) | 1.21+ |
| `com.mojang.blaze3d.vertex.MixinVertexConsumer` | Scalar transcription of the JOML pose transforms (no temporary vectors); on 1.21.11+, bulk quad writes hoist matrix loads out of the four-vertex loop | 1.21+ |
| `com.mojang.blaze3d.vertex.MixinVertexFormat` | Caches `hashCode` once per instance instead of recomputing the element-mask/offset hash | 1.21-26.1 |
| `com.mojang.blaze3d.vertex.MixinMeshData` | Decodes quad centroids straight from the native vertex buffer, skipping the `CompactVectorArray` allocation in `unpackQuadCentroids`; non-direct buffers and unusual vertex layouts keep vanilla | 1.21.9-26.1 |
| `com.mojang.blaze3d.vertex.MixinMultiple` | Direct indexed loops for multi-consumer fan-out instead of per-vertex lambdas | 1.19.2-26.1 |
| `com.mojang.blaze3d.vertex.MixinVertexFormatElement` | Direct `switch` for vertex attribute buffer state instead of the per-usage lambda dispatch | 1.19.2-1.20.1 |
| `com.mojang.blaze3d.vertex.MixinUberGpuBuffer` | Walks staged allocations with fastutil's reuse-mode iterator, so the per-entry object is recycled instead of allocated per iteration | 26.2+ |

## Removed mixins

No menu area covers these; they are listed so they are not re-added by mistake.

| Key | Status |
|---|---|
| `net.minecraft.client.gui.MixinFont`, `MixinGlyphSource`, `MixinFontSet`, `MixinSource` | Removed 0.7.1 with the `IGlyphSource` duck behind them. They memoised the glyph advance lookup, which HotSpot's escape analysis already handles for free, and measured no benefit in game |

## Models mixins

Vertex formats, mesh buffers, the pose stack and model baking. In the menu these sit under
**Models and meshes**.

| Key | Description | Versions |
|---|---|---|
| `net.minecraft.client.resources.model.MixinBuilder` | Array buckets instead of Guava `ArrayListMultimap` during block model baking, plus a bulk `addAll` transfer on 26.1+ | 1.21.6+ |
| `net.minecraft.client.resources.model.MixinMaterial` | Caches the material hash instead of allocating an `Object[]` per sprite lookup | 1.16.5-1.21.11 |
| `com.mojang.math.MixinTransformation` | Destination inversion on the older model UV-lock path | 1.20.1-1.21.4 |
| `com.mojang.math.MixinQuadrant` | Precomputed flat XY/XYZ rotation tables during model preparation; preserves vanilla vertex-index rotation | 1.21.11+ |
| `net.minecraft.client.renderer.block.model.MixinFaceBakery` | Chooses baked face directions by finite component comparisons; preserves each version's normalization, Y/Z/X ties and UP fallback below 1.21.11 / null on 1.21.11+ | 1.16.5+ |
| `net.minecraft.client.model.MixinModel` | Resets the model parts by index instead of through an iterator, so no iterator is allocated per entity per frame | 1.21.4+ |
| `net.minecraft.client.model.geom.MixinModelPart` | Thread-local scratch matrices for the Euler → matrix → Euler round trip in `rotateBy` (end crystals, player capes) | 1.21.4+ |
| `net.minecraft.client.renderer.block.model.multipart.MixinMultiPartModel` | Wraps only the iterator operation: known Guava immutable lists use indexing, other lists keep their iterator; original selection, seed and NeoForge context remain intact | 1.21.6+ |

## Entities and camera mixins

Patches that run per entity, per frame or per hand rather than per GPU resource. In the menu
these sit under **Entities and camera**, separate from the pipeline work above.

| Key | Description | Versions |
|---|---|---|
| `net.minecraft.client.MixinCamera` | Frame-scoped near-plane/fluid caches and reused corner buffers, no `NearPlane`/`Vec3`/iterator allocation per frame | 1.19.2-1.21.11 |
| `net.minecraft.client.animation.MixinKeyframeAnimation` | Reuses one scratch `Vector3f` per animation instead of one per `apply()` call (24 B/frame, measured), walks entries by index, and skips zero-scale clips; the search stays vanilla | 1.21.6+ |
| `net.minecraft.client.animation.MixinEntry` | Bridge to the private `Entry` record through the `IKeyframeAnimationEntry` duck, so `MixinKeyframeAnimation` can hand it its own scratch vector | 1.21.6+ |
| `net.minecraft.client.renderer.MixinGameRenderer` | Reuses the camera render-state quaternion instead of allocating one per frame | 1.21.9-1.21.11 |
| `net.minecraft.client.renderer.MixinItemInHandRenderer` | Reuses one render state per hand slot instead of allocating one or two every frame | 1.21.11-26.2 |
| `net.minecraft.client.renderer.entity.MixinDisplayRenderer` | Thread-local scratch quaternion for the billboarding math, one allocation saved per display entity per frame | 1.20+ |

## Client rendering and logic mixins

GPU pipeline, shaders, uniforms, framebuffers, lightmaps, textures and the chunk build queue.

| Key | Description | Versions |
|---|---|---|
| `net.minecraft.client.renderer.MixinDynamicUniformStorage` | Caches the ring-buffer getter and dedupes immutable `GpuBufferSlice` records for per-draw uniform writes | 1.21.6-26.2 |
| `net.minecraft.client.renderer.MixinDynamicGpuDataStorageMapped` | `renderpearl` successor: same caching for `DynamicGpuData` + `MappableRingBuffer` | 26.3 |
| `net.minecraft.client.renderer.MixinGameRenderer` | Reuses the camera render-state quaternion instead of allocating one per frame | 1.21.9-1.21.11 |
| `net.minecraft.client.renderer.MixinRenderTypes` | Direct texture-keyed caches for the outline path of `entityCutoutNoCull`/`entityTranslucent` instead of the `Pair`-keyed memoized lookup per entity per frame (idea: ZakoOpt) | 1.19.2+ |
| `net.minecraft.client.renderer.MixinItemInHandRenderer` | Reuses one render state per hand slot instead of allocating one or two every frame | 1.21.11-26.2 |
| `net.minecraft.client.renderer.MixinLightmap` | Direct absolute-offset UBO writes for the lightmap update, no intermediate objects | 26.1+ |
| `net.minecraft.client.color.block.MixinBlockTintCache` | Caches resolved vanilla CacheData layers in a bounded per-thread helper; retains original maps, locks, eviction and invalidation | 1.18.2+ |
| `net.minecraft.client.renderer.MixinLightmapRenderStateExtractor` | Short-circuits the vanilla extractor with cached tint vectors, so the lightmap refresh allocates no objects per update | 26.1+ |
| `net.minecraft.client.renderer.MixinLightTexture` | Lightmap update without vanilla's per-column allocations: baked straight into the shared texture on the older path, into the UBO render pass on 1.21.6+ | 1.20.1-1.21 · 1.21.6-1.21.11 |
| `net.minecraft.client.renderer.texture.MixinTextureAtlas` | Indexed animation-frame ticking instead of the per-frame iterator; on 1.21.11+ a batched render-pass upload with a cached GPU device, and no pass created on idle frames | 1.21.6+ |
| `net.minecraft.client.renderer.texture.MixinSpriteContents` | Releases generated sprite mip levels above level 0 after the atlas upload, so they are not kept alive forever | 1.20+ |
| `net.minecraft.client.renderer.texture.MixinTextureAtlasMip` | Triggers that mip release once per atlas upload; the hook point is shared with Sodium and Iris on purpose | 1.20+ |
| `net.minecraft.client.renderer.chunk.MixinCompileTaskDynamicQueue` | Overwrites `poll` to select the nearest live task using current camera distances and compact cancelled entries in one indexed pass, preserving task order and vanilla quota transitions | 1.21.4+ |

## World logic mixins

Chunk storage, lighting, collision shapes, coordinate classes and entity sweeps. Shown under
**World and chunks** in the menu.

| Key | Description | Versions |
|---|---|---|
| `net.minecraft.core.MixinCursor3D` | Incremental voxel stepping instead of div/mod in AABB scans | all |
| `net.minecraft.core.MixinDirect` | Linear scan for holder sets of 8 or fewer elements instead of building a `Set` | 1.19.2+ |
| `net.minecraft.core.MixinSectionPos` | Fast packed section offsets, single-section fast path in `aroundAndAtBlockPos`, and a stream whose `forEachRemaining` steps `Cursor3D` directly | all |
| `net.minecraft.core.MixinVec3i` | `get(Axis)` via a switch instead of `Axis#choose` dispatch, int-exact `distManhattan` (no float round trip), and phi-mix `hashCode` (ZZZank's EfficientHashing) | all |
| `net.minecraft.core.MixinDirection` | Axis rotations via flat tables; fresh copies of fixed quaternion rotations, preserving mutable constants before JOML; avoids an intermediate array in `allShuffled` (1.19.2+) | 1.18.2+ |
| `net.minecraft.core.MixinBlockPos` | Incremental stepped counters and one reused cursor in `betweenClosed` instead of div/mod plus a fresh `BlockPos` per block; byte-identical X→Y→Z order | all |
| `net.minecraft.world.level.MixinBlockGetter` | Entity block sweep with one reused cursor and no `Optional<Vec3>` box clip; runs on every entity move | 1.21.9+ |
| `net.minecraft.world.level.block.state.MixinBlockStateBase` | Returns the vanilla cached collision shape only for the exact empty context and fluid-free states; other contexts retain block dispatch | 1.18.2+ |
| `net.minecraft.world.level.chunk.status.MixinChunkStatus` | Copies a private status-chain template, returning an independent mutable list to every caller | 1.16.5+ |
| `net.minecraft.world.level.chunk.MixinPalettedContainer` | Uniform-section fast path through one volatile-published `(Data, value)` holder, skipping the palette dispatch and bit arithmetic; also answers the `IPalettedContainer` probe used by `MixinHeightmap` | 1.18.2+ |
| `net.minecraft.world.level.levelgen.MixinHeightmap` | Chunk priming without the per-Y `ChunkAccess#getBlockState` walk and per-column scratch state: flat arrays, active-type bitmask, section-local scans and one predicate test per uniform section | all |
| `net.minecraft.world.phys.shapes.MixinBitSetDiscreteVoxelShape` | Reusable capture arrays in shape merge loops, and contiguous bit runs written with one bulk `BitSet.set(from, to)` (only for a stock `BitSet` — see the note below) | all |
| `net.minecraft.world.phys.shapes.MixinDiscreteVoxelShape` | Memoizes the greedy box decomposition as cell indices, computed once per shape through vanilla's own `IntLineConsumer` | all |
| `net.minecraft.world.phys.shapes.MixinVoxelShape` | Replays that cached decomposition in `forAllBoxes` instead of re-decomposing, and caches the `toAabbs` list so raycasts and collision queries stop allocating per call | all |
| `net.minecraft.world.phys.MixinAABB` | Allocation-free `clip` paths: no `double[1]` box, no `getDirection` indirection, no per-iteration `AABB.move` in the `Iterable` variant | all |
| `net.minecraft.world.phys.MixinVec3` | Reciprocal-multiply `normalize` (one division + three multiplications instead of three divisions, near-zero guard preserved) | 1.21.4+ |
| `net.minecraft.world.level.lighting.MixinLayerLightSectionStorage` | One reusable `LongConsumer` instead of a per-block capturing lambda allocation | all |
| `net.minecraft.util.thread.MixinBlockableEventLoop` | Folds the `IS_RUNNING_IN_IDE` guard of `doRunTask` to a constant, so Tracy stops opening a profiler zone per executed task | 1.21.4+ |

## Network mixins

Shown under **Network** in the menu.

| Key | Description | Versions |
|---|---|---|
| `net.minecraft.network.MixinFriendlyByteBuf` | Indexed list writes and sparse EnumSet bit packing/unpacking without `BitSet` temporaries, plus a pre-sized id list | 1.19.2+ |
| `net.minecraft.network.MixinCompressionEncoder` | Reuses the input buffer between packet compressions, shrinking it again past 64 KB so one huge packet cannot pin memory | all |
| `net.minecraft.network.MixinCompressionDecoder` | Hands the inflater Netty's cached internal NIO buffer view instead of allocating a fresh `ByteBuffer` per compressed packet | 1.21+ |
| `net.minecraft.network.MixinLpVec3` | Skips normalization divisions at scale one while keeping quantization and the original byte-write sequence | 1.21.9+ |
| `net.minecraft.network.protocol.game.MixinVecDeltaCodec` | Zero-delta fast path returning `Vec3.ZERO` instead of subtract + allocation (CoO port, `priority = 999` defers to CoO) | 1.19.2+ |
| `net.minecraft.network.protocol.game.MixinClientboundLevelChunkPacketData` | Uses an EnumMap collector for outgoing heightmap snapshots; retains filtering and array copies, and skips the optional call-site patch if another mod replaces it | 1.21.6+ |

## Network tags

| Key | Description | Versions |
|---|---|---|
| `net.minecraft.tags.MixinNetworkPayload` | Direct overwrite resolving received numeric tag IDs through a primitive iterator and a pre-sized list. Keeps unknown-ID filtering, order, duplicates and immutable results; packet formats are unchanged | 1.21.4+ |

The optimization runs when the client resolves received tags. It works with an
unmodified server and does not require installing Lomka on both sides.

## Resource identifiers and codecs

Shown under **Data and NBT** in the menu.

| Key | Description | Versions |
|---|---|---|
| `net.minecraft.resources.MixinResourceId` | Lazily caches the joined identifier string; retains it while the identifier is live. Adapted from C2ME by ishland; priority 999 defers to its overwrite. The mixin keeps a neutral name, because the patched class was renamed in 1.21.11 and a version dependent name would no longer match the file name | 1.16.5+ |
| `net.minecraft.resources.MixinHolderSetCodec` | Direct overwrite caching the raw list codec and pre-sizing the intermediate direct-holder list for decoding without a registry; preserves errors, reference rejection and the immutable result copy. The target branch was removed in 26.3 | 1.18.2-26.2 |

## Resource packs mixins

Shown under **Resource packs** in the menu. These run on the client when resources reload and
on a dedicated server while it loads data.

| Key | Description | Versions |
|---|---|---|
| `net.minecraft.server.packs.resources.MixinFallbackResourceManager` | Builds a base-to-metadata index after pack filtering and skips accumulated-stack traversal for packs without a filter | 1.20+ |
| `net.minecraft.locale.MixinLanguage` | Skips regex processing for translation strings without a percent sign, reducing temporary allocations. Keeps JSON parsing, formatting and the final dictionary; NeoForge component translations retain their separate callback | 1.16.5+ |
| `net.minecraft.server.packs.MixinFilePackResources` | Builds ZIP entry paths by concatenation; retains ZIP lookup, overlay prefixes and namespace/index handling | 1.20+ |
| `net.minecraft.server.packs.resources.MixinResourceFilterSection` | Checks namespace/path rules with indexed short-circuit loops, preserving regex predicates and rule order | 1.20+ |
| `net.minecraft.util.MixinResourcePattern` | Uses string searches for unflagged literal/prefix filters; preserves original predicates for other regex syntax and custom implementations. Handles the private nested pattern in 1.19.2. No matcher cache | 1.19.2+ |
| `net.minecraft.server.packs.resources.MixinMultiPackResourceManager` | Returns the single namespace manager's map directly instead of copying it into a `TreeMap` | 1.19.2+ |
| `net.minecraft.server.packs.MixinVanillaPackResources` | One path resolve per pack root instead of one per segment, cached empty `LinkOption[]`, and cached parsed `pack.mcmeta` metadata | 1.20-26.2 |

## Data mixins

Search indexes, NBT bulk reads, registry id maps and weighted lists. In the menu these sit under **Data and NBT**,
next to the identifier and codec work above.

| Key | Description | Versions |
|---|---|---|
| `net.minecraft.client.searchtree.MixinSuffixArrayGenerate` | Builds with packed rank pairs, retaining suffix order, then trims unused capacity from the four numerical lists. The object list is preserved. | 1.16.5+ |
| `net.minecraft.client.searchtree.MixinSuffixArrayPack` | Uses compact character and word lists; offsets start as unsigned bytes and widen to chars or ints without truncation. | 1.16.5+ |
| `net.minecraft.nbt.MixinIntArrayTag` | Bulk array reads on `DataInputStream` (server-side world/player/structure data from disk); vanilla loop for buffer-backed and network inputs | all |
| `net.minecraft.nbt.MixinLongArrayTag` | Bulk array reads on `DataInputStream` (server-side chunk heightmaps, player and structure data from disk); vanilla loop for buffer-backed and network inputs | all |
| `net.minecraft.nbt.MixinStringTagVisitorKeys` | Checks unquoted SNBT keys without regex matchers; retains each version's grammar and reserved-word quoting | 1.18.2+ |
| `net.minecraft.nbt.MixinStringTagVisitorStrings` | Escapes SNBT string values directly into the original visitor buffer using vanilla quoting | 1.21.6+ |
| `net.minecraft.core.MixinDirect` | Linear scan for holder sets of 8 or fewer elements instead of building a `Set` | 1.19.2+ |
| `net.minecraft.util.MixinByIdMap` | Leaner sparse/continuous id maps (no wrapper lambda, no per-lookup null check, power-of-two wrap) | 1.20+ |
| `net.minecraft.util.random.MixinCompact` | Binary search over cumulative weights instead of `Compact`'s O(n) weight-subtraction scan; 1.3x at 32 entries, 1.9x at 64, 3.2x at 128+ | 1.21.11+ |

## Game loop and threads mixins

The tick loop, input lookups, the task scheduler and worldgen RNG. In the menu these sit under
**Game loop and threads**; `MixinLegacyRandomSource` is registered in the common `mixins` key, so
it also runs on a dedicated server.

| Key | Description | Versions |
|---|---|---|
| `net.minecraft.client.MixinMinecraft` | Removes `Thread.yield()` from the tick loop | 1.16.5-1.21.11 |
| `com.mojang.blaze3d.platform.MixinKey` | Computes the two-element `Objects.hash` result directly, without the temporary `Object[]` and the boxed key code, for keybinding lookups | all |
| `net.minecraft.util.thread.MixinBlockableEventLoop` | Folds the `IS_RUNNING_IN_IDE` guard of `doRunTask` to a constant, so Tracy stops opening a profiler zone per executed task | 1.21.4+ |
| `net.minecraft.world.level.levelgen.MixinLegacyRandomSource` | Plain-field LCG draw instead of a CAS per call; `setSeed` keeps the vanilla thread guard, so only the draw fast path changes. Concurrent misuse of `next` no longer throws. | 1.19.2+ |
| `net.minecraft.world.level.levelgen.MixinXoroshiroRandomSource` | Reseeds the live Xoroshiro generator in place instead of installing a fresh object on every `setFeatureSeed`/`setDecorationSeed`; the drawn sequence stays identical | 1.19.2+ |

## Utils mixins

Shown under **Math** in the menu, except `MixinLightCoordsUtil`, which is a world lighting patch
and appears under **World and chunks**.

| Key | Description | Versions |
|---|---|---|
| `net.minecraft.util.MixinLightCoordsUtil` | Quick exit for blocks that emit no smooth light, without the clamp/repack round trip | 26.1+ |
| `net.minecraft.util.MixinMth` | `numberOfLeadingZeros`-based `ceillog2`/`log2`/smallest-power-of-two, unsigned midpoint in `binarySearch`, exact degree and HSV helpers | all |
| `net.minecraft.util.MixinARGB` | Flat LUT lookup instead of float division in color helpers, exact reciprocal multiply in `alphaBlend`/`multiply`/`scaleRGB` instead of per-channel `/255`, bitwise color averaging | all |
| `net.minecraft.util.MixinUtil` | Zero-alloc `getEpochMillis`/`sanitizeName`, fastutil shuffle specializations, identity index lookups, single-step codepoint offsets and cached `allOf`/`anyOf` | all |
| `net.minecraft.util.MixinArrayListDeque` | Power-of-two deque indexing without modulo, direct O(1) head/tail ops | 1.21+ |

## Accessor mixins

| Key | Description | Versions |
|---|---|---|
| `accessor.InvokerBlockBehaviour` | Internal access bridge used by `MixinBlockStateBase` | 1.18.2+ |
| `accessor.AbstractTextureAccessor` | Reads the texture field `MixinTextureAtlas` inherits from `AbstractTexture` | 1.21.6-1.21.10 |
