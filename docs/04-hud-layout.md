# HUD 布局系统（设计记录，Phase 1）

## 目标

状态条位置与显隐由数据驱动，覆盖：

- 原版条：生命值、护甲、饥饿、氧气
- Alive 条：口渴、体温、体力等
- 单图标：生命值与饥饿值之间的小图标（如体温）

## 载体

资源包，不是 datapack。

理由：

- `RegisterGuiLayersEvent` 在客户端启动时触发，早于 datapack registry 同步。
- 多人服务器上客户端没有服务端 datapack 的客户端资源。
- HUD 是视觉层，布局与纹理同属资源包。

路径：`assets/alive/hud/layout.json`。

## 技术

原版条平移用 `RegisterGuiLayersEvent#wrapLayer`，不 mixin `Gui`：

```java
event.wrapLayer(VanillaGuiLayers.PLAYER_HEALTH, layer -> (graphics, delta) -> {
    Offset off = HudLayout.offset("minecraft:health");
    graphics.pose().pushPose();
    graphics.pose().translate(off.x(), off.y(), 0);
    layer.render(graphics, delta);
    graphics.pose().popPose();
});
```

Alive 条用 `registerAbove` 自绘，位置从同一份布局读取。

`HudLayout` 由客户端 `ResourceManager` reload listener 缓存；渲染时查表，不在 `RegisterGuiLayersEvent` 时读取。

## 数据模型草案

```json
{
  "bars": [
    { "id": "minecraft:health", "offset": { "x": 0, "y": 0 } },
    { "id": "minecraft:food",   "offset": { "x": 0, "y": -12 } },
    { "id": "minecraft:air",    "offset": { "x": 0, "y": -22 } },
    { "id": "alive:thirst",     "offset": { "x": -10, "y": -22 },
      "texture": "alive:textures/gui/thirst.png", "icons": 10 }
  ],
  "icons": [
    { "id": "alive:temperature", "offset": { "x": 0, "y": -8 },
      "texture": "alive:textures/gui/temperature.png" }
  ]
}
```

字段：

- `bars[].id`：原版层 id 或 Alive 模块 id
- `offset`：相对原版位置或屏幕锚点的像素偏移
- `icons[].id`：图标 id，数据来源由模块提供
- `texture`：资源包纹理路径，缺省用内置

## 待定

- 锚点：固定右下，还是支持 `anchor: bottom_left` 等
- 水平方向：`right_to_left`（原版饥饿条）与 `left_to_right` 是否都要
- 尺寸/间距是否进布局（`icon_size`、`icon_gap`）
- 与 AppleSkin、ParCool、CSSBRe 的层协调

## 排期

Phase 1。Phase 0 保持硬编码位置，不提前引入布局抽象。
