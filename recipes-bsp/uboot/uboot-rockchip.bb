require recipes-bsp/u-boot/u-boot-common.inc
require recipes-bsp/u-boot/u-boot.inc

SUMMARY = "U-Boot for Rockchip boards"
PV = "2026.04"
SRCREV = "88dc2788777babfd6322fa655df549a019aa1e69"

COMPATIBLE_MACHINE = "rock5c"

# rkbin provides the BL31 (ATF) and DDR init (TPL) blobs needed by RK3588.
SRC_URI += "git://github.com/rockchip-linux/rkbin.git;protocol=https;nobranch=1;name=rkbin;destsuffix=rkbin"
SRCREV_rkbin = "3e288fe814e059dd06833495f845cab04ac20a5c"
SRCREV_FORMAT = "default_rkbin"

LICENSE = "GPL-2.0-or-later & Proprietary"
LIC_FILES_CHKSUM += "file://../rkbin/LICENSE;md5=e1d83c54b4e0b5e550769dd04f092f6c"

# U-Boot is bare metal: like kernel.bbclass, depend only on the cross toolchain,
# not on the default target libc/compiler runtime (glibc, gcc-runtime, libgcc).
# libgcc-initial supplies the libgcc.a it links (-lgcc) without needing glibc.
INHIBIT_DEFAULT_DEPS = "1"
DEPENDS += "virtual/cross-binutils virtual/cross-cc libgcc-initial"

DEPENDS += "gnutls-native python3-pyelftools-native"

# binman packs TPL (DDR, from rkbin), SPL (BL2) and BL31 into u-boot-rockchip.bin.
# The BL31, DDR blobs (UBOOT_BL31_BLOB, UBOOT_DDR_BLOB) and UBOOT_MACHINE are SoC/board-specific and set in the machine config.
RKBIN_DIR = "${WORKDIR}/sources/rkbin"
UBOOT_MAKE_OPTS += "BL31=${RKBIN_DIR}/${UBOOT_BL31_BLOB} \
    ROCKCHIP_TPL=${RKBIN_DIR}/${UBOOT_DDR_BLOB}"

UBOOT_BINARY = "u-boot-rockchip.bin"
