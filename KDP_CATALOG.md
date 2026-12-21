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
| **YukiSU** | `Rouyashiki/YukiSU` `main` (`bc562164`, `10861/UAPI 7`) + `v1.9.0` (`a66faee7`, `10745/UAPI 6`) | `libexpnext.so` | **YukiZygisk** (64/32-bit + kernel hooks, embedded) | No (`SolidXz` + per-`.ko` SHA-256 table; CI-built) | `assets/df/ksud-yukisu/1.9.0.10861-kdp-samsung` (default, UAPI 7), `1.9.0-uapi6-kdp-samsung` (UAPI 6) | [`yukisu-samsung-kdp-rkp-defex.patch`](patches/yukisu-samsung-kdp-rkp-defex.patch) | [`build-yukisu-kdp.yml`](.github/workflows/build-yukisu-kdp.yml) |
| **BakaSU** | `BakaSU` | `libexp.so` | External | Yes (`assets/df/samsung-ko-bakasu/*.ko`) | `assets/df/samsung-ko-bakasu/*.ko` + CI bundle | [`bakasu-samsung-kdp-rkp-defex.patch`](patches/bakasu-samsung-kdp-rkp-defex.patch) | [`build-bakasu-kdp.yml`](.github/workflows/build-bakasu-kdp.yml) |

---

## Supported GKI 2.0 KMI Matrix (All 8–9 Built Per Flavor)

Every Samsung KDP workflow compiles and strips (`llvm-strip -d`) all GKI 2.0 KMIs inside `ghcr.io/ylarod/ddk-min:<kmi>-<ddk_release>` containers (`20261202` for YukiSU's 9-KMI matrix with split Android 17 KMI generations; `20260828` for 8-KMI flavors) and verifies `ksu_samsung_kdp_init`, `ksu_samsung_defex_init`, and `ksu_samsung_rkp_init` via `llvm-nm`:

- `android12-5.10_kernelsu.ko`
- `android13-5.10_kernelsu.ko`
- `android13-5.15_kernelsu.ko`
- `android14-5.15_kernelsu.ko`
- `android14-6.1_kernelsu.ko`
- `android15-6.6_kernelsu.ko`
- `android16-6.12_kernelsu.ko`
- `android17-6.18_kernelsu.ko` (or `android17-6.18-kg5_kernelsu.ko` + `android17-6.18-kg6_kernelsu.ko` for YukiSU UAPI 7)

---

## How On-Device Deflate Injection Works vs. YukiSU SolidXz

- **Rust `ksud` flavors (`KernelSU Classic`, `KernelSU Next`, `SukiSU-Nova`, `BakaSU`, `RKSU/WildKSU`, `KowSU`):**
  Upstream `ksud` embeds each `*_kernelsu.ko` as an individual raw-DEFLATE (`wbits=-15`) stream via `rust-embed`. UmamiRoot's `DfKsudUpdater` downloads the latest official upstream `ksud`, scans every raw-DEFLATE stream, classifies each KMI via reference `.ko` SHA-256 hashes, compresses our matching Samsung KDP `.ko` module, injects it in-place into the original slot, and re-scans to verify zero corruption.
- **YukiSU (`SolidXz` + SHA-256):**
  YukiSU's C++ `ksud` packs all embedded `.ko` modules into a single solid XZ archive (`asset_lkm_pack_xz`) with compiled-in per-`.ko` SHA-256 hashes (`embed_assets.py`). Because any in-place byte edit invalidates those hashes, UmamiRoot bundles our CI-compiled `1.9.0.10861-kdp-samsung` (UAPI 7, 9 KMIs including `android17-6.18-kg5`/`kg6` + `CONFIG_KSU_YUKIZYGISK=y` + `ksuinit` + all 8 `YukiZygisk` binaries) alongside `1.9.0-uapi6-kdp-samsung` (UAPI 6 release fallback).

---

## How We Fixed the Samsung KDP `commit_creds` Workaround (Beyond `backslashxx` `7597d55`)

On Samsung GKI 2.0 kernels, **KDP (Kernel Data Protection)** places `struct cred` in EL2 hypervisor-protected read-only memory (`ro_cred`) with separate refcount (`kdp_usecount`) and page-table (`kdp_assign_pgd`) tracking. Calling stock `commit_creds(prepare_creds())` or `put_cred()` from an LKM fails KDP checks or panics the kernel.

1. **Workqueue KDP Credential Install (`samsung_kdp.c` / `ksu_samsung_kdp.h`):**
   - Resolves `prepare_ro_creds`, `kdp_assign_pgd`, `kdp_usecount_sub_and_test` (`6.12+`) / `kdp_usecount_dec_and_test` (`<6.12`), and `inc_rlimit_ucounts` / `dec_rlimit_ucounts` via `kallsyms`, gated behind `DEFINE_STATIC_KEY_FALSE(ksu_samsung_kdp_key)` (zero overhead on non-Samsung kernels).
   - Dispatches `samsung_kdp_commit_worker` on a kernel workqueue so `prepare_ro_creds()` runs from a KDP-trusted kernel worker context, installs the `ro_cred` onto the target task, and calls `kdp_assign_pgd()`.
   - Routes cred releases through `ksu_put_cred()` so KDP refcounts never underflow.
2. **Patched Every Remaining Raw `commit_creds()` / `put_cred()` Site:**
   - `backslashxx`'s `7597d55` only hooked `escape_with_root_profile()` in `app_profile.c`. We patched all remaining raw sites (`escape_to_root_for_init` in `app_profile.c`, `escape_to_root_for_adb_root` in `selinux.c`, `ksu_cred` cleanup/error paths in `init.c`, and running-process cred release in `tp_marker.c`) plus `abort_creds(cred)` error handling on failure.
3. **Samsung DEFEX Sync (`samsung_defex.c`):**
   - Paired every `ksu_commit_creds()` with `ksu_samsung_defex_sync_current()` so Samsung's `task_defex_enforce` doesn't kill escalated `su` or root helper processes.
4. **Samsung RKP / EL2 Fallback (`samsung_rkp.c` + `CONFIG_KSU_SAMSUNG_NO_PATCH_TEXT=y`):**
   - Disabled EL2-forbidden text writes and routed syscall hooks, `selinux_hide`, and `mount_hide` through `kprobes` when RKP write-protects the syscall dispatcher slot.
5. **Userspace `ksud late-load` CLI Flag Compatibility (`DFBridge.java`):**
   - Newer `ksud` builds (`YukiSU v1.9.0`, `backslashxx` `v3.3.1-65+`) removed `--soft-reboot` and `--ro-partitions` from `late-load`. Routing YukiSU through `libexpnext.so` (plain `late-load`) eliminated immediate `5. ksud exited with error` failures.

---

## Downloading Standalone Artifacts

To grab standalone `.ko` modules or `ksud` binaries without installing the APK, open the **Actions** tab on `HazY-Codes/UmamiRoot` and download the bundle artifact from the latest green run of the corresponding workflow above (or trigger `workflow_dispatch` with `publish_release: false`).
