# Contributing to Lomka

Lomka supports modern Minecraft builds and separate legacy Forge and Ornithe builds. Check [existing issues](https://github.com/Starlevka/Lomka/issues) before starting work.

## Reporting issues

Use an issue template in `.github/ISSUE_TEMPLATE/` and include:

- The Lomka version, Minecraft version and loader.
- Steps to reproduce, including the expected and actual result.
- `logs/latest.log` and the crash report, if one was generated.
- For performance issues, a profile or measurements with the test conditions.
- For compatibility issues, the mod list and the settings that affect the problem.

Try the same scenario without Lomka. You can disable individual patches in the in-game settings or in `config/lomka-mixins.properties`; restart Minecraft after changing them.

## Development setup

The modern builds use Stonecutter. `1.21.11-fabric` is the active source version; `settings.gradle.kts` lists the build variants. The Gradle daemon uses JDK 25, configured by `org.gradle.java.home` in `gradle.properties`. Change that path to match your installation. Gradle selects the Java toolchain for each variant.

```bash
./gradlew :1.21.11-fabric:build  # one modern variant
./gradlew buildAllVariants      # all modern variants
./gradlew :1.20.1-forge:runClient
./gradlew licenseHeaders
```

Modern binaries are written to `versions/<version>-<loader>/build/libs/`. `buildAllVariants` also collects them under `build/libs/<version>-<loader>/`. Use the remapped binary JAR for game testing, not a development or sources JAR.

Legacy builds live under `legacy/`. Forge 1.7.10 and 1.8.9 need JDK 8; pass its path with `-PlomkaJdk8=<path>` or set `LOMKA_JDK8`. Their checked-in wrappers are Windows batch files, so the `buildLegacy` aggregate below is for Windows.

```bash
./gradlew -p legacy buildLegacy                        # all three Forge legacy builds
./gradlew -p legacy/legacy-ornithe-1.12.2 build       # one Ornithe build
```

Run the Ornithe command for `1.7.10` and `1.8.9` as well when the change affects them. Legacy binaries are in the corresponding `legacy/legacy-<loader>-<version>/build/libs/` directory.

## Project layout

- `src/main`: modern source and resources.
- `src/stonecutter`: modern mixin, access widener and access transformer templates.
- `src-legacy/main`: Forge 1.7.10–1.12.2 source and resources.
- `src-ornithe/main`: Ornithe 1.7.10–1.12.2 source and resources.
- `buildSrc` and `stonecutter.gradle.kts`: modern build logic.
- `legacy/` and `gradle/preprocess.gradle`: legacy builds and preprocessing.
- `wiki/`: mixin configuration reference for both source trees.

Modern Java files use Stonecutter conditions such as `//? if >=1.21 {`. Register each modern mixin in `src/stonecutter/lomka.mixins.json5` with the correct version and side; unlisted mixins are excluded from compilation. Legacy files use `//$ if` gates and have their mixin configuration generated from the applicable files. Check the mappings for each loader: Forge legacy and Ornithe use different names.

Obtain Minecraft sources through the target loader's development tools or a local decompiler. Inspect the affected versions and methods before changing shared code. Do not commit Minecraft JARs, decompiled game code or local paths.

## Performance and compatibility

Explain where the changed code runs and how you measured it. Compare with vanilla using representative inputs, and check edge cases and ordering when applicable. Include benchmark conditions and limitations; an isolated microbenchmark does not establish an FPS or TPS gain.

Check other mods that patch the same method. An `@Overwrite` can remove their injection targets, and changing priority alone does not guarantee compatibility. Preserve the original behavior or document any intended difference. Test the affected loaders and versions, and describe which builds and runtime checks you ran.

AI-assisted contributions are welcome. Review and test the result against the relevant sources, and mention AI assistance in the pull request.

## Mixin and configuration conventions

- Add an English Javadoc `@author` and `@reason` to overwritten methods. Keep existing attribution when modifying a patch.
- Explain non-obvious injection anchors and version gates in comments. Add the LGPL header to new Java files; `licenseHeaders` is also run during modern compilation.
- Place reusable code outside the configured mixin package. Credit adapted code and include the required license notice.
- Update the relevant mixin configuration reference and menu text when adding or renaming a toggle.
- The config plugin runs early and must not import Minecraft classes. Missing settings use the built-in defaults: `MixinParticleUtilsMutable` is disabled by default; other current modern patches are enabled unless compatibility rules defer them. Legacy defaults are enabled.

See [modern configuration](wiki/Mixin-Configuration.md) and [legacy configuration](wiki/Mixin-Configuration-Legacy.md) for keys and version coverage.

## Pull requests

1. Fork the repository and create a branch from `dev`.
2. Keep the change focused and add an entry to `CHANGELOG.md` for modern builds or `CHANGELOG_LEGACY.md` for legacy Forge and Ornithe.
3. Run the relevant builds and tests. For rendering or network changes, include an in-game check when possible and identify anything you could not test.
4. Open a pull request against `dev`. Describe the change, its measurements and known compatibility limits; link related issues.

The version is defined in `stonecutter.properties.toml` for modern builds and in the legacy build configuration for legacy builds. Releases are published by the maintainer.

## Conduct and license

Be respectful in issues, pull requests and discussions. The project follows the spirit of the [Contributor Covenant 2.0](https://www.contributor-covenant.org/version/2/0/code_of_conduct.html). Report conduct concerns to the maintainers through the repository; request a private contact if needed.

Contributions are licensed under [LGPL-3.0-only](LICENSE). Preserve attribution and license notices for code adapted from other projects.
