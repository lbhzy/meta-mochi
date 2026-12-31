SUMMARY = "Host tool for flashing Rockchip devices over USB"
HOMEPAGE = "https://github.com/rockchip-linux/rkdeveloptool"
LICENSE = "GPL-2.0-or-later"
LIC_FILES_CHKSUM = "file://license.txt;md5=ea9445d9cc03d508cf6bb769d15a54ef"

SRC_URI = "git://github.com/rockchip-linux/rkdeveloptool.git;protocol=https;branch=master"
SRCREV = "304f073752fd25c854e1bcf05d8e7f925b1f4e14"

inherit autotools pkgconfig native

DEPENDS += "libusb1-native"

do_configure:prepend() {
    sed -i 's/^AM_CONFIG_HEADER(/AC_CONFIG_HEADERS(/' ${S}/configure.ac
    sed -i 's/ -Werror / /' ${S}/Makefile.am
}
