# Changelog (Legacy)

Release notes for the legacy builds: Minecraft **1.7.10**, **1.8.9** and **1.12.2**, on **Forge**
and on **Ornithe**. The modern variants (1.16.5 - 26.4) are tracked in [CHANGELOG.md](CHANGELOG.md).

## [1.2.0] - 2027-01-02

### New

- Added `render.immediate.buffers` (`BufferBuilderM` `1.12.2` and `WorldRendererM` `1.8.9` on Forge; `BufferBuilderM` `1.8.9`/`1.12.2` on Ornithe) optimizing vertex color packing and multiplication (`putColorMultiplier`/`putColor`/`putColorRGBA`, `multiplyColor`/`setColor`) with cached host endianness and `reverseBytes`/`rotate` intrinsics.
- Added `math.fast_geom.Vec3dM` (`1.12.2`, Forge and Ornithe) comparing raw IEEE-754 bits in `equals()` with exact `NaN` fallback.
- Added `thirdparty.vmp` (`MinecraftM`, all Forge and Ornithe variants) replacing LWJGL2 `Sys.getTime()` JNI calls with `System.nanoTime() / 1_000_000L`.
- Added `world.entity.ai` (`EntityAITasksM` on all Forge variants; `GoalSelectorM` and `GoalSelectorEntryA` on Ornithe `1.8.9`/`1.12.2`) backed by `FastTaskSet` to eliminate per-tick AI task iterators.

### Performance & Compatibility

- Reworked `bugfix.world_remove.WorldM` (Forge and Ornithe) to use a stateless open-addressed `Object[]` table with single-pass compaction; auto-disabled on Ornithe when Sarcio is loaded (`LomkaMixinPlugin`).
- Expanded `MathHelperM` `wrapDegrees` / `wrapAngleTo180` fast path to `[-540, 540)` (Forge and Ornithe).
- Extracted shared `VisGraphFloodFill` (`VisGraphM` / `ChunkOcclusionGraphM`) and `ItemOverrideEval` (`ItemOverrideListM` / `ItemOverridesM`), and updated `AxisAlignedBBM`, `AxisAlignedBB_LegacyM`, `BoxM`, `NbtBulkReader`, and `menu.properties`.

### Bug fixes

- Fixed missing Mixin refmaps on Forge `1.7.10` and `1.8.9`: enabled `ext.lomkaRefmap = 'lomka.refmap.json'`, `ext.lomkaNoAnnotationProcessing = false`, `org.spongepowered:mixin:0.8.5:processor`, `lomka.refmap.json` packaging, and `mixins.srg` input to `reobf` / `reobfJar` (resolves `No refMap loaded` crashes).
- Fixed `MathHelperM` method names on Forge `1.7.10` and `1.8.9` (`roundUpToPowerOfTwo` / `calculateLogBaseTwo` via `//$ if >=1.12`).
- Fixed `WorldRendererM.putColorRGBA` visibility on Forge `1.8.9` (`private` -> `public` to match target).

### Removed

- Removed `EnumFacingM` / `EnumFacingTables` (Forge) and `DirectionM` / `DirectionTables` (Ornithe).

## [1.1.0] - 2026-12-28

### New

- Added `bugfix.region_cache` (`RegionFileCacheM` / `RegionIoM`), `bugfix.target_leak` (`MinecraftM`, `EntityRendererA` / `GameRendererA`, `RenderManagerM` / `EntityRenderDispatcherM`, `TileEntityRendererDispatcherM` / `BlockEntityRenderDispatcherM`), and `bugfix.world_remove` (`WorldM`).
- Added `render.entity_maps` (`RenderManagerM`, Forge), `render.model.overrides` (`ItemOverrideListM` / `ItemOverridesM`, `ItemOverrideA`, `1.12.2`), `render.model_maps` (`BlockModelShapesM` / `BlockModelShaperM`, `BlockStateIdM`, `1.8.9`/`1.12.2`), `resources.packs.zip` (`CustomResourcePackM`, Ornithe), and `math.fast_geom.DirectionM` (Ornithe).

### Bug fixes

- Updated `FaceBakeryM.getFacingFromVertexData` (Forge) to derive vertex stride from `data.length / 4` for OptiFine's extended shader vertex formats.
- Caught `IOException` unconditionally around `eldest.close()` in `RegionFileCacheM` so Forge `1.7.10` compiles cleanly.
- Marked `bugfix/target_leak/` as client-only in `gradle/preprocess.gradle`.
- Updated in-game `menu.properties` entries for the new legacy and Ornithe feature keys.

## [1.0.0] - 2026-12-14

### New

- Added an in-game optimization menu with English descriptions, default reset and a restart reminder. Open it through the Forge mod list or Mod Menu on Ornithe.
- The menu lists only patches available in the installed build and follows the packaged mixin order, with client patches before common patches.

### Performance

- Replaced `BiomeColorHelper` / `BiomeColors` 3x3 grass, foliage, and water tint box-iterator chains with direct coordinate stepping over a single stack-local mutable position (`BiomeColorHelperM` / `BiomeColorsM`, Forge and Ornithe, 1.8.9 and 1.12.2). **NEW**
- Replaced Guava `AbstractIterator` state machines and bound-endpoint allocations in `BlockPos` region iteration (`getAllInBox*` / `iterateRegion*`) with direct `Iterator` implementations (`BlockPosM`, Forge and Ornithe, 1.8.9 and 1.12.2). **NEW**
- Compacted per-entity scoreboard tag storage (`tags` / `commandTags`) with `ObjectArraySet` sharing an empty backing array, and short-circuited empty recursive passenger queries (`EntityM`, Forge and Ornithe, 1.12.2). **NEW**
- Added walk-node pathfinding allocation reductions (`WalkNodeProcessorM` / `WalkNodeEvaluatorM`, Forge and Ornithe, 1.12.2) reusing mutable block coordinates for neighbor expansion, downward checks, and node-type queries. **NEW**
- Added compact ID-map hashing and sizing (`IntIdentityHashBiMapM` / `CrudeIncrementalIntIdentityHashMapM`, Forge and Ornithe, 1.12.2) using 32-bit unsigned Lemire multiply-shift hashing, hoisted probing, and in-place table growth. **NEW**
- Added primitive `int[4096]` BFS queue and 6-bit direction bitmask chunk visibility flood-fill (`VisGraphM` / `ChunkOcclusionGraphM`, Forge 1.12.2, Ornithe 1.8.9 and 1.12.2). **NEW**
- Added `O(1)` leading-zero `getVarIntSize` table and single-byte `readVarLong` fast path (`PacketBufferM` / `PacketByteBufM`, all legacy variants for `VarInt`, 1.8.9 and 1.12.2 for `VarLong`). **NEW**
- Extended `MathHelper` optimizations with bitwise `roundUp` for power-of-two intervals (Forge `1.8.9` and `1.12.2`, Ornithe `1.12.2`), leading-zero `log2DeBruijn` (Forge and Ornithe `1.12.2`), and normalized `wrapDegrees` / `wrapAngleTo180` remainder skipping (all Forge and Ornithe variants). **NEW**
- Skipped locking an empty outbound packet queue. (Forge and Ornithe, 1.8.9 and 1.12.2) **NEW**
- Added compact search-index construction and storage using packed ranks and adaptive-width lists. Vanilla sorting and search behavior are preserved. (Forge and Ornithe, 1.12.2) **NEW**
- Skipped regex processing for plain translations without caching dictionaries. Formatting, duplicate keys, stream ownership and Forge's language-loading hook are preserved. (All legacy variants) **NEW**
- Selected baked model face directions from vector components without creating a direction array. Degenerate and non-finite inputs retain vanilla's UP fallback. (Forge and Ornithe, 1.8.9 and 1.12.2) **NEW**
- Cached resource identifier strings, adapted from C2ME. (All legacy variants) **NEW**
- Reused one metadata identifier per resource request across pack lookups, retaining pack order and missing-resource behavior. (Forge 1.12.2; Ornithe 1.7.10, 1.8.9, and 1.12.2) **REWORK**

### Bug fixes

- Fixed `BoxM` (`1.7.10` Ornithe) returning swapped X hit sides (`EAST`/`WEST` enum ordinal vs vanilla side IDs `4`/`5`).
- Fixed `WalkNodeProcessorM` / `WalkNodeEvaluatorM` (`1.12.2`) so `getSafePoint` / `getValidNode` no longer alias `blockPos` across recursive calls.
- Allowed Ornithe packet compression overwrites to apply when another mod widens the target methods to public. (1.8.9 and 1.12.2)

### Removed

- Removed Ornithe `MixinDirection` (`DirectionTables`); direction lookup tables remain in Forge `1.8.9` and `1.12.2` (`EnumFacingM`).

### Changed

- Reorganized mixins into feature-folder packages (`lomka.starl.mixins.<feature>.*`) while keeping legacy `Mixin*` override compatibility; configuration files retain user overrides and unknown keys, and menu edits apply after restart.
- Search-index storage widens for longer offsets and real NUL characters, preserving the separate terminator. Former split build/storage keys remain recognized. (1.12.2)
- Renamed the hash-only `MixinVec3i` patch to `Vec3iM` (`thirdparty.efficienthashing`); former `MixinVec3i` / `MixinVec3iHash` overrides remain supported via feature-key resolution or should use `thirdparty.efficienthashing`.
- Added upstream attribution and bundled third-party license notices for adapted code.

## [0.7.0] - 2026-10-10

First legacy release, on both loaders: **4** patches on 1.7.10 Forge, **8** on 1.8.9, **12** on 1.12.2;
**6** on 1.7.10 Ornithe, **10** on 1.8.9, **11** on 1.12.2.

### New
- Forge support for **1.7.10**, **1.8.9** and **1.12.2**, in a separate tree with its own Gradle builds.
  Stonecutter cannot run there (it needs Gradle 7.4+ and the Kotlin DSL, and 1.8.9 sits on Gradle 2.14.1),
  so a patch is version-gated by a `//$ if >=1.12` marker on line 1, processed by `gradle/preprocess.gradle`
  - the same directive syntax the modern `json5` config uses. Each build's mixin config is **generated**
  from the filtered tree, so a patch that does not exist for a version cannot appear in that version's
  config.
- **Ornithe support for the same three versions**, alongside the Forge ones:
  `lomka-<version>-ornithe+<mc>.jar`. It is a second source tree rather than a loader switch, because
  Feather - the mapping set Ornithe compiles against - names classes the way 1.16+ does (`Direction`,
  `Box`, `NbtIntArray`, `Identifier`), a different namespace from the MCP names the Forge tree has to
  use. The two trees share only the pure-math kernels; every `@Mixin` shell is per-namespace.
  One toolchain covers all three (`fabric-loom` + Ploceus), where Forge needs three: ForgeGradle 1.2
  on Gradle 6.9.1 for 1.7.10, ForgeGradle 2.1.6 on Gradle 2.14.1 for 1.8.9 (the only line that serves
  1.8.9 `userdev`), and RetroFuturaGradle 2.0.6 on Gradle 9 for 1.12.2 - and RetroFuturaGradle
  supports 1.7.10 and 1.12.2 only, never 1.8.9.
- **No external mixin runtime on Ornithe.** The Ornithe loader ships sponge-mixin and
  access-widener itself, so there is no MixinBooter / UniMixins dependency to resolve, no
  `mcmod.info` dependency block to get the `modid:range` format right, and nothing to ask players to
  install. Access widening is an access widener on all three versions, where 1.12.2 Forge has none.
  The Ornithe entrypoint is OSL's `net.ornithemc.osl.entrypoints.api.ModInitializer` - the Fabric API
  classes do not exist on these Minecraft versions - and the same runtime toggle and `//$ if` gating
  run through the same preprocessor.
- The legacy Forge build directories are now `legacy/legacy-forge-<mc>` rather than
  `legacy/legacy-<mc>`, so they read as a pair with `legacy/legacy-ornithe-<mc>`.
- Runtime per-mixin toggle (`config/lomka-mixins.properties`) through a legacy-specific
  `LomkaMixinPlugin`: Log4j instead of SLF4J (which only arrives in 1.17), no Gson (`parseString` needs
  2.8.6, 1.12.2 ships 2.8.0), and no JOML system properties (these versions use Mojang math).
- Mixin runtime is an external mod, never shaded: **MixinBooter 11.17** on 1.8.9 and 1.12.2,
  **UniMixins 1.7.10-0.3.1** on 1.7.10. Registration is the `MixinConfigs` manifest attribute, so there
  is no coremod / `IFMLLoadingPlugin` class. 1.12.2 ships `lomka.refmap.json`; 1.7.10 and 1.8.9 remap in
  the reobf step and need no refmap.
- Per-version `mcmod.info`, with `logoFile` as a bare `logo.png` in the jar root - 1.19.2's
  `AbstractPackResources#getRootResource(String)` throws on any path containing `/`, and the same rule
  applies here. The `credits` field is gone: the ports it named are not in this tree, and Forge shows it
  only on the mod list entry.
- 1.8.9 and 1.12.2 declare their mixin runtime to the loader itself, `mixinbooter:[11.17,)`. FML parses
  `mcmod.info` dependencies as `modid:range` with a lowercase id, so the display-name form is a load
  error. 1.7.10 declares nothing: UniMixins ships no `mcmod.info`, so there is no id for FML to resolve
  and declaring one aborts the load. The 1.7.10 requirement is a platform-level one instead.
- An access transformer is shipped and declared (`FMLAT: accesstransformer.cfg`) but has no entries yet:
  a declared-but-missing transformer fails Forge at load, an empty one does not. Entries become necessary
  when an `@Overwrite` body calls a private method, or when an `@Invoker`/`@Accessor` is added.

### Performance
- `MathHelper.smallestEncompassingPowerOfTwo` / `log2`: the five-step bit spread and the De Bruijn table
  lookup replaced with a single `Integer.numberOfLeadingZeros` intrinsic, reproducing vanilla's edge
  cases exactly (`0` for `n <= 0` on the first, `-1` on the second). (all versions)
- `MixinMinecraft`: the per-frame `Thread.yield()` in `runGameLoop` is redirected away. It is a scheduler
  hint rather than an optimization, recorded so the trade is visible. (all versions)
- `AbstractResourcePack`: `pack.mcmeta` is parsed once per pack instead of on every metadata query - three
  call sites per pack per resource reload - and `locationToName` loses its `String.format`. Loading path,
  not frame path. (all versions)
- `AABB#calculateIntercept` on 1.12.2, and the equivalent `EnumFacing`/int-returning body on 1.7.10 and
  1.8.9: vanilla allocates one `Vec3d` per plane it tests, up to six per ray trace. The candidate point
  is kept in locals and the planes are tested directly. (all versions)
- `EnumFacing#rotateAround` and its counter-clockwise sibling: flat lookup tables instead of nested enum
  dispatch. `getOpposite` and `random` are deliberately left alone - PolyPatcher already overwrites both
  on 1.12.2 with byte-identical bodies. (1.8.9, 1.12.2)
- `Vec3i#hashCode`: phi-mix (from `efficient_hashing` by ZZZank, CC0) instead of vanilla's weak
  `(y + z * 31) * 31 + x`, which collapses a large share of a dense 64^3 region onto few distinct values.
  1.12.2 carries the identical degree-2 polynomial, so the body is a transcription. (1.8.9, 1.12.2)
- `NBTTagIntArray` / `NBTTagLongArray` bulk `load`: 8 KB blocks through a big-endian `ByteBuffer` instead
  of four/eight `read()` calls per element. Taken only for a `DataInputStream`, i.e. the disk path (region
  files, player data, `level.dat`); `Heightmaps` long arrays are where it pays on a server. (1.8.9 int
  arrays, 1.12.2 both)
- `NettyCompressionEncoder` / `NettyCompressionDecoder`: the per-packet `new byte[readableBytes]` is
  reused, capped so one oversized chunk packet cannot pin a permanent high-water buffer. (1.12.2)
- `FallbackResourceManager`: the `.mcmeta` location is built only once a pack actually has metadata,
  instead of one string concat plus one `ResourceLocation` per lookup before any pack is consulted. (1.12.2)
- `Framebuffer` present: the fullscreen blit quad and its half-dozen state toggles are replaced with one
  hardware `glBlitFramebuffer(NEAREST)`. (1.8.9, 1.12.2)
- On Ornithe the same patches carry Feather names: `RenderTarget#draw(int, int, boolean)` is the
  present, `Box#clip` the ray trace, `FallbackResourceManager` unchanged. `RenderTarget` and
  `Direction#clockwise(Axis)` also ship on Ornithe, where the rotation is a flat lookup table
  anchored on the three private `clockwiseX/Y/Z` helpers rather than on `clockwise` itself.
  (Ornithe, 1.8.9 and 1.12.2)
- `Vec3i#hashCode` phi-mix also runs on Ornithe on all three versions, at `priority = 999` so a
  foreign body lands on top. (Ornithe, all versions)

### Notes
- `MixinDirection` and the Ornithe `MixinMathHelper` are cancellable HEAD `@Inject`s rather than
  `@Overwrite`s. On those classes `@Overwrite` cannot resolve a target at all - `Direction` fails
  because it is first loaded *through* `Direction$Axis`, `MathHelper` fails on 1.7.10 - while the
  identical bodies expressed as injectors apply. The cost is one `CallbackInfoReturnable` per call.
