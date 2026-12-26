# Diorama Chunk Limit

[中文](#中文简介) | [English](#english)

---

## 中文简介

适用于 **Minecraft 1.21.1 (NeoForge 21.1.267)** 的 **[Diorama](https://modrinth.com/mod/diorama-map)**（[GitHub](https://github.com/SunkenInTime/minecraft-orthogonal-map) / [CurseForge](https://www.curseforge.com/minecraft/mc-mods/diorama)）附属模组。

### 主要功能
- **大地图可见区块限制**：利用 Diorama 原生迷雾遮罩（fog mask），限制全屏大地图上显示的区块范围（例如玩家周围 3×3 区块）。
- **无额外性能开销**：不影响区块烘焙速度，也不影响小地图（minimap）的正常显示。

### 依赖
- `Minecraft 1.21.1`
- `NeoForge >= 21.1.267`
- `Diorama`

### 构建方式
```powershell
.\gradlew.bat build
```

> 本地编译前请将 `diorama-0.12.0+neoforge-1.21.1.jar` 放入 `libs/` 目录。

### 许可证
MIT License

---

## English

An addon mod for **[Diorama](https://modrinth.com/mod/diorama-map)** ([GitHub](https://github.com/SunkenInTime/minecraft-orthogonal-map) / [CurseForge](https://www.curseforge.com/minecraft/mc-mods/diorama)) on **Minecraft 1.21.1 (NeoForge 21.1.267)**.

### Key Features
- **Fullscreen Map Chunk Restriction**: Restricts which chunks are displayed on the fullscreen big map using Diorama's native fog mask (e.g., 3×3 chunks around the player).
- **Zero Overhead**: Does not slow down chunk baking or affect the minimap.

### Dependencies
- `Minecraft 1.21.1`
- `NeoForge >= 21.1.267`
- `Diorama`

### Build & Run
```powershell
.\gradlew.bat build
```

> Place `diorama-0.12.0+neoforge-1.21.1.jar` in `libs/` before building locally.

### License
MIT License
