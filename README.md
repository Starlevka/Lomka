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

Collection of small Minecraft optimizations targeting fewer garbage allocations, faster math and lower memory usage — plus a few minor vanilla bugfixes.

## What it optimizes
- **Rendering & GPU:** fewer allocations in GUI state, submit pools, item transforms, display entities, and `PoseStack`; direct UBO writes and OpenGL texture/VAO state caching (`1.21.6+`); Vulkan raw destruction queue (`26.2+`); faster animated atlas uploads (`1.21.6+`) and flat `Model` pose resets (`1.21.4+`).
- **Audio & Tick:** lock-free/non-blocking sound start (`SoundEngine`) and no `Thread.yield()` in the client loop (`<26.1`).
- **Memory & Loading:** bulk NBT `int[]`/`long[]` reads, compact `SuffixArray` search indexes, compact `Entity` / `AttributeMap` / `GoalSelector` collections, cached `Style` / `TextColor` / `HolderSet.Direct` / `Transformation` hashes, cheaper resource-pack lookups, and capped font/model reload warning spam.
- **World & Network:** cached `VoxelShape` boxes and empty-context collision shapes, fast `BlockPos`/`SectionPos` traversal, scratch-backed heightmap priming, `DataLayer` uniform writes, fast `Mth`/`AABB`/`Vec3` math, and leaner `FriendlyByteBuf`/`VarLong`/decompression (`1.21+`).

## Measured effect
Isolated microbenchmarks — **not** whole-game FPS numbers.

**Re-measured for `1.2.0`** (JDK `25.0.5.1`, 7-round median, escape-safe object sink; pure-Java harnesses matching the `1.2.0` hot-path algorithms):

| Config key | Measured | Where it shows |
|---|---|---|
| `math.fast_world` (`BlockPos.betweenClosed`, 16³ loop) | **32.6 µs → 15.6 µs (2.1x)** `iterator` / **3.1 µs (10.6x)** `forEach`; **120 B → 80 B/op** | Volume edits, light updates, explosions, worldgen |
| `math.fast_util` (`Mth.log2`, `Mth.ceillog2`) | `log2` **2.64 → 0.73 ns (3.6x)**; `ceillog2` **2.29 → 0.77 ns (3.0x)** | Palette, buffer, and chunk bit widths |
| `chunk.lighting.data_layer` (`DataLayer.set`, default value) | **199.6 → 7.4 ns (27.1x)** (`def=0`) / **185.6 → 7.4 ns (25.1x)** (`def=15`); **2088 B → 24 B/op**¹ | Unmaterialised light sections |
| `hashcode.text_color` (`TextColor`) | `fromRgb` (59/64 warm hits) **7.67 → 4.31 ns (1.8x)**, **24 → 3.8 B/op**; `hashCode` **10.23 → 1.04 ns (9.8x)**, **40 → 0 B/op**; `formatValue` **184.8 → 17.2 ns (10.7x)**, **478 → 80 B/op** | Chat, UI, and style color churn |
| `hashcode.style` (`Style.hashCode`, cached, 10 fields) | **25.47 → 0.54 ns (47x)**; **56 → 0 B/op** | Styled text lookups and maps |
| `hashcode.holder_set` (`HolderSet.Direct.hashCode`, cached, 8 elems) | **43.11 → 0.54 ns (80x)** | Tag/holder-set map lookups |
| `math.fast_geom` (`Vec3.equals`) | equal **6.68 → 1.41 ns (4.7x)**; diffZ **5.90 → 1.49 ns (4.0x)** | Position equality checks |

¹ Includes `new DataLayer` (`24 B`) and sink store; skips the `2064 B` `byte[2048]` allocation.

**Earlier `1.21.11` bytecode / GL 4.3 measurements** (JDK 21 / JDK 25, NVIDIA GL 4.3; not re-run for `1.2.0`):

| Config key | Measured | Notes |
|---|---|---|
| `alloc.audio.channel_pool` (`SoundEngine.play`) | **7.8x** (saturated) – **32.8x** (warm burst) | `1.2.0` changed refill/cap logic (`Library`-bounded, hit-only refill) |
| `render.gpu.opengl` (`GlTexture`, `GlCommandEncoder`, `VertexArray.Separate`, `1.21.6+`) | sampler block **138.6 → 1.58 ns**; VAO rebind **117.7 → 1.7 ns** | Requires GL 4.3 context |
| `world.heightmap.priming` (`Heightmap.primeHeightmaps`) | **-72.5%/-69.4%** uniform, **-65.2%/-61.6%** mixed; **24.6 KB → 96.5 B/op** | `1.2.0` routes writes through `setHeight` for mod compat |
| `alloc.search_tree` (`SuffixArray`) | **-58.8%..-63.2%** heap (-7.1 MiB at 25k records), **1.14x–1.16x** faster build | Unchanged in `1.2.0` (synthetic JDK 25 run on real packed lists: **1.44x** build at 25k records) |

## Versions
**1.21.11 is the main version** (full patch set and most testing). Other versions carry subsets.

| Era | Minecraft | Loaders |
|---|---|---|
| Modern | `1.16.5` | Fabric |
| Modern | `1.18.2`, `1.19.2`, `1.20–1.20.1` | Fabric, Forge |
| Modern | `1.21–1.21.1`, `1.21.4`, `1.21.6–1.21.8`, `1.21.9–1.21.10`, **`1.21.11`** | Fabric, NeoForge |
| Modern | `26.1–26.1.2`, `26.2`, `26.3`, `26.4` | Fabric, NeoForge |
| Legacy | `1.7.10`, `1.8.9`, `1.12.2` | Forge, Ornithe |

No extra dependencies on modern or Ornithe. Legacy **Forge** builds need a mixin runtime (**UniMixins 1.7.10-0.3.1+** on `1.7.10`, **MixinBooter 11.17+** on `1.8.9`/`1.12.2`).

## Configuration & Compatibility
- Toggle patches in-game (**Mods → Lomka → Configure** via Mod Menu on Fabric/Ornithe, or the built-in mod list on Forge/NeoForge) or in `config/lomka-mixins.properties`. Changes apply after restart.
- Full key lists: [Mixin Configuration](https://github.com/Starlevka/Lomka/wiki/Mixin-Configuration) (`1.16.5–26.4`) · [Mixin Configuration (legacy)](https://github.com/Starlevka/Lomka/wiki/Mixin-Configuration-Legacy) (`1.7.10–1.12.2`).
- Works on client and server, allowed in modpacks, and generally compatible with Sodium, Lithium, Iris, FerriteCore, ModernFix, ImmediatelyFast, and VulkanMod (no guarantees). See the [incompatibilities list](https://github.com/Starlevka/Lomka/wiki/Incompabilities-with-mods).

## Bug reports
Reproduce without Lomka (and with suspect toggles disabled) first, then open an issue on [GitHub Issues](https://github.com/Starlevka/Lomka/issues) with game version, loader, mod list, and log. Please do not report Lomka crashes to other mod authors.

## Credits
Created by Starlev and contributors. Adapted optimizations:
- `ResourceLocation` / `Identifier` string cache — C2ME by ishland (MIT).
- `VecDeltaCodec` zero-delta path — Collections Of Optimizations by Misanthropy (LGPL-3.0).
- `Vec3i` PhiMix hashing — EfficientHashing by ZZZank (LGPL-3.0-only).
- `SectionPos` block iteration — DataStructium by ZZZank (MIT), based on ModernFix by embeddedt (LGPL-3.0).
- Matrix and frustum arithmetic — JOML (MIT).
- `RenderTarget` hardware-blit presentation — Tritium (MIT).
- `Util.timeSource` — Very Many Players (VMP) by ishland (MIT).