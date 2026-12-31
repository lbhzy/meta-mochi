# meta-mochi

面向 Radxa ROCK 5C（RK3588S）的 Yocto layer：由 Yocto 负责构建 U-Boot、自定义 Linux 内核与设备树，并通过 Podman 预构建 Ubuntu 26.04、Arch Linux ARM 或 Alpine 3.23 rootfs（由 `DISTRO` 选择），最后使用 `genimage` 组装为可烧录的 GPT 磁盘镜像。

## 依赖

- 上游层：`openembedded-core`（`core`），兼容系列：`wrynose`
- 宿主机工具（已在 `conf/layer.conf` 中通过 `HOSTTOOLS_NONFATAL` 声明）：
  - `podman`：构建 rootfs 时使用（需联网）
- `mochi-image` 自动构建 `genimage-native` 及其依赖 `libconfuse-native`，无需在宿主机安装 `genimage`。

在 Ubuntu/Debian 宿主机上可按需安装：

```bash
sudo apt install podman
```

## 目录结构与配方

- `conf/distro/{ubuntu,archlinux,alpine}.conf`：发行版配置；公共部分在 `conf/distro/include/mochi-common.inc`（Yocto 只产出 bootloader / kernel / dtb，用户态由各发行版自己的包管理器管理）
- `conf/machine/rock5c.conf`：ROCK 5C 机器配置（`KERNEL_IMAGETYPE`、`MOCHI_DTB_FILE`、`SERIAL_CONSOLES`、`UBOOT_MACHINE`、`rkbin` blob 等）
- `recipes-bsp/uboot/uboot-rockchip.bb`：Rockchip U-Boot 2026.04（集成 `rkbin` BL31/DDR blob，产出 `u-boot-rockchip.bin`）
- `recipes-kernel/linux/linux-mochi_7.0.bb`：自定义 Linux 7.0 内核（产出 `Image` 和 `modules-${MACHINE}.tgz`）
- `recipes-kernel/devicetree/devicetree-mochi.bb`：自定义设备树（`rk3582-rock-5c-lite.dtb`）
- `recipes-core/rootfs/mochi-rootfs.bb`：用 `podman build` 构建 `mochi-rootfs/${DISTRO}/Dockerfile` 并通过 `podman export` 导出（`DISTROOVERRIDES` 属于 `FILESOVERRIDES`，`file://Dockerfile` 会自动从当前发行版的子目录取），保留镜像内的 UID/GID、setuid 位和文件能力（`-o type=tar` 会丢失后两者），部署为 `mochi-rootfs-${DISTRO}-${MACHINE}.tar.gz`。没有对应 Dockerfile 的 `DISTRO` 会跳过该 recipe 并给出原因
  - `mochi-rootfs/ubuntu/`：`Dockerfile`（mmdebstrap）、`files/`（adbd 服务）
  - `mochi-rootfs/archlinux/Dockerfile`：pacman 安装 `base`
  - `mochi-rootfs/alpine/Dockerfile`：`apk --root` + OpenRC，串口取自 `SERIAL_CONSOLES` 的第一项
- `recipes-core/images/mochi-image.bb`：不使用 `image.bbclass` 的独立镜像组装配方，通过 `genimage` 生成最终 `.img`
  - 板级文件位于 `recipes-core/images/mochi-image/rock5c/`：
    - `genimage.cfg`：分区表、偏移量与分区大小
    - `extlinux.conf`：U-Boot extlinux 启动菜单与内核参数
    - `fstab`：系统挂载表

## 快速开始

1. 在工作区根目录用 Bash 初始化构建环境（`oe-core/` 与 `meta-mochi/` 同级）：

```bash
source ./setup-environment
```

`repo sync` 通过 `linkfile` 在工作区根目录创建指向 `meta-mochi/setup-environment` 的软链接。手动克隆时可直接执行 `source meta-mochi/setup-environment`。

脚本调用 OE-Core 的 `oe-init-build-env` 并将 `meta-mochi/scripts/` 加入 `PATH`。默认使用当前目录下的 `build/`，也可指定相对或绝对路径，例如 `source ./setup-environment build-alpine`。目录名不会改变发行版。

新构建目录使用 `conf/templates/default/` 模板，自动启用 `meta-mochi`。已有配置不会被覆盖；若默认构建目录尚未启用本层，在 `build/` 下执行 `bitbake-layers add-layer ../meta-mochi`。

2. 默认机器与发行版如下，可在 `build/conf/local.conf` 中修改：

```bitbake
MACHINE ??= "rock5c"
DISTRO ?= "ubuntu"   # 或 archlinux / alpine
```

| `DISTRO` | Dockerfile | init | 镜像 |
| --- | --- | --- | --- |
| `ubuntu` | `mochi-rootfs/ubuntu/` | systemd | `mochi-ubuntu-rock5c.img` |
| `archlinux` | `mochi-rootfs/archlinux/` | systemd | `mochi-archlinux-rock5c.img` |
| `alpine` | `mochi-rootfs/alpine/` | OpenRC | `mochi-alpine-rock5c.img` |

新增发行版只需添加 `conf/distro/<name>.conf` 和 `recipes-core/rootfs/mochi-rootfs/<name>/Dockerfile`；发行版特有的构建参数用 `PODMAN_BUILD_ARGS:<name>` 写在 `mochi-rootfs.bb` 中。

各发行版共用同一个 `TMPDIR`。切换 `DISTRO` 后再构建，`deploy` 目录中只保留当前发行版的 rootfs 和镜像，上一个发行版的产物会被移除；它们仍保存在 `sstate-cache` 中，切回时会直接恢复，内核和 U-Boot 也不会重新编译。

3. 构建完整镜像：

```bash
bitbake mochi-image
```

也可以单独构建某个组件：

```bash
bitbake virtual/bootloader   # U-Boot (u-boot-rockchip.bin)
bitbake virtual/kernel       # 内核与模块 (Image / modules-rock5c.tgz)
bitbake devicetree-mochi     # 设备树 (rk3582-rock-5c-lite.dtb)
bitbake mochi-rootfs         # 当前 DISTRO 的 rootfs tarball
```

### rootfs 说明

三种 rootfs 都默认使用清华 TUNA 源，启用有线 DHCP、DNS/时间同步和上海时区，root 无密码（仅限开发用途），不含内核和引导程序（由本 layer 提供）。

- **Ubuntu**：`bootstrap` 阶段用 mmdebstrap 生成 minbase，`builder` 阶段在目标系统内用 apt 安装软件并配置 adbd 等服务。
- **Arch Linux ARM**：用 pacman 从 `core` / `extra` 安装 `base`，固定校验 Arch Linux ARM 签名密钥。不含 `adbd`。
- **Alpine**：用 `apk --root` 安装 `alpine-base`，使用 OpenRC + BusyBox，体积约 25 MiB。不含 `adbd`。无特权构建时 BusyBox 可能提示无法创建设备节点，ROCK 5C 内核已开启 `CONFIG_DEVTMPFS_MOUNT`，启动时会自动挂载 `/dev`。

镜像源可在各 Dockerfile 的 `ARG MIRROR` 中修改。也可以不经过 BitBake，直接在 ARM64 主机上导出 rootfs 目录，例如：

```bash
context=recipes-core/rootfs/mochi-rootfs/alpine
podman build --platform=linux/arm64 --net=host -f "$context/Dockerfile" \
    --target exporter -o type=local,dest=../alpine-rootfs "$context"
```

注意 `type=local` 导出的文件属主都会变成当前用户，仅适合查看内容；烧录用的 tarball 请通过 BitBake 构建。

## 输出产物与分区布局

构建完成后，最终镜像位于：

- `build/tmp/deploy/images/rock5c/mochi-${DISTRO}-rock5c.img`（如 `mochi-ubuntu-rock5c.img`）
- `build/tmp/deploy/images/rock5c/mochi-${DISTRO}.img`（指向上述镜像的软链接）

默认 GPT 分区布局（定义在 `recipes-core/images/mochi-image/rock5c/genimage.cfg`）：

| 区域 | 偏移 / 大小 | 文件系统 / 标签 | 说明 |
| --- | --- | --- | --- |
| `u-boot` | `32K`（第 64 扇区） | raw（非分区表） | `u-boot-rockchip.bin` |
| `boot` | `16M` 起 / `128M` | FAT32 / `BOOT` | `Image`、`rk3582-rock-5c-lite.dtb`、`extlinux/extlinux.conf` |
| `rootfs` | 紧随 `boot` / `2G` | ext4 / `rootfs` | 所选发行版 rootfs + 内核模块 + `/etc/fstab` |

## 通过 USB 刷机

`rkdeveloptool-native` 仅在 Linux 宿主机上运行，不打入镜像。按上文 `source ./setup-environment` 后可直接使用 `rkdeveloptool`。首次调用时脚本通过 BitBake 查找并按需构建工具，在当前构建目录下创建 `cache/rkdeveloptool-native` 软链接。后续调用直接运行工具，链接失效时自动恢复。切换 `TMPDIR` 后可删除此链接以重新查询路径。

```bash
rkdeveloptool -v
rkdeveloptool ld
```

当前用户需有 Rockusb 设备的读写权限。若显示 `Maskrom`，先用 `rkdeveloptool db /path/to/loader.bin` 加载与板卡和内存匹配的 Rockchip USB Loader（需另行准备），再用 `rkdeveloptool ld` 确认进入 `Loader` 模式。已处于 `Loader` 模式时跳过此步。

**写入会覆盖目标存储的分区表和数据。** 请先备份，确认只连接了一台目标设备，并确认 Loader 选中的存储介质正确。以下以 Ubuntu 镜像为例，写入成功后重启：

```bash
rkdeveloptool wl 0 tmp/deploy/images/rock5c/mochi-ubuntu-rock5c.img && rkdeveloptool rd
```

## 维护说明

- **适配新板卡**：新增 `conf/machine/<machine>.conf`，并在 `recipes-core/images/mochi-image/<machine>/` 下提供对应的 `genimage.cfg`、`extlinux.conf` 和 `fstab`。
- **手动删除了 `DEPLOY_DIR_IMAGE` 下的产物**：BitBake 基于 stamps 判断任务状态，不会自动补回。可按需强跑对应任务：

```bash
bitbake -f -c deploy mochi-image   # 仅重新部署（${B}/out 仍存在时）
bitbake -C compile mochi-image     # 重新打包并部署镜像
bitbake -f -c deploy uboot-rockchip
bitbake -f -c deploy linux-mochi
bitbake -f -c deploy devicetree-mochi
bitbake -C compile mochi-rootfs  # 重新拉取软件包构建 rootfs
```

- **rootfs 不会自动更新**：rootfs recipe 只在 Dockerfile 或 recipe 改变时重建，要获取上游软件包更新，用上面的 `bitbake -C compile mochi-rootfs`。
- **磁盘空间**：Podman 的中间镜像会持续累积，可用 `podman image prune` 清理。`build/tmp` 只是中间产物，空间紧张时可直接删除，再次 `bitbake mochi-image` 会从 `sstate-cache` 恢复（只保留部署产物，约 500 MB）。
- **精简的构建依赖**：用户态不由 Yocto 构建，所以：
  - `uboot-rockchip.bb` 设置 `INHIBIT_DEFAULT_DEPS`，只依赖交叉工具链和 `libgcc-initial`（提供链接所需的 `libgcc.a`），不再构建 glibc、gcc-runtime 等目标 C 库；
  - `linux-mochi` 设置 `SKIP_FILEDEPS` 和 `INHIBIT_PACKAGE_DEBUG_SPLIT`，`do_package` 不再需要 rpm-native、dwarfsrcfiles-native 及其依赖链；
  - 不要启用 `rm_work`：它会让所有依赖额外执行打包任务，反而更慢。
- **`do_compile` 中的 `pseudo`**：`mochi-image.bb` 使用 `${WORKDIR}/rootfs` 并将 `${B}/genimage-tmp` 加入 `PSEUDO_INCLUDE_PATHS`，确保解包和 `genimage` 拷贝时保留 root 属主和权限。

## 许可证

本 layer 的元数据遵循 MIT 许可证，详见 `COPYING.MIT`。
