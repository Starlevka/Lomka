# Mixin Configuration (legacy)

This page documents the **legacy** patches for **Minecraft 1.7.10, 1.8.9 and 1.12.2**, on **Forge** and on **Ornithe**.
For Minecraft 1.16.5 - 26.4 see
[Mixin Configuration](https://github.com/Starlevka/Lomka/wiki/Mixin-Configuration).

The resource-pack regex specialization is modern-only (1.19.2+). Legacy Forge and
Ornithe 1.7.10/1.8.9/1.12.2 have no corresponding pack-filter pattern class.

These builds live in a separate source tree with their own Gradle setup and carry a smaller,
version-appropriate patch set organized into the same Lithium-style **feature folders**
(`lomka.starl.mixins.*`) as modern builds.

## Requirements

Lomka does not bundle a mixin runtime on these versions. Install one alongside it:

| Minecraft | Required |
|---|---|
| 1.7.10 | **UniMixins (1.7.10-0.3.1+)** |
| 1.8.9 | **MixinBooter 11.17+** |
| 1.12.2 | **MixinBooter 11.17+** |
| Ornithe, any version | nothing — the Ornithe loader ships sponge-mixin and the access widener itself |

The dependency is declared to the loader itself on 1.8.9 and 1.12.2 (`mixinbooter:[11.17,)` in
`mcmod.info`). On 1.7.10 nothing is declared, because UniMixins ships no mod id for FML to resolve —
set the requirement on the mod platform page instead.

No Fabric API, no library, no core mod.

## How the toggle works

Use the in-game editor for optimization names, short descriptions and toggles. Technical
keys and compatibility details stay on this page. The file stores only user overrides and
a short notice, using the same mechanism as modern builds: on first launch a comment-only
`config/lomka-mixins.properties` is created, and every line you add forces one feature folder
or individual mixin on or off:

```properties
# feature key = true|false
math.fast_geom = false
```

- Old pre-restructure `Mixin*` keys (such as `MixinEnumFacing=false`, `net.minecraft.util.MixinEnumFacing=false`, or `MixinSuffixArrayGenerate=false`) still work and are cleaned up when saving from the in-game editor.
- **Missing keys always mean enabled.** Patches added by an update work without editing the file.
- You can toggle an entire feature folder (`alloc.nbt.bulk_read=false`) or an individual mixin class (`alloc.nbt.bulk_read.NBTTagIntArrayM=false`). The `lomka.starl.mixins.` prefix is optional.
- Only `true` / `1` enable; anything else disables the patch.
- Keys that are not in your build are reported once at startup as `unknown key(s) ignored`, and
  disabled features as `Disabled N mixin(s): ...`.
- Deleting the file restores the all-enabled default.

Disabling a patch may change performance or behavior. Legacy feature folders are independent.

The plugin is `lomka.starl.config.LomkaMixinPlugin`. It is a separate class from the modern one,
written for Java 8: it uses Log4j on Forge (or SLF4J on Ornithe) and validates keys by scanning
the packaged `lomka.mixins.json` without Gson.

## Feature Keys

### Shared / Forge (`src-legacy`) and Ornithe (`src-ornithe`)

| Key | Description | Forge | Ornithe |
|---|---|---|---|
| `ai.pathing.walk_node` | Reuses mutable block positions during mob walk-node pathfinding (`WalkNodeProcessorM` / `WalkNodeEvaluatorM`). | 1.12.2 | 1.12.2 |
| `bugfix.region_cache` | Replaces the flush-all-at-256 `HashMap` in `RegionFileCache` / `RegionIo` with an access-order `LinkedHashMap` evicting only the least recently used `.mca` file (`RegionFileCacheM` / `RegionIoM`). | all | all |
| `bugfix.target_leak` | Clears stale target/entity references on world unload in `Minecraft`, `EntityRenderer`/`GameRenderer`, `RenderManager`/`EntityRenderDispatcher`, and `TileEntityRendererDispatcher`/`BlockEntityRenderDispatcher`. | all | all |
| `bugfix.world_remove` | Skips empty `List#removeAll` calls in `World#updateEntities` / `tickEntities` and uses a stateless open-addressed `Object[]` table with single-pass compaction (`WorldM`). Auto-disabled on Ornithe when Sarcio is loaded (avoids `List#removeAll` `@Redirect` conflict, issue #49). | all | all |
| `client_tick.game_loop` | Removes `Thread.yield()` at the end of `runGameLoop`. | all | all |
| `collections.id_maps` | Lemire multiply-shift hashing, hoisted probing, and compact `byId` sizing (`IntIdentityHashBiMapM` / `CrudeIncrementalIntIdentityHashMapM`). | 1.12.2 | 1.12.2 |
| `render.culling.graph` | Primitive `int[4096]` BFS queue and 6-bit direction mask in chunk visibility flood-fill (`VisGraphM` / `ChunkOcclusionGraphM`). | 1.12.2 | 1.8.9, 1.12.2 |
| `render.entity_maps` | Replaces `RenderManager#entityRenderMap` with `IdentityHashMap` for `Class` keys (`RenderManagerM`). | all | — |
| `render.immediate.buffers` | Packs `BufferBuilder`/`WorldRenderer` colors with cached host endianness and `reverseBytes`/`rotate` intrinsics (`putColorMultiplier`/`putColor`/`putColorRGBA`, `multiplyColor`/`setColor`). | 1.8.9, 1.12.2 | 1.8.9, 1.12.2 |
| `render.lighting.block_tint` | Averages 3x3 biome grass, foliage, and water colors with direct stepping and a single stack-local mutable position (`BiomeColorHelperM` / `BiomeColorsM`). | 1.8.9, 1.12.2 | 1.8.9, 1.12.2 |
| `render.model.baking` | `FaceBakery` dominant component calculation without extra allocations, deriving vertex stride from `data.length / 4` (Forge) for extended shader formats. | 1.8.9, 1.12.2 | 1.8.9, 1.12.2 |
| `render.model.overrides` | Compiles `ItemOverrideList`/`ItemOverrides` into dominance-pruned binary search (single property), bounded 256-slot cache (large multi-property), and lazy flat evaluation (`ItemOverrideListM`/`ItemOverridesM`, `ItemOverrideA`). | 1.12.2 | 1.12.2 |
| `render.model_maps` | Mirrors `BlockModelShapes#bakedModelStore` / `BlockModelShaper#bakedModels` into a flat array indexed by dense per-state IDs (`BlockModelShapesM`/`BlockModelShaperM`, `BlockStateIdM`). | 1.8.9, 1.12.2 | 1.8.9, 1.12.2 |
| `resources.language` | Skips regex work for plain translations while reading language files (`LocaleM`). | all | all |
| `resources.packs.fallback` | Reuses one metadata identifier per request across pack probes. | 1.12.2 | all |
| `resources.packs.zip` | Caches `pack.mcmeta` per pack and builds archive paths without `String.format` (`AbstractResourcePackM` / `CustomResourcePackM`). | all | all |
| `alloc.search_tree` | Builds and stores compact search index lists (`SuffixArrayM`, `1.12.2`). | 1.12.2 | 1.12.2 |
| `alloc.nbt.bulk_read` | Bulk-reads `int[]` (`1.7.10`/`1.8.9`/`1.12.2`) and `long[]` (`1.12.2`) NBT arrays via 8 KB scratch buffer. | 1.8.9, 1.12.2 | all (`int[]`), 1.12.2 (`long[]`) |
| `math.fast_geom` | Raytrace `AxisAlignedBB` / `Box` without per-plane `Vec3` allocations; raw IEEE-754 bit comparison in `Vec3d#equals` (`1.12.2`). | all | all |
| `math.fast_util` | Bitwise `smallestEncompassingPowerOfTwo`/`roundUpToPowerOfTwo`, `log2`/`calculateLogBaseTwo`, `log2DeBruijn` (`1.12.2`), `roundUp`, and `wrapDegrees`/`wrapAngleTo180` fast path in `[-540, 540)`. | all | all |
| `math.fast_world` | Direct `Iterator` implementations for `BlockPos` region iteration without Guava `AbstractIterator` state machines or bound allocations (`BlockPosM`). | 1.8.9, 1.12.2 | 1.8.9, 1.12.2 |
| `network.byte_buf` | O(1) leading-zero table for `getVarIntSize` and single-byte fast path in `readVarLong` (`PacketBufferM` / `PacketByteBufM`). | all (`VarInt`), 1.8.9/1.12.2 (`VarLong`) | all (`VarInt`), 1.8.9/1.12.2 (`VarLong`) |
| `network.compression` | Reuses bounded temporary packet compression/decompression buffers (`1.8.9`/`1.12.2` Ornithe, `1.12.2` Forge). | 1.12.2 | 1.8.9, 1.12.2 |
| `network.connection` | Skips locking while draining an empty outbound packet queue. | 1.8.9, 1.12.2 | 1.8.9, 1.12.2 |
| `thirdparty.c2me` | Lazily caches the identifier string (`ResourceLocationM` / `IdentifierM`, C2ME). | all | all |
| `thirdparty.efficienthashing` | `Vec3i#hashCode` via phi-mix (`priority = 999`, EfficientHashing). | 1.8.9, 1.12.2 | all |
| `thirdparty.tritium` | Hardware `glBlitFramebuffer(NEAREST)` presentation when blending is off (`FramebufferM` / `RenderTargetM`, Tritium). | 1.8.9, 1.12.2 | 1.8.9, 1.12.2 |
| `thirdparty.vmp` | Uses `System.nanoTime() / 1_000_000L` instead of LWJGL2 `Sys.getTime()` JNI calls in `Minecraft#getSystemTime` / `getTime` (VMP). | all | all |
| `world.entity` | Compacts empty entity scoreboard tag storage with `ObjectArraySet` and short-circuits empty recursive passenger queries (`EntityM`). | 1.12.2 | 1.12.2 |
| `world.entity.ai` | Replaces per-tick AI task/goal iterators with array-backed `FastTaskSet` loops (`EntityAITasksM` / `GoalSelectorM`). | all | 1.8.9, 1.12.2 |

## Shared helpers

Non-mixin classes live under `lomka.starl.common.*` (outside `lomka.starl.mixins.*`):

- `lomka.starl.common.render.culling.VisGraphFloodFill` — primitive `int[4096]` BFS flood-fill shared by `VisGraphM` / `ChunkOcclusionGraphM` (`1.8.9`, `1.12.2`).
- `lomka.starl.common.render.model.IStateModelId` — duck interface used by `BlockModelShapesM` / `BlockModelShaperM` and `BlockStateIdM` (`1.8.9`, `1.12.2`).
- `lomka.starl.common.render.model.CompiledItemOverrides` and `ItemOverrideEval` — compiled override table and lazy property evaluator used by `ItemOverrideListM` / `ItemOverridesM` (`1.12.2`).
- `lomka.starl.common.alloc.nbt.NbtBulkReader` — thread-local 8 KB scratch and thresholds shared by NBT bulk readers.
- `lomka.starl.common.alloc.search_tree.PackedIntList`, `AdaptiveIntList` and `TerminatedPackedIntList` — compact views used by `SuffixArrayM` (`1.12.2`).
- `lomka.starl.common.world.entity.ai.FastTaskSet` — insertion-ordered array-backed set used by `EntityAITasksM` / `GoalSelectorM`.

### In-game editor

Open **Mods → Lomka → Configure** in Forge's built-in mod list, or through **Mod Menu**
on Ornithe. Mod Menu is optional; the properties file also works without it. Each row toggles
one feature folder; hovering a toggle shows a short description and the feature key.
**Defaults** resets available overrides; **Done** or Escape saves to `config/lomka-mixins.properties`.
Changes take effect after restarting Minecraft. Labels and descriptions are loaded from
`assets/lomka/config/menu.properties`.
