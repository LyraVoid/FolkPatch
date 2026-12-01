# FolkZygisk upstream provenance

FolkZygisk is FolkPatch's built-in adaptation of ReZygisk. Upstream source and
contributor notices are retained; this directory does not contain Zygisk Next.

External provider recognition uses module IDs, not display names. Zygisk Next,
NeoZygisk and NyaZygisk share `zygisksu`; ReZygisk uses `rezygisk`, OnyxZygisk
uses `onyxzygisk`, and YukiZygisk uses `yukizygisk`
([module.prop](https://github.com/Rouyashiki/YukiZygisk/blob/main/module/module.prop)).
BreZygisk builds under ReZygisk's `rezygisk` ID and also recognises its legacy
`brezygisk` module directory
([customize.sh](https://github.com/rrr333nnn333/BreZygisk/blob/main/module/src/customize.sh)).
NyaZygisk's ID is declared in
https://github.com/HSSkyBoy/NyaZygisk/blob/master/build.gradle.kts. No NyaZygisk
code is imported by this integration.

## Pinned sources

- ReZygisk: https://github.com/PerformanC/ReZygisk
  commit `5b0a02bd92b42382c1ffb42b555df54968c802dd`.
  Imported loader, zygiskd, common.mk, LICENSE and NOTICE.
- CSOLoader: https://github.com/ThePedroo/CSOLoader
  commit `3762c529854666df067c29d0102e6baf5b5af2ab`.
  Vendored under loader/src/external/csoloader with its AGPLv3 LICENSE.
- PLTI: https://github.com/PerformanC/PLTI
  commit `3e7cc55d321e905df92ecba5fffc457b290468b0`.
  Vendored under loader/src/external/plti with its BSD-3-Clause LICENSE.
  Some source comments additionally attribute AGPL code to CSOLoader.

Original authors include The PerformanC Organization and ThePedroo; see
individual source headers and the upstream repositories for contributions.
No copyright notices have been replaced with FolkPatch attribution.

## Retained license terms

ReZygisk's LICENSE contains GPLv3 while NOTICE says AGPLv3-or-later.
Both files are preserved verbatim, not silently rewritten. CSOLoader is AGPLv3.
Do not advertise the combined engine as GPL-only. FolkPatch retains both license
texts and all original notices; release approval does not rewrite upstream terms
or claim that the discrepancy was resolved by upstream. Binary releases must
provide matching modified source, vendored dependencies and build instructions.
FolkPatch modifications recorded below were made on 2026-12-01.

## FolkPatch modifications

- Added a standalone engine-only build and staging target. It does not install a
  module, run an installer or start injection.
- Centralized built-in engine paths in include/folkzygisk_paths.h and moved
  sockets/state to `/data/adb/ap/.zygisk`. Daemon/tracer launch paths are
  absolute under `/data/adb/ap/bin/folkzygisk`.
- Removed the KernelSU and Magisk root backends. FolkPatch is the only supported
  implementation; its daemon is `/data/adb/apd` and its working directory is
  `/data/adb/ap`.
- Replaced the APatch package-configuration reader with a FolkPatch reader for
  `/data/adb/ap/package_config` (six-column CSV with header). Shared-UID and
  multi-user entries compare application IDs, and an empty or missing file means
  "no per-app profiles". The manager package defaults to FolkPatch's real
  application ID `me.yuki.folk` and honours `/data/adb/ap/manager_package`.
- Removed module.prop rewriting. The monitor atomically publishes mode-0600
  schema-v1 state.json with boot ID, monitor PID/start ticks, readiness and
  per-ABI daemon/zygote identity and injection acknowledgements. Injection flags
  reset on a new zygote or daemon exit; acknowledgements include the socket peer
  PID and must match the currently observed zygote.
- Removed the KernelSU kernel-umount ownership query. FolkPatch does not claim
  kernel umount ownership here; the userspace denylist path stays authoritative.
- Readiness is published only after init tracing and both event listeners are
  registered. The apd startup step provides runtime directory ownership/labeling,
  single-monitor locking, bounded readiness waiting and liveness validation.
- The monitor holds a lifetime flock and does not inherit it across exec. Startup
  clears stale runtime artifacts while preserving and checking the monitor lock
  inode, detaches the child session and cgroup before exec, and applies the
  built-in SELinux policy. Socket binding removes the stale socket under that lock.
- Changes affect the next boot, never restart zygote automatically.

## Native build

```sh
make -C folkzygisk BUILD_TYPE=release ARCHS="arm64-v8a armeabi-v7a" \
  NDK_PATH="$ANDROID_HOME/ndk/29.0.14206865"
```

Output: build/stage/release/<abi>/{bin,lib64|lib}. Each ABI is staged separately.
Override NDK_PATH to an installed Android NDK.

## Asset packaging

`package.py` validates and combines arm64-v8a/armeabi-v7a for aarch64, or
x86_64/x86 for x86_64. It preserves the notices and refuses existing destinations.
No RISC-V engine exists; never package a different architecture as a substitute.

```sh
python3 folkzygisk/package.py \
  --stage path/to/build/stage/release \
  --target aarch64 --assets path/to/apd/assets
```

Generated packages are embedded by apd's RustEmbed; Gradle and CI run the same
make + package.py sequence before cargo builds apd.

## Explicit engine installation

`apd zygisk install-engine` installs a complete embedded ABI pair and license
texts into immutable SHA-256-addressed folkzygisk-versions directories. It checks
existing contents and atomically switches the folkzygisk symlink only after
installation and SELinux labeling. Older versions are retained; there is no
automatic garbage collection or legacy-directory replacement. Installation is
refused while a validated monitor is alive or startup was attempted this boot,
since running daemons resolve libraries through the engine path. It does not
change provider selection or launch injection.

## External provider precedence

Provider recognition drives the display and the built-in engine's boot
step-aside: the Manager names a known external implementation (`zygisksu`,
`zygisknext`, `rezygisk`, `neozygisk`, `shirokozygisk`, `onyxzygisk`,
`yukizygisk`, `brezygisk`) in the home row and the FolkZygisk settings summary,
and `post-fs-data` lets it win.
Recognition never blocks installation, activation or uninstallation of any
module. Module operations run the same commands as ordinary FolkPatch module
management and take no Zygisk lock, so a module archive installs whether or not
it registers the Zygisk API.

An active external provider wins. `post-fs-data` reads the provider set before
touching the boot guard and returns early, so yielding consumes no startup
attempt and cannot latch startup protection. `services` returns early in the
same case and reports no built-in health; the settings summary then shows the
step-aside line rather than an injection state. The next-boot configuration is
left untouched, so removing or disabling the external provider lets the built-in
engine resume on the following boot without re-enabling anything. Only a module
ID from the recognized list is treated as a provider, so a provider built under
another ID would not be detected and both engines would inject.

`apd zygisk enable` writes `enabled: true` and nothing else. It never creates
`disable` markers on provider modules; when a provider is present it reports that
the provider takes precedence and the built-in engine will step aside.

## Kernel unmount coordination

FolkPatch does not expose a kernel-umount ownership query to this engine. The
injector therefore keeps the userspace denylist/unmount path authoritative for
every process, including isolated services, and explicit plugin
FORCE_DENYLIST_UNMOUNT requests still use that path. No feature or app profile is
changed.
