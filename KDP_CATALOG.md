# UmamiRoot Samsung KDP / RKP / DEFEX Catalog

This catalog tracks all Samsung GKI 2.0 (`android12-5.10` through `android17-6.18`) **KDP / RKP / DEFEX** kernel modules (`.ko`) and `ksud` builds bundled in or built by **UmamiRoot**.

> **Note:** GitHub **Releases** are reserved exclusively for **UmamiRoot APK** releases. Standalone Samsung KDP `.ko` and `ksud` artifacts are built by their dedicated GitHub Actions workflows and bundled directly inside UmamiRoot (or patched on-device via raw-DEFLATE in-place injection).

---

## Bundled & Supported Samsung KDP Flavors

| Flavor | Upstream Base | Native Engine | Zygisk Implementation | On-Device Deflate Patching | Bundled App Assets | Kernel Patch | CI Workflow |
|---|---|---|---|---|---|---|---|
| **KernelSU Classic** | `tiann/KernelSU` `v3.3.1` | `libexp.so` | External (Zygisk Next / ReZygisk) | Yes (`assets/df/samsung-ko-classic/*.ko`) | `assets/df/ksud-classic/3.3.1-kdp-samsung` | [`kernelsu-classic-v3.3.1-samsung-kdp-rkp-defex.patch`](patches/kernelsu-classic-v3.3.1-samsung-kdp-rkp-defex.patch) | [`build-kernelsu-classic-kdp.yml`](.github/workflows/build-kernelsu-classic-kdp.yml) |
| **KernelSU Next** | `KernelSU-Next/KernelSU-Next` `v3.4.0` / `v3.3.0` | `libexpnext.so` | External (Zygisk Next / ReZygisk) | Yes (`assets/df/samsung-ko/*.ko`) | `assets/df/ksud-next/3.4.0-kdp-samsung`, `3.3.0-s938x-proven` | Upstream KSU Next KDP/DEFEX | Bundled + on-device updater |
| **SukiSU-Nova** | `SukiSU-Nova/SukiSU-Nova` `v3.0.0` | `libexp.so` | **BuiltZygisk** (`NyaZygisk v2.5`, embedded) | Yes (`assets/df/sukisu-nova/*.ko`, +26–41 KB slack) | `assets/df/ksud-sukisu/3.0.0-kdp-samsung` | [`sukisu-nova-samsung-kdp-rkp-defex.patch`](patches/sukisu-nova-samsung-kdp-rkp-defex.patch) | [`build-sukisu-nova-kdp.yml`](.github/workflows/build-sukisu-nova-kdp.yml) |
| **YukiSU** | `Rouyashiki/YukiSU` `v1.9.0` | `libexpnext.so` | **YukiZygisk** (64/32-bit, embedded) | No (`SolidXz` + per-`.ko` SHA-256 table; CI-built) | `assets/df/ksud-yukisu/1.9.0-kdp-samsung` | [`yukisu-samsung-kdp-rkp-defex.patch`](patches/yukisu-samsung-kdp-rkp-defex.patch) | [`build-yukisu-kdp.yml`](.github/workflows/build-yukisu-kdp.yml) |
| **BakaSU** | `BakaSU` | `libexp.so` | External | Yes (via `DfKsudUpdater.runForManager`) | CI artifact (`bakasu-samsung-kdp-bundle`) | [`bakasu-samsung-kdp-rkp-defex.patch`](patches/bakasu-samsung-kdp-rkp-defex.patch) | [`build-bakasu-kdp.yml`](.github/workflows/build-bakasu-kdp.yml) |

---

## Supported GKI 2.0 KMI Matrix (All 8 Built Per Flavor)

Every Samsung KDP workflow compiles and strips (`llvm-strip -d`) all 8 GKI 2.0 KMIs inside `ghcr.io/ylarod/ddk-min:<kmi>-20260828` containers and verifies `ksu_samsung_kdp_init`, `ksu_samsung_defex_init`, and `ksu_samsung_rkp_init` via `llvm-nm`:

- `android12-5.10_kernelsu.ko`
- `android13-5.10_kernelsu.ko`
- `android13-5.15_kernelsu.ko`
- `android14-5.15_kernelsu.ko`
- `android14-6.1_kernelsu.ko`
- `android15-6.6_kernelsu.ko`
- `android16-6.12_kernelsu.ko`
- `android17-6.18_kernelsu.ko`

---

## How On-Device Deflate Injection Works vs. YukiSU SolidXz

- **Rust `ksud` flavors (`KernelSU Classic`, `KernelSU Next`, `SukiSU-Nova`, `BakaSU`, `RKSU/WildKSU`, `KowSU`):**
  Upstream `ksud` embeds each `*_kernelsu.ko` as an individual raw-DEFLATE (`wbits=-15`) stream via `rust-embed`. UmamiRoot's `DfKsudUpdater` downloads the latest official upstream `ksud`, scans every raw-DEFLATE stream, classifies each KMI via reference `.ko` SHA-256 hashes, compresses our matching Samsung KDP `.ko` module, injects it in-place into the original slot, and re-scans to verify zero corruption.
- **YukiSU (`SolidXz` + SHA-256):**
  YukiSU's C++ `ksud` packs all 8 `.ko` modules into a single solid XZ archive (`asset_lkm_pack_xz`) with compiled-in per-`.ko` SHA-256 hashes (`embed_assets.py`). Because any in-place byte edit invalidates those hashes, UmamiRoot bundles our CI-compiled `1.9.0-kdp-samsung` `ksud` directly (containing all 8 Samsung-KDP YukiSU `.ko` modules + `ksuinit` + all 8 `YukiZygisk` binaries).

---

## Downloading Standalone Artifacts

To grab standalone `.ko` modules or `ksud` binaries without installing the APK, open the **Actions** tab on `Hazystrider/UmamiRoot` and download the bundle artifact from the latest green run of the corresponding workflow above (or trigger `workflow_dispatch` with `publish_release: false`).
