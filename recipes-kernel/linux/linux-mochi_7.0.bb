SUMMARY = "Mochi custom kernel"
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://COPYING;md5=6bc538ed5bd9a7fc9398086aedcd7e46"

inherit kernel

LINUX_VERSION = "7.0"
PV = "${LINUX_VERSION}"

SRC_URI = "https://cdn.kernel.org/pub/linux/kernel/v7.x/linux-${PV}.tar.xz \
           file://defconfig"
SRC_URI[sha256sum] = "bb7f6d80b387c757b7d14bb93028fcb90f793c5c0d367736ee815a100b3891f0"

S = "${UNPACKDIR}/linux-${PV}"

# mochi-image only uses the deployed Image and modules tarball, never the kernel
# packages, so skip the per-file dependency scan (rpm-native) and debug source
# split (dwarfsrcfiles-native) in do_package.
SKIP_FILEDEPS = "1"
INHIBIT_PACKAGE_DEBUG_SPLIT = "1"
PACKAGE_DEPENDS:remove = "rpm-native dwarfsrcfiles-native"
