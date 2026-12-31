SUMMARY = "Mochi bootable disk image assembled from the prebuilt rootfs selected by DISTRO"
LICENSE = "CLOSED"

COMPATIBLE_MACHINE = "rock5c"

INHIBIT_DEFAULT_DEPS = "1"

inherit deploy nopackages

SRC_URI = " \
    file://genimage.cfg \
    file://extlinux.conf \
    file://fstab \
"
S = "${UNPACKDIR}"
B = "${WORKDIR}/build"
ROOTFS_DIR = "${WORKDIR}/rootfs"

# Keep genimage's temporary rootfs copy tracked by pseudo alongside ${WORKDIR}/rootfs.
PSEUDO_INCLUDE_PATHS:append = ",${B}/genimage-tmp"

MOCHI_IMAGE_NAME ?= "mochi-${DISTRO}-${MACHINE}"
MOCHI_ROOTFS ?= "${DEPLOY_DIR_IMAGE}/mochi-rootfs-${DISTRO}-${MACHINE}.tar.gz"
MOCHI_KERNEL_MODULES ?= "${DEPLOY_DIR_IMAGE}/modules-${MACHINE}.tgz"

DEPENDS = "genimage-native e2fsprogs-native dosfstools-native mtools-native"

do_compile[depends] += " \
    virtual/fakeroot-native:do_populate_sysroot \
    virtual/bootloader:do_deploy \
    virtual/kernel:do_deploy \
    devicetree-mochi:do_deploy \
    mochi-rootfs:do_deploy \
"
do_compile[cleandirs] = "${ROOTFS_DIR} ${B}/out ${B}/genimage-tmp"

fakeroot do_compile() {
    set -eu

    # Unpack the rootfs keeping its owners, setuid bits, file capabilities and usrmerge directory symlinks.
    tar --numeric-owner --xattrs --xattrs-include='*' --keep-directory-symlink -xzf "${MOCHI_ROOTFS}" -C "${ROOTFS_DIR}"

    if [ -f "${MOCHI_KERNEL_MODULES}" ]; then
        tar --keep-directory-symlink -xzf "${MOCHI_KERNEL_MODULES}" -C "${ROOTFS_DIR}"
    fi

    install -D -m 0644 "${S}/fstab" "${ROOTFS_DIR}/etc/fstab"

    # Stage boot files under /boot so genimage splits them into boot.vfat via mountpoint.
    install -D -m 0644 "${DEPLOY_DIR_IMAGE}/${KERNEL_IMAGETYPE}" "${ROOTFS_DIR}/boot/${KERNEL_IMAGETYPE}"
    install -D -m 0644 "${DEPLOY_DIR_IMAGE}/devicetree/${MOCHI_DTB_FILE}" "${ROOTFS_DIR}/boot/${MOCHI_DTB_FILE}"
    install -D -m 0644 "${S}/extlinux.conf" "${ROOTFS_DIR}/boot/extlinux/extlinux.conf"

    genimage \
        --rootpath "${ROOTFS_DIR}" \
        --inputpath "${DEPLOY_DIR_IMAGE}" \
        --outputpath "${B}/out" \
        --tmppath "${B}/genimage-tmp" \
        --config "${S}/genimage.cfg"
}

do_deploy() {
    # Hardlink to avoid copying the multi-GB disk image while keeping ${B}/out intact.
    ln -f "${B}/out/mochi.img" "${DEPLOYDIR}/${MOCHI_IMAGE_NAME}.img"
    ln -sf "${MOCHI_IMAGE_NAME}.img" "${DEPLOYDIR}/mochi-${DISTRO}.img"
}

addtask deploy after do_compile before do_build