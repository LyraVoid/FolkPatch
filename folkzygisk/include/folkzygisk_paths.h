/* FolkPatch built-in Zygisk engine paths.
 *
 * Derived from ReZygisk (The PerformanC Organization); upstream copyright and
 * license notices remain in LICENSE/NOTICE and the vendored dependency
 * license texts under loader/src/external/.
 */
#ifndef FOLKZYGISK_PATHS_H
#define FOLKZYGISK_PATHS_H

#define FOLKZYGISK_ENGINE_DIR "/data/adb/ap/bin/folkzygisk"
#define FOLKZYGISK_RUNTIME_DIR "/data/adb/ap/.zygisk"
#define FOLKZYGISK_STATE_FILE FOLKZYGISK_RUNTIME_DIR "/state.json"
#define FOLKZYGISK_MONITOR_LOCK FOLKZYGISK_RUNTIME_DIR "/monitor.lock"
#define FOLKZYGISK_DAEMON_BASE FOLKZYGISK_ENGINE_DIR "/bin/zygiskd"
#define FOLKZYGISK_TRACER_BASE FOLKZYGISK_ENGINE_DIR "/bin/zygisk-ptrace"

#endif
