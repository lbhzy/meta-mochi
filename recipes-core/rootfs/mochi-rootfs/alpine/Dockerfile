ARG ALPINE_VERSION=3.23
FROM docker.io/library/alpine:${ALPINE_VERSION} AS bootstrap

ARG ALPINE_VERSION
ARG MIRROR=https://mirrors4.tuna.tsinghua.edu.cn/alpine
RUN test "$(apk --print-arch)" = aarch64 && \
    mkdir -p /rootfs/etc/apk && \
    cp -r /etc/apk/keys /rootfs/etc/apk/ && \
    printf '%s/v%s/main\n%s/v%s/community\n' \
        "$MIRROR" "$ALPINE_VERSION" "$MIRROR" "$ALPINE_VERSION" \
        > /rootfs/etc/apk/repositories && \
    apk --root /rootfs --initdb --no-cache add alpine-base && \
    echo alpine > /rootfs/etc/hostname

FROM scratch AS builder
COPY --from=bootstrap /rootfs/ /

RUN apk add --no-cache kmod libbpf iproute2 iputils nano usbutils dialog parted tzdata

# "<baud>;<tty>", same format as the first SERIAL_CONSOLES entry.
ARG SERIAL_CONSOLE="1500000;ttyS2"
RUN passwd -d root && \
    ln -sf /usr/share/zoneinfo/Asia/Shanghai /etc/localtime && \
    echo Asia/Shanghai > /etc/timezone && \
    printf 'auto lo\niface lo inet loopback\n\nauto eth0\niface eth0 inet dhcp\n' \
        > /etc/network/interfaces && \
    baud="${SERIAL_CONSOLE%%;*}" && tty="${SERIAL_CONSOLE#*;}" && \
    echo "$tty::respawn:/sbin/getty -L $baud $tty xterm-256color" >> /etc/inittab && \
    { grep -qx "$tty" /etc/securetty || echo "$tty" >> /etc/securetty; }

RUN set -e; \
    for service in devfs procfs sysfs dmesg mdev hwdrivers; do rc-update add "$service" sysinit; done; \
    for service in root localmount modules sysctl hostname bootmisc syslog networking; do rc-update add "$service" boot; done; \
    rc-update add ntpd default; \
    for service in killprocs savecache mount-ro; do rc-update add "$service" shutdown; done

FROM scratch AS exporter
COPY --from=builder / /