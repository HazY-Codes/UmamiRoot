# Changelog

All notable changes to **UmamiRoot** are documented in this file.
Versioning follows [Semantic Versioning](https://semver.org/) (`MAJOR.MINOR.PATCH`).

## [6.3.7] - 2026-12-08

### Added
- Bundled all 8 **BakaSU** Samsung KDP/RKP/DEFEX GKI 2.0 `.ko` modules (`android12-5.10` through `android17-6.18`) in `assets/df/samsung-ko-bakasu/` and wired `DfKsudUpdater.runThirdPartyManager` to inject BakaSU's own Samsung-KDP `.ko` modules automatically on-device.

## [6.3.6] - 2026-12-04

### Fixed
- **Splash-screen freeze on launch (`MainActivity.kt`, `RootEngine.kt`):** Moved `engine.initialize()`, bundled asset MD5 checks, profile listing, and `su -c id` probes off the main UI thread into `Dispatchers.IO` so `setContent {}` renders immediately without hanging on the Android splash screen.
- **Non-blocking `rootAlive()` (`RootEngine.kt`):** Fast-paths via `BootRootState.isRootedThisBoot()` before spawning `su`, redirects stderr, reduces timeout to 2s, and uses `destroyForcibly()` so a stuck `su` process can never deadlock startup.

## [6.3.5] - 2026-12-04

### Fixed
- **YukiSU `ksud exited with error` (`DFBridge.java`):** Routed `yukisu` through `libexpnext.so` (plain `late-load` without `--ro-partitions` or `--soft-reboot`), fixing immediate CLI rejection by YukiSU `v1.9.0` `ksud`.

### Added
- Bundled YukiSU `v1.9.0` Samsung KDP + Kasumi + `YukiZygisk` `ksud` directly into `assets/df/ksud-yukisu/1.9.0-kdp-samsung`.
- Added [`KDP_CATALOG.md`](./KDP_CATALOG.md) cataloging all Samsung KDP/RKP/DEFEX `.ko` modules and `ksud` builds separately from GitHub Releases.
- Added [`.github/workflows/release-umamiroot.yml`](./.github/workflows/release-umamiroot.yml) so GitHub Releases publishes **UmamiRoot APKs** exclusively (KDP workflows now upload as CI artifacts instead of cluttering Releases).

### Changed
- **Unified raw-DEFLATE scan + in-place Samsung KDP `.ko` injection (`DfKsudUpdater.kt`):**
  - **SukiSU-Nova:** Now pulls official upstream `SukiSU-Nova/SukiSU-Nova` `ksud` (preserving official `BuiltZygisk`, `ksuinit`, etc.) and patches all 8 embedded raw-DEFLATE `.ko` slots in-place with our refreshed `assets/df/sukisu-nova/*.ko` Samsung KDP/RKP/DEFEX modules (from `sukisu-kdp-20261204-045649`), verified with +26–41 KB deflate slack on every KMI.
  - **KernelSU Classic:** Refreshed `assets/df/samsung-ko-classic/*.ko` from `ksu-v3.3.1-kdp-20261203-171548` (with `selinux_hide` RKP kprobe fallback) for on-device deflate-patching.
  - **Third-party Rust managers (`BakaSU`, `RKSU/WildKSU`, `KowSU`):** Unconditionally scan embedded raw-DEFLATE `.ko` slots for `ksu_samsung_kdp_init` / `ksu_samsung_defex_init` symbols and apply in-place Samsung KDP `.ko` injection whenever missing (instead of blindly trusting release filename tags).
  - **YukiSU (`SolidXz` + SHA-256):** Added `SolidXz` magic verification in `runYukisu` (YukiSU C++ `ksud` packs LKMs into a single SHA-256-verified XZ stream rather than raw-DEFLATE, so it uses our bundled/CI-built Samsung KDP + `YukiZygisk` binary).

## [6.3.4] - 2026-12-04

### Added
- **YukiSU (`build-yukisu-kdp.yml`):** Built and embedded `ksuinit` + all 8 `YukiZygisk` payload binaries (`zygiskd64`, `zygiskd32`, `libzygisk64.so`, `libzygisk32.so`, `libyloader64.so`, `libyloader32.so`, `libyukizncore64.so`, `libyukizncore32.so`) into `ksud-yukisu-samsung-kdp-aarch64` alongside all 8 Samsung-KDP `*_kernelsu.ko` modules.
- **SukiSU-Nova (`build-sukisu-nova-kdp.yml`):** Extracted and embedded all 6 official `BuiltZygisk` (`NyaZygisk v2.5`) assets (`zygiskd`, `zygisk-ptrace`, `libzygisk.so`, `libzygisk32.so`, `zygisk-sepolicy.rule`, `zygisk-module.prop`) into `ksud-sukisu-nova-samsung-kdp-aarch64`.

### Changed
- Replaced the temporary private-signed `3.3.1-65+ (backslashxx)` Classic profile with our official `tiann/KernelSU` **`3.3.1 (Samsung KDP)`** (`3.3.1-kdp-samsung`) profile so official `me.weishu.kernelsu` recognizes it immediately with zero signature mismatch.

## [6.3.3] - 2026-12-02

### Fixed
- **YukiSU Samsung KDP patch (`patches/yukisu-samsung-kdp-rkp-defex.patch`):** Patched all remaining raw `commit_creds` / `put_cred` call sites (`escape_to_root_for_init`, `escape_to_root_for_adb_root`, and `init.c` error paths) to route through `ksu_commit_creds` / `ksu_put_cred` + `ksu_samsung_defex_sync_current()`, verified cleanly against `Rouyashiki/YukiSU` `v1.9.0`.
- **YukiSU late-load CLI compatibility (`DFBridge.java`):** Automatically suppressed `--soft-reboot` for the `yukisu` flavor (YukiSU `v1.9.0` `ksud late-load` rejects `--soft-reboot`).
- **SukiSU-Nova bundled KDP `.ko` path (`DfKsudUpdater.kt`):** Fixed `KO_ASSET_DIR_SUKISU` from `df/samsung-ko-sukisu` to `df/sukisu-nova` so upstream SukiSU-Nova updates patch with real SukiSU-Nova KDP `.ko` modules instead of skipping them.

## [6.3.2] - 2026-12-02

### Fixed
- Tracked the active native library (`libexp.so` vs `libexpnext.so`) in `DFBridge.load` and automatically restarted into a clean process when switching between KernelSU Next and Classic/other flavors after an engine run, preventing stale `libexp.so` from running against KernelSU Next `ksud` binaries.
- Persisted `ksuFlavor` synchronously (`commit()`) in `RootEngine` so the newly selected flavor is preserved across automatic restarts.

## [6.3.1] - 2026-12-02

### Added
- Bundled `backslashxx`'s **`3.3.1-65+ (backslashxx)`** Classic KernelSU (`me.weishu.kernelsu`) `ksud` profile (`assets/df/ksud-classic/3.3.1-65-backslashxx`) with Samsung KDP + ARM64 branch-link callsite patching (`selinux_hide` + `avc_spoof`) in `KsudClassicProfiles`.

### Fixed
- Automatically suppressed `--soft-reboot` in `DFBridge.run()` for Classic KernelSU profiles that removed `--soft-reboot` from `ksud late-load` (preventing immediate CLI argument exit on `v3.3.1-65+`).

## [6.3.0] - 2026-11-28

### Added
- Manager-aware `DfKsudUpdater.runForManager`: the top **Update ksud** button now pulls the selected kernel manager's `ksud` (KernelSU, KernelSU Next, SukiSU-Nova, YukiSU, BakaSU, RKSU/WildKSU, KowSU) and applies the same raw-DEFLATE scan, reference `.ko` hash classification, in-place Samsung KDP+DEFEX blob injection, and re-scan verification as KernelSU Next.
- Dynamic button & progress sheet titles reflecting the selected kernel manager.

## [6.2.1] - 2026-11-28

### Fixed
- Restored the proven single-load `libexp.so` / `libexpnext.so` native loader in `DFBridge.load` while keeping 4-flavor `ksud` staging and one-tap `DfKsudUpdater` fetching intact.

### Changed
- Switched the button inside **Kernel manager** (`KernelManagerCard`) from a duplicate `ksud` fetch to **Download `<Manager>` APK** (`ManagerReleaseFetcher.fetchLatestManagerApk`), downloading the official arm64/universal release APK from GitHub and launching the Android installer via `FileProvider`.

## [6.2.0] - 2026-11-28

### Added
- **YukiSU** flavor wiring in the 2×2 `FlavorSwitch` (`KernelSU` | `KSU Next` / `SukiSU-Nova` | `YukiSU`), `YukisuProfiles.kt`, and `DfKsudUpdater.Flavor.YUKISU` (targets `yukisu-kdp-*` releases on `Hazystrider/UmamiRoot` with upstream `Rouyashiki/YukiSU` fallback and isolated release matching).
- `DFBridge.load("yukisu")` with safe `libexpyukisu.so` → `libexp.so` fallback and `YukisuProfiles` staging.
- GKI 2.0 (`5.10`–`6.18`) supported models & kernel compatibility table in `README.md`.
- Unit tests covering `YukisuProfiles` ID parsing and isolated SukiSU-Nova vs YukiSU release asset selection.

## [6.1.0] - 2026-11-27

### Added
- First-class **SukiSU-Nova** flavor tab alongside **KernelSU** and **KSU Next** in the 3-way `FlavorSwitch`.
- Bundled Samsung KDP/RKP/DEFEX SukiSU-Nova profile (`assets/df/ksud-sukisu/3.0.0-kdp-samsung`, from `sukisu-kdp-20261127-030955`).
- Unified one-tap SukiSU-Nova updater in `DfKsudUpdater` (pulls Samsung KDP releases from `Hazystrider/UmamiRoot`, with upstream `SukiSU-Nova/SukiSU-Nova` fallback + byte-equality deduplication).
- `libexpsukisu.so` native library loading in `DFBridge.load(String flavor)` and `DfEngine`.
- UniMount-inspired Cool Slate + Jade Mint theme (`umamiDarkColorScheme` / `umamiLightColorScheme` + synced XML colors).
- Custom hero SVG banner (`assets/banner.svg`) and rewritten `README.md`.
- Unit tests for SukiSU-Nova profile ID parsing and release asset selection.

### Fixed
- `ManagerReleaseFetcher` now scans up to 10 GitHub releases for a selectable `ksud` asset so APK-only releases do not block updates.

## [6.0.0] - 2026-11-26

### Added
- Initial UmamiRoot V6 base on top of UniRoot with custom adaptive Jade Mint ghost-unlock icon.
- KernelSU 3.4.0 alignment with `shedowe19`, rewired device identification extended to Galaxy Note 20, and soft-reboot root state persistence without `su` permissions.
- SukiSU-Nova Samsung KDP/RKP/DEFEX kernel patch and automated GitHub Actions build workflow (`build-sukisu-nova-kdp.yml`).
