SUMMARY = "Mochi custom device tree"
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/GPL-2.0-only;md5=801f80980d171dd6425610833a22dbe6"

inherit devicetree

COMPATIBLE_MACHINE = "rock5c"

SRC_URI = "file://dts"

DT_FILES_PATH = "${UNPACKDIR}/dts"
DT_FILES = "rk3582-rock-5c-lite.dts"