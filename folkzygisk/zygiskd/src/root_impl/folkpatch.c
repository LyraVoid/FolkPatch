#include <stdlib.h>
#include <string.h>
#include <ctype.h>
#include <errno.h>

#include <sys/stat.h>
#include <unistd.h>

#include "../utils.h"
#include "common.h"

#include "folkpatch.h"

/* The daemon binary path is the FolkPatch contract (APApplication.APD_PATH).
 * Version gating is intentionally absent: FolkPatch's versionCode is derived
 * from git and is not comparable to APatch's MIN_APATCH_VERSION. */
#define FOLKPATCH_BIN "/data/adb/apd"
#define FOLKPATCH_DIR "/data/adb/ap"
#define FOLKPATCH_PACKAGE_CONFIG "/data/adb/ap/package_config"
#define FOLKPATCH_MANAGER_PACKAGE_FILE "/data/adb/ap/manager_package"
#define FOLKPATCH_MANAGER_PACKAGE "me.yuki.folk"

void folkpatch_get_existence(struct root_impl_state *state) {
  struct stat info;
  if (stat(FOLKPATCH_BIN, &info) != 0 || !S_ISREG(info.st_mode)
      || (info.st_mode & (S_IXUSR | S_IXGRP | S_IXOTH)) == 0) {
    state->state = Inexistent;

    return;
  }

  if (stat(FOLKPATCH_DIR, &info) != 0 || !S_ISDIR(info.st_mode)) {
    state->state = Inexistent;

    return;
  }

  state->state = Supported;
}

struct package_config {
  char *process;
  uid_t uid;
  bool root_granted;
  bool umount_needed;
};

struct packages_config {
  struct package_config *configs;
  size_t size;
};

static void free_package_config(struct packages_config *restrict config) {
  for (size_t i = 0; i < config->size; i++) {
    free(config->configs[i].process);
  }

  free(config->configs);
  config->configs = NULL;
  config->size = 0;
}

static char *trim(char *text) {
  while (*text == ' ' || *text == '\t') text++;

  char *end = text + strlen(text);
  while (end > text && (end[-1] == '\n' || end[-1] == '\r' || end[-1] == ' ' || end[-1] == '\t')) {
    *--end = '\0';
  }

  return text;
}

/* FolkPatch writes a six-column CSV with a header:
 *   pkg,exclude,allow,uid,to_uid,sctx
 * Older/partial files may be empty (the manager creates the file with
 * `touch`). An empty or missing file means "no per-app profiles"; a malformed
 * line is skipped instead of discarding every other profile. */
static bool parse_package_config(struct packages_config *restrict config) {
  config->configs = NULL;
  config->size = 0;

  FILE *fp = fopen(FOLKPATCH_PACKAGE_CONFIG, "r");
  if (fp == NULL) {
    if (errno != ENOENT) {
      LOGW("Failed to open FolkPatch package_config: %s", strerror(errno));
    }

    return true;
  }

  char *line = NULL;
  size_t capacity = 0;
  ssize_t length;
  bool first_line = true;

  while ((length = getline(&line, &capacity, fp)) != -1) {
    char *record = trim(line);
    if (*record == '\0') continue;

    if (first_line) {
      first_line = false;
      if (strncmp(record, "pkg,", 4) == 0) continue;
    }

    char *save_ptr = record;
    const char *pkg = strsep(&save_ptr, ",");
    const char *exclude = strsep(&save_ptr, ",");
    const char *allow = strsep(&save_ptr, ",");
    const char *uid_text = strsep(&save_ptr, ",");

    if (pkg == NULL || exclude == NULL || allow == NULL || uid_text == NULL) {
      LOGW("Skipping malformed FolkPatch package_config line");

      continue;
    }

    pkg = trim((char *)pkg);
    exclude = trim((char *)exclude);
    allow = trim((char *)allow);
    uid_text = trim((char *)uid_text);

    if (*pkg == '\0' || (*exclude != '0' && *exclude != '1')
        || (*allow != '0' && *allow != '1')) {
      continue;
    }

    char *uid_end = NULL;
    errno = 0;
    unsigned long parsed_uid = strtoul(uid_text, &uid_end, 10);
    if (errno != 0 || uid_end == uid_text) continue;

    struct package_config *tmp = realloc(config->configs, (config->size + 1) * sizeof(struct package_config));
    if (tmp == NULL) {
      LOGW("Failed to grow FolkPatch package_config list");

      break;
    }
    config->configs = tmp;

    config->configs[config->size].process = strdup(pkg);
    if (config->configs[config->size].process == NULL) break;

    config->configs[config->size].uid = (uid_t)parsed_uid;
    config->configs[config->size].root_granted = *allow == '1';
    config->configs[config->size].umount_needed = *exclude == '1';
    config->size++;
  }

  free(line);
  fclose(fp);

  return true;
}

/* A package can have one profile per Android user, so the same application ID
 * may appear with different user prefixes (10xxx). Prefer an exact UID match
 * and only then fall back to the application ID. */
static struct package_config *find_config(struct packages_config *restrict config, uid_t uid) {
  for (size_t i = 0; i < config->size; i++) {
    if (config->configs[i].uid == uid) return &config->configs[i];
  }

  for (size_t i = 0; i < config->size; i++) {
    if (APP_ID(config->configs[i].uid) == APP_ID(uid)) return &config->configs[i];
  }

  return NULL;
}

bool folkpatch_uid_granted_root(uid_t uid) {
  struct packages_config config;
  if (!parse_package_config(&config)) return false;

  struct package_config *found = find_config(&config, uid);
  bool root_granted = found != NULL && found->root_granted;

  free_package_config(&config);

  return root_granted;
}

bool folkpatch_uid_should_umount(uid_t uid, const char *const process) {
  struct packages_config config;
  if (!parse_package_config(&config)) return false;

  struct package_config *found = find_config(&config, uid);
  if (found != NULL) {
    bool umount_needed = found->umount_needed;

    free_package_config(&config);

    return umount_needed;
  }

  /* INFO: Isolated services have different UIDs than the main app, so fall
             back to the recorded process name when the UID does not match. */
  if (IS_ISOLATED_SERVICE(uid)) {
    size_t targeted_process_length = strlen(process);

    for (size_t i = 0; i < config.size; i++) {
      size_t config_process_length = strlen(config.configs[i].process);
      size_t smallest_process_length = targeted_process_length < config_process_length ? targeted_process_length : config_process_length;

      if (strncmp(config.configs[i].process, process, smallest_process_length) != 0) continue;

      bool umount_needed = config.configs[i].umount_needed;

      free_package_config(&config);

      return umount_needed;
    }
  }

  free_package_config(&config);

  return false;
}

static void manager_package(char *restrict output, size_t size) {
  snprintf(output, size, "%s", FOLKPATCH_MANAGER_PACKAGE);

  FILE *fp = fopen(FOLKPATCH_MANAGER_PACKAGE_FILE, "r");
  if (fp == NULL) return;

  char line[256];
  if (fgets(line, sizeof(line), fp) != NULL) {
    char *pkg = trim(line);
    if (*pkg != '\0') snprintf(output, size, "%s", pkg);
  }

  fclose(fp);
}

bool folkpatch_uid_is_manager(uid_t uid) {
  char pkg[256];
  manager_package(pkg, sizeof(pkg));

  uid_t manager_uid = uid_from_pkg(pkg);
  if (!manager_uid) {
    LOGI("Failed to retrieve uid for %s", pkg);

    return false;
  }

  return manager_uid == APP_ID(uid);
}
