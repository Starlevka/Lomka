<div align="center">
  
<sub>![Lomka icon](https://cdn.modrinth.com/data/cached_images/5e22062d6564d104d3742aa7ec947aa2d394a2da_0.webp)

<i>The project code was created with help of Artificial Intelligence.</i></sub>
</div>
<div align="center">
<a href="https://modrinth.com/mod/lomka"><img alt="Available on Modrinth" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/compact/available/modrinth_vector.svg"></a>
<a href="https://www.curseforge.com/minecraft/mc-mods/lomka"><img alt="Available on CurseForge" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/compact/available/curseforge_vector.svg"></a>
<a href="https://github.com/Starlevka/Lomka"><img alt="GitHub" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/compact-minimal/available/github_vector.svg"></a>
<a href="https://github.com/Starlevka/Lomka/issues"><img alt="Issues" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/compact/documentation/issues_vector.svg"></a>
<a href="https://github.com/Starlevka/Lomka/wiki"><img alt="Wiki" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/compact/documentation/gitbook_vector.svg"></a>
</div>

An open source mod with mix of small optimizations for your Minecraft. **Less stutters, slightly faster resource loading and world generation, less memory usage**.

The main thing Lomka does is reduce the number of redundant garbage (memory) allocations and improves game calcs.

## Optimizations
**Frame time**
- Fewer allocations in render, tick, GUI state, and collision loops (vertex writes, pose stacks, entity block sweeps, gizmos)
- Reused buffers and thread-local tint layers for block/biome coloring, lighter math, and batched GPU fences
- Direct GPU UBO writes and cached OpenGL texture/VAO state where supported (`1.21.6+`)
- Faster animated texture atlas updates (one tick pass, only changed frames uploaded)
- Playing a sound skips the wait for the sound thread
- Removing `Thread.yield()` from the client tick loop

**Loading and memory**
- Bulk NBT array reads for world, player and structure data on the server side (chunks, heightmaps and saves load in blocks instead of per-element stream calls)
- Cheaper resource scanning, pack filter checks, and cached pack metadata reads
- Block model quads bucketed by direction during baking (`QuadCollection`)
- Generated mip levels released after upload (`1.20+`), plus less scratch memory when reading sprite metadata
- Fewer native buffer reallocations (audio streaming and mesh building)
- Creative and recipe search indexes built with packed sorting keys and kept at two bytes per entry
- Compact entity collections (`Entity`, `AttributeMap`, `GoalSelector`, `Brain`)

**World and network**
- Cached voxel shape boxes
- Faster block and section traversal, heightmapping for world generation, and in-place worldgen RNG reseeds (check the incompatibilities list first)
- Leaner network buffers, VarLong reads, and packet compression (without affecting your connection)

**Models and meshes**
- Flat part iteration for entity `Model` pose resets (`1.21.4+`)
- Quad centroids read straight from native vertex memory for transparent meshes (`1.21.9+`)

And some other small bugfixes in the game's code.

### Measured effect

Isolated microbenchmarks, one operation at a time: JDK 21 and JDK 25 on real 1.21.11 bytecode, the OpenGL rows on a real GL 4.3 context (NVIDIA).

These are **not** whole-game frame rate benchmarks. Only hot paths are listed; where a patch is version-gated, the gate is noted.

**Client**

| Config key | Measured | What you notice it in |
|---|---|---|
| `alloc.audio.channel_pool` (`SoundEngine.play`) | **7.8x** (saturated) to **32.8x** (warm burst), main-thread audio stall removed | Sound playback no longer waits for the sound thread |
| `render.lighting.block_tint` (`BlockTintCache.getColor`) | **3.2x–5.3x** on one chunk, **1.85x–2.66x** on four | Block tint colours (grass, leaves, water) while chunk meshes are built |
| `render.gpu.opengl`: `GlTexture`, `GlCommandEncoder`, `VertexArray.Separate` (`1.21.6+`) | full sampler block **138.6 ns -> 1.58 ns** with the per-pass sampler cache (two redundant `glTexParameteri` mip-level calls alone cost 67.2 ns); redundant VAO rebind **117.7 ns -> 1.7 ns** | Every render pass and every draw that rebinds a texture, sampler or vertex array |

**Common**

| Config key | Measured | What you notice it in |
|---|---|---|
| `math.fast_world` (`BlockPos.betweenClosed`, `SectionPos.betweenClosedStream`) | block loop 16³: **57.0–59.4 µs -> 6.1–6.2 µs (9.2x–9.7x)** with direct iterator; section stream: **3.2x–3.9x** | Volume edits, lighting after block updates, explosion sweeps, structure and feature placement |
| `math.fast_util` (`Mth.log2`, `Mth.ceillog2`) | `log2`: **4.3x**; `ceillog2`: **2.8x** (2.35 ns -> 0.85 ns) | Palette, buffer and chunk bit lengths during loading and world generation |
| `world.heightmap.priming` + `chunk.palette.uniform_cache` (`Heightmap.primeHeightmaps`) | **-72.5%/-69.4%** (72.0 µs -> 19.8 µs) on a uniform chunk, **-65.2%/-61.6%** on mixed terrain; 24.6 KB -> 96.5 B/op | Every chunk generated, loaded or block-updated, on client and server |

**Memory**

| Config key | Measured | What you notice it in |
|---|---|---|
| `alloc.search_tree` (`SuffixArray`) | **-58.8%..-63.2%** retained heap (-7.1 MiB at 25k records), index build **1.14x–1.16x** faster | Creative inventory and recipe book search index kept while a world is open |
| `chunk.lighting.data_layer` (`DataLayer.set`) | default level on an unmaterialised layer: 200 ns -> 2.6 ns (**-98.7%**) and 2088 B -> 24 B/op | Light section initialisation and chunk loading |
| `world.chunk_status` (`ChunkStatus.getStatusList`) | **-80.4%/-76.6%** (102 ns -> 20 ns) and 160 B -> 88 B/op | Chunk pipeline status queries during world generation |

## Versions
**1.21.11 is the main version.** It carries the full set of optimizations and gets the most testing.

Modern variants:

| Minecraft | Loaders |
|---|---|
| 1.16.5 | Fabric |
| 1.18.2 | Fabric, Forge |
| 1.19.2 | Fabric, Forge |
| 1.20-1.20.1 | Fabric, Forge |
| 1.21-1.21.1 | Fabric, NeoForge |
| 1.21.4 | Fabric, NeoForge |
| 1.21.6-1.21.8 | Fabric, NeoForge |
| 1.21.9-1.21.10 | Fabric, NeoForge |
| 1.21.11 | Fabric, NeoForge |
| 26.1-26.1.2 | Fabric, NeoForge |
| 26.2 | Fabric, NeoForge |
| 26.3 | Fabric, NeoForge |
| 26.4 | Fabric, NeoForge |

Legacy builds cover **1.7.10**, **1.8.9** and **1.12.2**, on **Forge** and **Ornithe**. Different codebase, smaller patch set. Forge builds need a mixin runtime alongside Lomka (**UniMixins 1.7.10-0.3.1+** on 1.7.10, **MixinBooter 11.17+** on 1.8.9 and 1.12.2). Ornithe ships its own mixin runtime, so nothing extra is needed there. See [Mixin Configuration (legacy)](https://github.com/Starlevka/Lomka/wiki/Mixin-Configuration-Legacy).

### ❗ Everything outside 1.21.11 is a port of the same or other ideas with a smaller improvement.

## FAQ
**I see performance drops with Lomka installed**

Update to the latest build for your Minecraft version first.

Still bad? Report it (link below) with your game version, loader, mod list, and which config you had turned off.

**Does it change vanilla behaviour?**

Nope, of course, but if it does weird game changes reply in [the issue tracker](https://github.com/Starlevka/Lomka/issues).

**Is it server-side compatible?**

Yes, it is.

**Does it need any dependencies?**

No. The only external requirement is the mixin runtime, and only on the legacy **Forge** builds (1.7.10-1.12.2). The Ornithe ones ship their own.

**Can I add this mod in my modpack?**

Sure. Lomka is free and open source. Check out how it goes on your modpack first.

## Configuration
Lomka ships an in-game editor: open **Mods → Lomka → Configure** through Mod Menu on Fabric, or the built-in mod list on Forge/NeoForge (and Forge's mod list / Mod Menu on Ornithe for the legacy builds). On first launch it also creates `config/lomka-mixins.properties`, which you can edit by hand; changes take effect after a restart.

The full list of mixins with descriptions lives in the wiki:

[Mixin Configuration](https://github.com/Starlevka/Lomka/wiki/Mixin-Configuration) for 1.16.5-26.4.

[Mixin Configuration (legacy)](https://github.com/Starlevka/Lomka/wiki/Mixin-Configuration-Legacy) for 1.7.10-1.12.2.

## Compatibility
This should work fine with most mods (like Sodium, Lithium, Iris, FerriteCore, ModernFix, ImmediatelyFast and even VulkanMod) but no guarantees at all.

Known conflicts are listed with Lomka versions in the [incompatibilities list](https://github.com/Starlevka/Lomka/wiki/Incompabilities-with-mods).

## Bug reports
Found something that only happens with Lomka?

1. Try reproducing it without Lomka first, and with the individual patches disabled.
2. Still there? Post it on [the issue tracker](https://github.com/Starlevka/Lomka/issues) with an optional log attached.

Please don't report Lomka-related crashes to other mod authors, because Lomka's mixins are cruel that could break unrelated systems.

## Credits

Lomka was created by Starlev and contributors.

Also, optimizations adapted from other mods, with thanks to their authors:
- `ResourceLocation` / `Identifier` string cache - C2ME by ishland (MIT).
- `VecDeltaCodec` zero-delta path - Collections Of Optimizations by Misanthropy (LGPL-3.0).
- `Vec3i` PhiMix hashing - EfficientHashing by ZZZank (LGPL-3.0-only).
- `SectionPos` block iteration - DataStructium by ZZZank (MIT), based on ModernFix by embeddedt (LGPL-3.0).
- Matrix and frustum arithmetic - JOML (MIT).
- `RenderTarget` Hardware-blit presentation path - Tritium (MIT).
- `Util.timeSource` `System::nanoTime` path - Very Many Players (VMP) by ishland (MIT).