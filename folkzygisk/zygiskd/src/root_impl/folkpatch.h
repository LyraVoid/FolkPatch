#ifndef FOLKPATCH_H
#define FOLKPATCH_H

#include "common.h"

void folkpatch_get_existence(struct root_impl_state *state);

bool folkpatch_uid_granted_root(uid_t uid);

bool folkpatch_uid_should_umount(uid_t uid, const char *const process);

bool folkpatch_uid_is_manager(uid_t uid);

#endif
