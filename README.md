# meta-mochi

面向 Radxa ROCK 5C（RK3588S）的 Yocto layer：由 Yocto 负责构建 U-Boot、自定义 Linux 内核与设备树，并通过 Podman 预构建 Ubuntu 26.04 rootfs，最后使用 `genimage` 组装为可烧录的 GPT 磁盘镜像。

## 依赖

- 上游层：`openembedded-core`（`core`），兼容系列：`wrynose`
- 宿主机工具（已在 `conf/layer.conf` 中通过 `HOSTTOOLS_NONFATAL` 声明）：
  - `podman`：构建 `ubuntu` rootfs 时使用（需联网）
  - `genimage`：执行 `mochi-image` 打包镜像时使用

在 Ubuntu/Debian 宿主机上可按需安装：

```bash
sudo apt install podman genimage
```

## 目录结构与配方

- `conf/distro/mochi.conf`：`mochi` 发行版配置（Yocto 只产出 bootloader / kernel / dtb，用户态由 Ubuntu `apt` 管理）
- `conf/machine/rock5c.conf`：ROCK 5C 机器配置（`KERNEL_IMAGETYPE`、`MOCHI_DTB_FILE`、`MOCHI_UBOOT_BINARY`、`UBOOT_MACHINE`、`rkbin` blob 等）
- `recipes-bsp/uboot/uboot-rockchip.bb`：Rockchip U-Boot 2026.04（集成 `rkbin` BL31/DDR blob，产出 `u-boot-rockchip.bin`）
- `recipes-kernel/linux/linux-mochi_7.0.bb`：自定义 Linux 7.0 内核（产出 `Image` 和 `modules-${MACHINE}.tgz`）
- `recipes-kernel/devicetree/devicetree-mochi.bb`：自定义设备树（`rk3582-rock-5c-lite.dtb`）
- `recipes-core/rootfs/ubuntu_26.04.bb`：通过 Podman 构建 Ubuntu 26.04 arm64 rootfs，导出 root 属主的 tarball（`ubuntu-rootfs-${MACHINE}.tar.gz`）
- `recipes-core/images/mochi-image.bb`：不使用 `image.bbclass` 的独立镜像组装配方，通过 `genimage` 生成最终 `.img`
  - 板级文件位于 `recipes-core/images/mochi-image/rock5c/`：
    - `genimage.cfg`：分区表、偏移量与分区大小
    - `extlinux.conf`：U-Boot extlinux 启动菜单与内核参数
    - `fstab`：系统挂载表

## 快速开始

1. 初始化构建环境并添加 layer：

```bash
source openembedded-core/oe-init-build-env build
bitbake-layers add-layer ../meta-mochi
```

2. 在 `build/conf/local.conf` 中确认机器与发行版配置：

```bitbake
MACHINE ??= "rock5c"
DISTRO ??= "mochi"
```

3. 构建完整镜像：

```bash
bitbake mochi-image
```

也可以单独构建某个组件：

```bash
bitbake virtual/bootloader   # U-Boot (u-boot-rockchip.bin)
bitbake virtual/kernel       # 内核与模块 (Image / modules-rock5c.tgz)
bitbake devicetree-mochi     # 设备树 (rk3582-rock-5c-lite.dtb)
bitbake ubuntu               # Ubuntu 26.04 rootfs tarball
```

## 输出产物与分区布局

构建完成后，最终镜像位于：

- `build/tmp/deploy/images/rock5c/mochi-ubuntu-rock5c.img`
- `build/tmp/deploy/images/rock5c/mochi-ubuntu.img`（指向最新镜像的软链接）

默认 GPT 分区布局（定义在 `recipes-core/images/mochi-image/rock5c/genimage.cfg`）：

| 区域 | 偏移 / 大小 | 文件系统 / 标签 | 说明 |
| --- | --- | --- | --- |
| `u-boot` | `32K`（第 64 扇区） | raw（非分区表） | `u-boot-rockchip.bin` |
| `boot` | `16M` 起 / `128M` | FAT32 / `BOOT` | `Image`、`rk3582-rock-5c-lite.dtb`、`extlinux/extlinux.conf` |
| `rootfs` | 紧随 `boot` / `2G` | ext4 / `rootfs` | Ubuntu 26.04 rootfs + 内核模块 + `/etc/fstab` |

## 维护说明

- **适配新板卡**：新增 `conf/machine/<machine>.conf`，并在 `recipes-core/images/mochi-image/<machine>/` 下提供对应的 `genimage.cfg`、`extlinux.conf` 和 `fstab`。
- **手动删除了 `DEPLOY_DIR_IMAGE` 下的产物**：BitBake 基于 stamps 判断任务状态，不会自动补回。可按需强跑对应任务：

```bash
bitbake -f -c deploy mochi-image   # 仅重新部署（${B}/out 仍存在时）
bitbake -C compile mochi-image     # 重新打包并部署镜像
bitbake -f -c deploy uboot-rockchip
bitbake -f -c deploy linux-mochi
bitbake -f -c deploy devicetree-mochi
```

- **`do_compile` 中的 `pseudo`**：`mochi-image.bb` 使用 `${WORKDIR}/rootfs` 并将 `${B}/genimage-tmp` 加入 `PSEUDO_INCLUDE_PATHS`，确保解包和 `genimage` 拷贝时保留 root 属主和权限。

## 许可证

本 layer 的元数据遵循 MIT 许可证，详见 `COPYING.MIT`。
