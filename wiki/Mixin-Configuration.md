# Mixin Configuration

Lomka reads mixin overrides from `config/lomka-mixins.properties` on startup, or through the client settings screen (**Mods → Lomka → Configure** via Mod Menu on Fabric, or the built-in mod list on Forge/NeoForge). The screen includes search, default reset, and conflict indicators; changes take effect after restarting Minecraft.

---

## Configuration Format

Features are organized into **feature folders** under `lomka.starl.mixins.*`. Each folder acts as a single configuration toggle (one row in the in-game config screen):

```properties
# Disable a whole feature folder
math.fast_util=false
render.gpu.vulkan=false
```

You can also override an individual mixin class using its canonical name (e.g. `math.fast_util.MthM=false`). The `lomka.starl.mixins.` prefix is optional and automatically stripped.

- **Defaults**: All features are enabled by default.
- **No dependency groups**: Each feature folder is independent, so disabling one folder does not force-disable unrelated mixins.

---

## Feature Keys

### `alloc.*` — Allocation Reductions
| Key | Description |
| :--- | :--- |
| `alloc.audio.buffers` | Sound positions without temporary arrays. |
| `alloc.audio.channel_pool` | Starts sounds without waiting for a channel on the client thread and drains tickable sounds without `Stream` allocations. |
| `alloc.gizmos` | Short-circuits empty `SimpleGizmoCollector` drains and temporary-gizmo merges without per-frame list, clock, or lambda allocations (`1.21.11+`). |
| `alloc.nbt.bulk_read` | Reads NBT integer/long arrays in blocks. |
| `alloc.nbt.snbt_writer` | Writes SNBT strings and validates unquoted keys without regex allocations. |
| `alloc.pose_stack.storage` | Reuses pooled matrices in `PoseStack`. |
| `alloc.pose_stack.decal_inverse` | Reuses the inverse normal matrix in decal rendering. |
| `alloc.render.submit_pools` | Reuses pooled render queue and submit collections across frames; delegates `submitModel` pose copies when Polydium's `SubmitPosePool` is present (`1.21.9+`). |
| `alloc.render.gui_state` | Recycles `GuiRenderState` nodes and lists across frames, reuses single-texture `TextureSetup` instances with cached `hashCode`, and replaces `GuiRenderer` element sort comparator with a non-boxing primitive comparator (`1.21.6+`). |
| `alloc.render.item_transform` | Caches precomputed rotation quaternions on `ItemTransform` and skips zero-angle rotations (`1.20+`). |
| `alloc.render.player_camera` | Reuses the camera rotation quaternion in `GameRenderer` (`1.21.9–26.0`), reuses the culling projection `Matrix4f` and shares quaternion norm math in `Camera.setRotation` (`26.1+`), and pools `ItemStackRenderState` instances in `ItemInHandRenderer` (`1.21.11–26.2`). |
| `alloc.render.display_entity` | Reuses transform matrices in display entity rendering. |
| `alloc.search_tree` | Compact search index preserving vanilla suffix order with lower memory overhead. |

### `hashcode.*` — Cached Hash Codes
| Key | Description |
| :--- | :--- |
| `hashcode.material` | Caches hash codes for sprite material references. |
| `hashcode.vertex_format` | Precomputes vertex format masks, offsets, and hash codes. |
| `hashcode.transformation` | Caches hash codes on immutable `Transformation` instances. |
| `hashcode.style` | Caches `Style` hash codes and removes `Objects.hash()` allocations in `Style`. |

### `math.*` — Fast Math, Geometry & Random
| Key | Description |
| :--- | :--- |
| `math.fast_util` | Fast `Mth` math (`ceillog2`, `log2`, powers of two, `roundToward`, `floorDiv`, `positiveCeilDiv`, `positiveModulo`, `wrapDegrees(double)`, `frac(double)`, Estrin `atan2`), `ARGB.multiply`, and lightmap coordinate utilities. |
| `math.fast_geom` | Fast `Vec3i`, `Direction`, `AxisCycle`, and `AABB` bounds/arithmetic helpers. |
| `math.fast_world` | Direct stepped `Iterator` in `BlockPos.betweenClosed`, plus fast `Cursor3D` and `SectionPos` coordinate helpers. |
| `math.section_iteration` | Fast `ChunkPos` iteration without extra allocations. |
| `math.random` | Fast random generation and shuffled direction/weighted-list helpers. |
| `math.pose_matrix` | Reuses `PoseStack` matrices and normals without extra copies. |
| `math.transforms` | Fast matrix composition and inversion. |

### `shapes.*` — BlockState & VoxelShape
| Key | Description |
| :--- | :--- |
| `shapes.collision_cache` | Reuses cached `BlockState` collision shapes for empty collision contexts. |
| `shapes.voxel_boxes` | Faster `VoxelShape` bounds, bitset checks, and AABB collection. |

### `world.*` — World & Environment
| Key | Description |
| :--- | :--- |
| `world.collisions.block_scan` | Lazily creates entity shapes and skips empty shapes during block collision iteration. |
| `world.collisions.block_sweep` | Fast swept-AABB block traversal. |
| `world.heightmap.priming` | Batch-primes heightmaps directly over chunk sections using scratch arrays. |
| `world.environment.attributes` | Fast biome/environment attribute Gaussian sampling and interpolation. |
| `world.chunk_status` | Fast chunk status step execution. |
| `world.entity` | Compacts per-entity collection allocations (`movementThisTick`, `tags`, `fluidOnEyes`). |
| `world.entity.ai` | Removes `EnumSet` and `EnumMap` iterator allocations in `GoalSelector.tick` and compacts `AttributeMap` initial capacities (`1.21+`). |

### `chunk.*` — Chunks & Lighting Storage
| Key | Description |
| :--- | :--- |
| `chunk.palette.uniform_cache` | Tracks uniform block-state sections in `PalettedContainer` for O(1) scans. |
| `chunk.lighting.data_layer` | Fast `DataLayer` nibble array copying and zero-filling. |

### `ai.*` — Pathfinding & AI
| Key | Description |
| :--- | :--- |
| `ai.pathing.walk_node` | Reuses mutable block coordinates during walk-node path evaluation. |

### `collections.*` — Data Structures
| Key | Description |
| :--- | :--- |
| `collections.id_maps` | Fast array-backed ID lookups and open-addressed ID bi-maps. |
| `collections.holder_set` | Fast `HolderSet.Direct` membership and iteration. |
| `collections.brain` | Backs `Brain.memories` with `Reference2ObjectOpenHashMap`. |
| `collections.component_maps` | Lowers `DataComponentMap.Builder` and `DataComponentPatch` hash-map switchover threshold to 4 (`1.21+`). |
| `collections.renderer_maps` | Replaces Guava `ImmutableMap` in `EntityRenderDispatcher` (`1.18.2+`) with `HashMap`, `BlockModelSet#blockModelByStateCache` (`26.1+`) with `IdentityHashMap`, and `HashMap` in `ModelManager` (`1.21.4+`) with fastutil maps. |

### `network.*` — Networking & Serialization
| Key | Description |
| :--- | :--- |
| `network.connection` | Redundant packet flush and connection state optimizations. |
| `network.compression` | Fast native/direct-buffer Zlib compression and decompression. |
| `network.byte_buf` | Fast VarInt/VarLong encoding and decoding in packet buffers. |
| `network.entity_movement` | Fast low-precision entity movement vector encoding (`LpVec3`). |
| `network.tags` | Fast tag network payload serialization. |

### `resources.*` — Language & Resource Packs
| Key | Description |
| :--- | :--- |
| `resources.language` | Fast language JSON parsing and key storage. |
| `resources.packs` | Faster fallback lookups and multi-pack namespace searches. |
| `resources.packs.filter` | Precompiled resource pack filter patterns. |
| `resources.font_warnings` | Caps duplicate codepoint warnings per bitmap font provider (`BitmapProvider$Definition#load`, `1.20+`) and emits one summary line. |
| `resources.model_warnings` | Caps per-model missing texture and missing reference warnings during reload (`ModelManager` `1.21.6–26.1`, `MaterialBaker` `26.2+`) using a single lock and emits one summary line. |

### `render.*` — Rendering, Lighting, Textures & GPU Backends
| Key | Description |
| :--- | :--- |
| `render.culling.frustum` | Fast frustum matrix setup, copy, and `offsetToFullyIncludeCameraCube` (`1.21+`). |
| `render.culling.graph` | Fast chunk visibility graph flood-fill (`VisGraph`). |
| `render.lighting.lightmap` | Zero-allocation lightmap extraction and GPU UBO updates. |
| `render.lighting.ubo` | Batches lighting UBO updates. |
| `render.lighting.block_tint` | Fast thread-local block tint cache lookups. |
| `render.lighting.block_model` | Flat 20x20x20 generation-stamped section cache for smooth block model lighting (`BlockModelLighter`, 26.1+). |
| `render.textures.atlas` | Fast sprite lookups, shared dirty-frame atlas uploads, unchanged interpolated-frame skip (`1.21.11+`), and >=128 MiB RGBA8 atlas VRAM diagnostics. |
| `render.textures.metadata` | Scans sprite metadata by index without iterator or `Optional` allocations. |
| `render.model.baking` | Reduces allocations while baking quad collections. |
| `render.model.overrides` | Uses dominance-pruned binary search for single-property `ItemOverrides` and a bounded 256-slot cache for large multi-property lists (`1.18.2–1.21`). |
| `render.model.entity` | Caches the last resolved `RenderType` per `Model` instance and resets poses over a flat `ModelPart[]` array. |
| `render.immediate.vertex` | Fast vertex format element writes and multi-consumer forwarding. |
| `render.immediate.buffers` | Fast `BufferBuilder` and `ByteBufferBuilder` vertex writes. |
| `render.immediate.sort` | Faster translucent quad sorting in `MeshData`. |
| `render.animation.keyframe` | Skips zero-scale keyframe animation passes. |
| `render.gpu.buffers` | Caches full-buffer GPU slices and uses fast entry iteration for staged uploads. |
| `render.gpu.dynamic_uniforms` | Deduplicates uniform writes and reuses `GpuBufferSlice` instances. |
| `render.gpu.opengl` | OpenGL command encoder, blit `glGetError()` skip, texture, VAO, and framebuffer cache optimizations. |
| `render.gpu.vulkan` | Vulkan raw-array destruction queue (`26.2+`) and prebuilt memory barrier struct (`26.2–26.3`). |

### `client_tick.*`, `bugfix.*`
| Key | Description |
| :--- | :--- |
| `client_tick.game_loop` | Removes `Thread.yield()` at the end of the client frame loop (`<26.1`). |
| `bugfix.block_face_cull` | Fixes vanilla bitmask bug in multipart model face culling cache (`1.21.6–26.0`). |
| `bugfix.deque_remove` | Fixes head index wrapping in `ArrayListDeque#remove(0)` (`1.21+`). |
| `bugfix.target_leak` | Clears `Minecraft#crosshairPickEntity`, `Minecraft#hitResult`, and `EntityRenderDispatcher#crosshairPickEntity` when switching/unloading levels (`1.16.5–26.4`) so unloaded `ClientLevel` graphs are released immediately. |

### `thirdparty.*` — Attributed Third-Party Optimizations
| Key | Description |
| :--- | :--- |
| `thirdparty.c2me` | Caches joined namespace and path strings on `Identifier` / `ResourceLocation` (C2ME). |
| `thirdparty.tritium` | Hardware framebuffer presentation blit (`<1.21.4`, Tritium). |
| `thirdparty.efficienthashing` | Improved block position `Vec3i` coordinate hash mixing (EfficientHashing). |
| `thirdparty.coo` | Skips vector subtraction on zero-delta entity movement updates (CoO). |
| `thirdparty.datastructium` | Fixed-size section block iterator without extra allocations (DataStructium / ModernFix). |
| `thirdparty.vmp` | Uses `System::nanoTime` instead of GLFW/SDL JNI calls for `Util.timeSource` (VMP, `1.16.5–26.4`). |
