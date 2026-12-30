SUMMARY = "Prebuilt ${DISTRO} rootfs built with Podman"
LICENSE = "CLOSED"

# DISTROOVERRIDES is part of FILESOVERRIDES, so these resolve from mochi-rootfs/${DISTRO}/.
SRC_URI = "file://Dockerfile"
SRC_URI:append:ubuntu = " file://files/"
S = "${UNPACKDIR}"
B = "${WORKDIR}/build"

PV:ubuntu = "26.04"
PV:archlinux = "rolling"
PV:alpine = "3.23"

INHIBIT_DEFAULT_DEPS = "1"

inherit deploy nopackages

COMPATIBLE_HOST = "aarch64.*-linux.*"

MOCHI_ROOTFS_TARGET ?= "exporter"
MOCHI_ROOTFS_NAME ?= "${PN}-${DISTRO}-${MACHINE}"

MOCHI_SERIAL_CONSOLE = "${@(d.getVar('SERIAL_CONSOLES') or '1500000;ttyS2').split()[0]}"

PODMAN_OPTS ?= "--net=host --platform=linux/arm64"
PODMAN_BUILD_ARGS ?= ""
PODMAN_BUILD_ARGS:alpine = " \
    --build-arg ALPINE_VERSION=${PV} \
    --build-arg 'SERIAL_CONSOLE=${MOCHI_SERIAL_CONSOLE}' \
"

python () {
    import os
    dockerfile = os.path.join(d.getVar('THISDIR'), d.getVar('BPN'), d.getVar('DISTRO') or '', 'Dockerfile')
    if not os.path.isfile(dockerfile):
        raise bb.parse.SkipRecipe("no rootfs Dockerfile for DISTRO '%s' (expected %s)" % (d.getVar('DISTRO'), dockerfile))
}

do_compile[network] = "1"
do_compile[cleandirs] = "${B}"

do_compile() {
    tag="localhost/${PN}-${DISTRO}:${MACHINE}"
    podman build ${PODMAN_OPTS} ${PODMAN_BUILD_ARGS} \
        --target "${MOCHI_ROOTFS_TARGET}" \
        -t "$tag" \
        "${S}"

    # podman export keeps UID/GID, setuid bits and file capabilities;
    # build -o type=tar drops the latter two.
    ctr=$(podman create "$tag" none)
    if ! podman export -o "${B}/rootfs.tar" "$ctr"; then
        podman rm -f "$ctr" >/dev/null
        bbfatal "podman export failed"
    fi
    podman rm -f "$ctr" >/dev/null
}

do_deploy() {
    gzip -n -c "${B}/rootfs.tar" > "${DEPLOYDIR}/${MOCHI_ROOTFS_NAME}.tar.gz"
    ln -sf "${MOCHI_ROOTFS_NAME}.tar.gz" "${DEPLOYDIR}/${PN}-${DISTRO}.tar.gz"
}

addtask deploy after do_compile before do_build
