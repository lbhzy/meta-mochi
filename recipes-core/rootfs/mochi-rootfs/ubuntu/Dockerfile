FROM docker.io/library/ubuntu:26.04 AS bootstrap

ARG MIRROR=http://mirrors.tuna.tsinghua.edu.cn/ubuntu-ports
ENV DEBIAN_FRONTEND=noninteractive

RUN test "$(dpkg --print-architecture)" = arm64 && \
    rm -f /etc/apt/sources.list.d/ubuntu.sources && \
    printf "deb ${MIRROR} %s main universe\n" resolute resolute-updates resolute-security \
        > /etc/apt/sources.list && \
    apt-get update -o APT::Update::Error-Mode=any && \
    apt-get install -y --no-install-recommends mmdebstrap ubuntu-keyring

RUN mmdebstrap --mode=root --variant=minbase --architectures=arm64 \
    --include=systemd,systemd-sysv,udev,kmod,systemd-resolved,systemd-timesyncd \
    resolute /rootfs /etc/apt/sources.list

# Set these before the container runtime bind-mounts them in the builder.
RUN echo ubuntu > /rootfs/etc/hostname && \
    ln -sfn /run/systemd/resolve/stub-resolv.conf /rootfs/etc/resolv.conf

FROM scratch AS builder
COPY --from=bootstrap /rootfs/ /

ENV DEBIAN_FRONTEND=noninteractive
RUN apt-get update -o APT::Update::Error-Mode=any && \
    apt-get install -y --no-install-recommends \
        libbpf1 iproute2 iputils-ping nano adbd usbutils dialog parted tzdata && \
    apt-get clean && rm -rf /var/lib/apt/lists/*

COPY files/adbd.service /etc/systemd/system/adbd.service
COPY files/adbd-wrapper /usr/local/lib/adbd/adbd-wrapper
RUN passwd -d root && \
    chmod 0755 /usr/local/lib/adbd/adbd-wrapper && \
    mkdir -p /etc/systemd/system/serial-getty@.service.d && \
    printf '[Service]\nEnvironment="TERM=xterm-256color"\n' \
        > /etc/systemd/system/serial-getty@.service.d/override.conf && \
    printf '[Match]\nName=en* eth*\n\n[Network]\nDHCP=yes\nDNSSEC=no\n' \
        > /etc/systemd/network/ethernet.network && \
    systemctl enable systemd-networkd systemd-resolved adbd && \
    ln -sf /usr/share/zoneinfo/Asia/Shanghai /etc/localtime && \
    truncate -s 0 /etc/machine-id

FROM scratch AS exporter
COPY --from=builder / /
