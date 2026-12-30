---
title: 配置
sidebar_position: 2
description: "`world/` 下的运行时 JSON 文件"
---

## 取货

打开背包，点击配方书按钮切换左侧取货面板。搜索框支持显示名、英文名、物品 ID、全拼和拼音首字母。例如，输入 `红石比较器`、`comparator`、`hongshibijiaoqi` 或 `hsbjq` 都能找到红石比较器。

生存模式下，没有启用的投影时，按住**左 Alt** 并用中键点击方块或可选取的实体即可取一组，同时按住 **Shift** 取 27 组。可在 RBF 设置中修改「准心取货辅助键」，留空即可禁用。中键投影取货仍由原来的开关控制。

## 仓储选区

客户端和服务端均需安装支持选区的 RBF 通用版。独立服务端 0.7.12 不接收选区上传。上传需要 2 级或更高权限。

1. 输入 `/rbf selector`，用左键和右键分别点击两个对角方块。黄色选框包含两个端点，无需手持特定工具。
2. 输入 `/rbf selector upload`，将选区中的箱子、陷阱箱、木桶、潜影盒、漏斗、发射器、投掷器和酿造台加入仓库。请保持区块已加载，范围或容器数量过大时可分区上传。
3. 等待服务端提示新增容器数量。再次输入 `/rbf selector` 可退出并清空选区，输入 `/rbf selector help` 可查看帮助。

服务端核对玩家所在维度的容器，去重后追加到 `world/remotebotfetch/checkStorageList/rbf-selector.json`，并自动将该文件加入 `storageList`。已有的其他仓库清单保持不变。下次查询时配置自动生效，客户端收到确认后会在查询命令可用时刷新库存。

## checkStorageConfig

- 路径：`world/remotebotfetch/checkStorageConfig.json`
- 用途：被仓储数据 API 与内置网站功能读取。包含端口、是否自动启动网站、是否需要密码、令牌过期天数，以及要处理的仓储列表文件名。
- 若文件不存在，会在世界加载时自动生成。
- 示例：

```json
{
  "storageList": ["example.json"]
}
```

## checkStorageList

- 路径：`world/remotebotfetch/checkStorageList/*.json`
- 用途：仓储数据 API 读取的坐标列表。具体读取哪些文件由 `checkStorageConfig.json` 中的 `storageList` 控制。
- 示例文件：`world/remotebotfetch/checkStorageList/example.json`
- 如果 `storageList` 包含 `example.json`，且该文件不存在，模组会在世界加载时自动生成这个示例文件。
- 示例：

```json
{
  "overworld": [[0, 0, 0]],
  "end": [],
  "nether": []
}
```
