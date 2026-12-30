---
title: Config
sidebar_position: 2
description: Runtime JSON files under world/
---

## Fetching items

Open the inventory and use the recipe book button to toggle the left fetch panel. Search by display name, English name, item ID, full pinyin or initials. For example, `红石比较器`, `comparator`, `hongshibijiaoqi` and `hsbjq` all find the redstone comparator.

In survival, with no enabled Litematica placement, hold **Left Alt** and middle-click a block or pickable entity to fetch one stack. Add **Shift** for 27 stacks. Change **Crosshair fetch modifier** in the RBF settings or clear it to disable. Schematic middle-click fetching has its own setting.

## Warehouse selection

Install the universal RBF mod on both the client and server. The standalone server mod 0.7.12 does not handle uploads. Uploads require permission level 2 or higher.

1. Run `/rbf selector` and left- and right-click opposite corners. The yellow outline includes both corner blocks. No special tool is required.
2. Run `/rbf selector upload` to add chests, trapped chests, barrels, shulker boxes, hoppers, dispensers, droppers and brewing stands in the selection. Keep the area loaded. Split large warehouses into smaller selections if prompted.
3. Wait for the server to report how many new containers it added. Run `/rbf selector` again to exit and clear the selection. Use `/rbf selector help` for in-game instructions.

The server verifies the containers in the player's current dimension and adds new coordinates to `world/remotebotfetch/checkStorageList/rbf-selector.json`. It registers this file in `storageList` automatically. Other warehouse files are preserved. Changes take effect on the next query, and the client requests a stock refresh after confirmation when available.

## checkStorageConfig

- Path: `world/remotebotfetch/checkStorageConfig.json`
- Purpose: Read by the storage data API and the built-in website feature. Includes port, auto-start flag, whether password is required, token expiry days, and the storage list filenames to process.
- Generated during world load if missing.
- Example:

```json
{
  "storageList": ["example.json"]
}
```

- `noPassword: false`:
  - `/api/storage/getData` requires `Authorization: Bearer <token>`.
  - `/api/storage/getItem` requires `Authorization: Bearer <token>`.
  - `/api/storage/sendGetItemResult` requires `Authorization: Bearer <token>`.
- `noPassword: true`:
  - `/api/storage/getData` can be accessed without token.
  - `/api/storage/getItem` can be accessed without token.
  - `/api/storage/sendGetItemResult` still requires `Authorization: Bearer <token>`.
- If a token is provided:
  - `/api/storage/getData` and `/api/storage/getItem` try to validate it first.
  - When `noPassword: true` and token validation fails, these two APIs fall back to anonymous access.
  - `/api/storage/sendGetItemResult` never falls back to anonymous access.
- `customWebsite: false`: use the built-in storage website.
- `customWebsite: true`: load files from `world/remotebotfetch/customStorageWebsite/` (the mod ensures `index.html` exists automatically).

## checkStorageList

- Path: `world/remotebotfetch/checkStorageList/*.json`
- Purpose: Coordinate list read by the storage data API. Which files are read is controlled by `storageList` in `checkStorageConfig.json`.
- Example file: `world/remotebotfetch/checkStorageList/example.json`
- If `storageList` contains `example.json`, the mod generates this example file during world load when it is missing.
- Example:

```json
{
  "overworld": [[0, 0, 0]],
  "end": [],
  "nether": []
}
```
