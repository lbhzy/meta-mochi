SUMMARY = "Ubuntu rootfs"
LICENSE = "CLOSED"

SRC_URI = "file://context/"
S = "${UNPACKDIR}/context"
B = "${WORKDIR}/build"

INHIBIT_DEFAULT_DEPS = "1"

inherit deploy nopackages

UBUNTU_IMAGE_NAME ?= "ubuntu-rootfs-${MACHINE}"
UBUNTU_HOSTNAME ?= "ubuntu"
UBUNTU_PODMAN_OPTS ?= "--net=host --platform=linux/arm64"
UBUNTU_ROOTFS_NAME ?= "ubuntu-rootfs-${MACHINE}"

do_compile[network] = "1"
do_compile[dirs] = "${B}"
do_compile[cleandirs] = "${B}/rootfs"

do_compile() {
    podman build --target builder ${UBUNTU_PODMAN_OPTS} -t ${UBUNTU_IMAGE_NAME} ${S}
    podman build --target exporter ${UBUNTU_PODMAN_OPTS} -o type=local,dest=${B}/rootfs ${S}
    echo "${UBUNTU_HOSTNAME}" > ${B}/rootfs/etc/hostname
    rm -f ${B}/rootfs/etc/resolv.conf
}

do_deploy() {
    # Store root-owned entries in the tarball, since rootless podman exports files as the build user.
    tar --numeric-owner --owner=0 --group=0 -C ${B}/rootfs -czf ${DEPLOYDIR}/${UBUNTU_ROOTFS_NAME}.tar.gz .
    ln -sf ${UBUNTU_ROOTFS_NAME}.tar.gz ${DEPLOYDIR}/ubuntu-rootfs.tar.gz
}

addtask deploy after do_compile before do_build
