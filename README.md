<p align="center">
  <img src=".github/assets/cloudxmc.png" width="112" alt="CloudXmc">
</p>

<h1 align="center">CloudCAPE</h1>

<p align="center"><strong>CloudCAPE：Fabric 客户端与 Folia 服务端配套披风系统。</strong></p>

<p align="center">
  <img src=".github/assets/cloudxmc-project.svg" alt="配套项目">
  <img src=".github/assets/cloudxmc-status.svg" alt="源码迁移">
</p>

<p align="center">
  <a href="https://github.com/CloudXmc">组织首页</a> ·
  <a href="docs/organization/MIGRATION.md">来源与整理记录</a> ·
  <a href="docs/organization/CONTRIBUTING.zh-CN.md">参与贡献</a>
</p>

---

CloudCAPE is split into a Fabric client mod and a Folia server plugin. The client opens the wardrobe with `Alt+Y`, downloads textures only for the local player and players reported within 64 blocks, and keeps decoded textures in memory for the current connection. Disconnecting releases those textures; no cape files are written to disk.

The first implementation supports server-managed cape entries, player selection, optional paired elytra textures, and a configurable HTTPS upload-site link. Upload moderation and website-to-game-server API synchronization are described in [WEBSITE_API.md](WEBSITE_API.md); those website endpoints still need to be implemented by the separately hosted website service.

## Build

Requires JDK 21 and network access for Gradle dependencies.

```powershell
.\gradlew.bat build
```

Artifacts are created at:

- `server/build/libs/CloudCAPE-Folia-1.0.13.jar`
- `client/build/libs/CloudCAPE-Fabric-1.0.13.jar`
- `build/distributions/CloudCAPE-install-1.0.13.zip`

The client jar is remapped for Fabric. The server plugin does not bundle Paper/Folia APIs; the server supplies them.

## Install

1. Put `CloudCAPE-Folia-1.0.13.jar` in the Folia 1.21.11 `plugins` directory and start the server once.
2. Configure `plugins/CloudCAPE/config.yml`, then edit `plugins/CloudCAPE/capes.yml` and put 64x32 PNG textures in `plugins/CloudCAPE/capes/`.
3. Put `CloudCAPE-Fabric-1.0.13.jar` and Fabric API for Minecraft 1.21.11 in the player's `mods` directory.
4. Restart the server after changing the plugin message channel. Use `/cloudcape status` and `/cloudcape reload` for routine checks.

For a cape plus elytra, configure two 64x32 PNGs in the same entry. Set `elytra: ''` for a cape-only design. A player who does not have the CloudCAPE client mod will not render CloudCAPE textures.

## Current limits

- Players choose among entries approved and installed by the server. The external upload website is not included in this repository yet.
- The upload button opens the configured HTTPS page; it does not yet create a single-use upload ticket.
- Texture transfer uses the Minecraft plugin-message channel. Each client reports its nearby player list every second; the server returns only those assignments.
- This has been statically compiled against Paper API 1.21.11 and Fabric/Minecraft 1.21.11. It has not yet been run against a live Folia server or a real multiplayer client session.
