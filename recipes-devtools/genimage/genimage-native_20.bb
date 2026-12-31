SUMMARY = "Tool for generating disk and filesystem images"
HOMEPAGE = "https://github.com/pengutronix/genimage"
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://COPYING;md5=570a9b3749dd0463a1778803b12a6dce"

SRC_URI = "${HOMEPAGE}/releases/download/v${PV}/genimage-${PV}.tar.xz"
SRC_URI[sha256sum] = "397545be2fa52d482c5fba9a11897c61324bfc559ea0efb700b9edba7a807b55"
S = "${UNPACKDIR}/genimage-${PV}"

inherit autotools pkgconfig native

DEPENDS += "libconfuse-native"
