# FolkPatch built-in Zygisk engine-only build. Upstream component Makefiles
# retain their attribution (see LICENSE/NOTICE/UPSTREAM.md).
include common.mk

BUILD_DIR := $(abspath $(BUILD_DIR))
STAGE_DIR := $(BUILD_DIR)/stage/$(BUILD_TYPE)
ASSETS_DIR ?= ../apd/assets
PACKAGE_TARGET ?= aarch64

.PHONY: all test package clean
all:
	@set -eu; for arch in $(ARCHS); do \
		case $$arch in \
			arm64-v8a|x86_64) bits=64; libdir=lib64 ;; \
			armeabi-v7a|x86) bits=32; libdir=lib ;; \
			*) echo "Unsupported architecture: $$arch" >&2; exit 1 ;; \
		esac; \
		$(MAKE) -C loader BUILD_DIR=$(BUILD_DIR) BUILD_TYPE=$(BUILD_TYPE) \
			ARCH=$$arch NDK_PATH=$(NDK_PATH) API_LEVEL=$(API_LEVEL) \
			FOLKZYGISK_VERSION=FolkZygisk-$(FOLKZYGISK_VERSION) arch; \
		$(MAKE) -C zygiskd BUILD_DIR=$(BUILD_DIR) BUILD_TYPE=$(BUILD_TYPE) \
			ARCH=$$arch NDK_PATH=$(NDK_PATH) API_LEVEL=$(API_LEVEL) \
			FOLKZYGISK_VERSION=FolkZygisk-$(FOLKZYGISK_VERSION) arch; \
		out=$(STAGE_DIR)/$$arch; \
		mkdir -p $$out/bin $$out/$$libdir $$out/licenses/CSOLoader $$out/licenses/PLTI; \
		cp LICENSE NOTICE UPSTREAM.md $$out/; \
		cp loader/src/external/csoloader/LICENSE $$out/licenses/CSOLoader/; \
		cp loader/src/external/plti/LICENSE $$out/licenses/PLTI/; \
		install -m 0755 $(BUILD_DIR)/obj/$(BUILD_TYPE)/loader/$$arch/stripped/libzygisk_ptrace.so $$out/bin/zygisk-ptrace$$bits; \
		install -m 0755 $(BUILD_DIR)/obj/$(BUILD_TYPE)/zygiskd/$$arch/zygiskd $$out/bin/zygiskd$$bits; \
		install -m 0644 $(BUILD_DIR)/obj/$(BUILD_TYPE)/loader/$$arch/stripped/libzygisk.so $$out/$$libdir/libzygisk.so; \
	done

test:
	python3 -m unittest discover -s tests -v

# Package the staged pair into apd's embedded assets. package.py refuses to
# overwrite an existing package, so remove the generated copy first.
package: all
	rm -rf $(abspath $(ASSETS_DIR))/folkzygisk
	python3 package.py --stage $(STAGE_DIR) --assets $(abspath $(ASSETS_DIR)) --target $(PACKAGE_TARGET)

clean:
	rm -rf $(BUILD_DIR)
