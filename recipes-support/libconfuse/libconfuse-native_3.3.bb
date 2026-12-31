SUMMARY = "Configuration file parser library"
HOMEPAGE = "https://github.com/libconfuse/libconfuse"
LICENSE = "ISC"
LIC_FILES_CHKSUM = "file://LICENSE;md5=42fa47330d4051cd219f7d99d023de3a"

SRC_URI = "${HOMEPAGE}/releases/download/v${PV}/confuse-${PV}.tar.xz"
SRC_URI[sha256sum] = "1dd50a0320e135a55025b23fcdbb3f0a81913b6d0b0a9df8cc2fdf3b3dc67010"
S = "${UNPACKDIR}/confuse-${PV}"

inherit autotools gettext native

DEPENDS += "flex-native"
EXTRA_OECONF = "--disable-examples"

do_configure:prepend() {
    sed -i 's/^AM_CONFIG_HEADER(/AC_CONFIG_HEADERS(/' ${S}/configure.ac
}
