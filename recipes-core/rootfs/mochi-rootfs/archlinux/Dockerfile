FROM docker.io/library/ubuntu:26.04 AS bootstrap

ARG UBUNTU_MIRROR=http://mirrors.tuna.tsinghua.edu.cn/ubuntu-ports
RUN test "$(dpkg --print-architecture)" = arm64 && \
    rm -f /etc/apt/sources.list.d/ubuntu.sources && \
    printf "deb ${UBUNTU_MIRROR} %s main universe\n" \
        resolute resolute-updates resolute-security > /etc/apt/sources.list && \
    apt-get update -o APT::Update::Error-Mode=any && \
    DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends \
        ca-certificates curl gnupg pacman-package-manager

ARG MIRROR=https://mirrors4.tuna.tsinghua.edu.cn/archlinuxarm
RUN mkdir -p /rootfs/var/lib/pacman /etc/pacman.d/gnupg && \
    printf '[options]\nArchitecture = aarch64\nParallelDownloads = 5\nSigLevel = Required DatabaseOptional\n' \
        > /etc/pacman.conf && \
    printf '\n[%s]\nServer = %s/$arch/$repo\n' core "$MIRROR" extra "$MIRROR" \
        >> /etc/pacman.conf && \
    curl -fsSL https://raw.githubusercontent.com/archlinuxarm/PKGBUILDs/master/core/archlinuxarm-keyring/archlinuxarm.gpg \
        -o /tmp/archlinuxarm.gpg && \
    echo '6ce771e853f04a38a5b533cb33e61f877b9b06b58b6db051eb8a15d737a2332f  /tmp/archlinuxarm.gpg' | sha256sum -c - && \
    export GNUPGHOME=/etc/pacman.d/gnupg && chmod 700 "$GNUPGHOME" && \
    gpg --batch --import /tmp/archlinuxarm.gpg && \
    echo '68B3537F39A313B3E574D06777193F152BDBE6A6:6:' | gpg --batch --import-ownertrust

# Defer hooks that need a running container's /proc to the builder stage.
RUN mkdir /hooks && \
    ln -s /dev/null /hooks/21-systemd-tmpfiles.hook && \
    ln -s /dev/null /hooks/25-systemd-catalog.hook && \
    pacman --root /rootfs --hookdir /hooks --gpgdir /etc/pacman.d/gnupg --noconfirm -Sy \
        base archlinuxarm-keyring ca-certificates && \
    cp /etc/pacman.conf /rootfs/etc/pacman.conf && \
    echo archlinux > /rootfs/etc/hostname && \
    ln -sfn /run/systemd/resolve/stub-resolv.conf /rootfs/etc/resolv.conf

FROM scratch AS builder
COPY --from=bootstrap /rootfs/ /
COPY --from=bootstrap /tmp/archlinuxarm.gpg /tmp/archlinuxarm.asc
COPY --from=bootstrap /etc/pacman.d/gnupg/trustdb.gpg /etc/pacman.d/gnupg/trustdb.gpg

RUN systemd-tmpfiles --create --root=/ -E && \
    journalctl --update-catalog && \
    gpg --dearmor -o /etc/pacman.d/gnupg/pubring.gpg /tmp/archlinuxarm.asc && \
    rm /tmp/archlinuxarm.asc && \
    chmod 644 /etc/pacman.d/gnupg/trustdb.gpg && \
    pacman-key --list-keys 68B3537F39A313B3E574D06777193F152BDBE6A6 && \
    pacman -Syu --needed --noconfirm nano usbutils dialog parted && \
    rm -f /var/cache/pacman/pkg/*.pkg.tar.*

RUN passwd -d root && \
    mkdir -p /etc/systemd/system/serial-getty@.service.d /etc/systemd/network && \
    printf '[Service]\nEnvironment="TERM=xterm-256color"\n' \
        > /etc/systemd/system/serial-getty@.service.d/override.conf && \
    printf '[Match]\nName=en* eth*\n\n[Network]\nDHCP=yes\nDNSSEC=no\n' \
        > /etc/systemd/network/ethernet.network && \
    systemctl enable systemd-networkd systemd-resolved systemd-timesyncd && \
    ln -sf /usr/share/zoneinfo/Asia/Shanghai /etc/localtime && \
    truncate -s 0 /etc/machine-id

FROM scratch AS exporter
COPY --from=builder / /