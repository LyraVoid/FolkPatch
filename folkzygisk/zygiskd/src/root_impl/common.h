#ifndef COMMON_H
#define COMMON_H

#include <stdint.h>

#include <sys/types.h>

#include "../constants.h"

/* FolkPatch is the only root implementation this engine supports. The
 * KernelSU and Magisk backends from upstream ReZygisk are intentionally not
 * carried over: FolkPatch's daemon, package records and mount source differ
 * from both. */
enum root_impls {
  None,
  FolkPatch
};

struct root_impl_state {
  enum RootImplState state;
};

struct root_impl {
  enum root_impls impl;
};

#define LONGEST_ROOT_IMPL_NAME sizeof("FolkPatch")

void root_impls_setup(void);

void get_impl(struct root_impl *uimpl);

bool uid_granted_root(uid_t uid);

bool uid_should_umount(uid_t uid, const char *const process);

uid_t uid_from_pkg(const char *restrict pkg);

bool uid_is_manager(uid_t uid);

void root_impl_cleanup(void);

#endif /* COMMON_H */
