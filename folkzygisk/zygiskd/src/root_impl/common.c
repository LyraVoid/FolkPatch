#include "common.h"

#include <string.h>
#include <errno.h>

#include <sys/stat.h>
#include <dirent.h>
#include <unistd.h>

#include "../utils.h"
#include "folkpatch.h"

static struct root_impl impl;

void root_impls_setup(void) {
  struct root_impl_state state_folkpatch;
  folkpatch_get_existence(&state_folkpatch);

  if (state_folkpatch.state == Supported) {
    impl.impl = FolkPatch;
  } else {
    impl.impl = None;
  }

  switch (impl.impl) {
    case None: {
      LOGI("No FolkPatch daemon found.\n");

      break;
    }
    case FolkPatch: {
      LOGI("FolkPatch root implementation found.\n");

      break;
    }
  }
}

void get_impl(struct root_impl *uimpl) {
  *uimpl = impl;
}

bool uid_granted_root(uid_t uid) {
  switch (impl.impl) {
    case FolkPatch: {
      return folkpatch_uid_granted_root(uid);
    }
    default: {
      return false;
    }
  }
}

bool uid_should_umount(uid_t uid, const char *const process) {
  switch (impl.impl) {
    case FolkPatch: {
      return folkpatch_uid_should_umount(uid, process);
    }
    default: {
      return false;
    }
  }
}

uid_t uid_from_pkg(const char *restrict pkg) {
  DIR *dir = opendir("/data/user");
  if (!dir) {
    LOGE("Failed to opendir /data/user: %s", strerror(errno));

    /* INFO: In Android system, an app cannot have UID 0, hence it's safe to utilize it as a fail signal. */
    return 0;
  }

  struct dirent *entry; struct stat st = { 0 };
  while ((entry = readdir(dir)) != NULL) {
    /* INFO: Skip "." and ".." */
    if (strcmp(entry->d_name, ".") == 0 || strcmp(entry->d_name, "..") == 0)
        continue;

    char stat_path[PATH_MAX];
    snprintf(stat_path, sizeof(stat_path), "/data/user_de/%s/%s", entry->d_name, pkg);

    if (stat(stat_path, &st) != 0) {
      if (errno != ENOENT) {
        LOGE("Failed to stat manager path %s with %s", stat_path, strerror(errno));
      }

      continue;
    }

    break;
  }

  closedir(dir);

  return APP_ID(st.st_uid);
}

bool uid_is_manager(uid_t uid) {
  switch (impl.impl) {
    case FolkPatch: {
      return folkpatch_uid_is_manager(uid);
    }
    default: {
      return false;
    }
  }
}

void root_impl_cleanup(void) {
}
