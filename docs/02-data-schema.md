# Alive 数据 Schema（草案 v0.1）

> 所有 registry 条目带 `schema_version`。发布后只加可选字段，不改已有字段语义。

## 1. Registry 清单

| Registry | 路径 | 定义方 | Phase |
|---|---|---|---|
| `alive:module` | `data/<ns>/alive/module/*.json` | datapack | 0 |
| `alive:profile` | `data/<ns>/alive/profile/*.json` | datapack | 0 |
| `alive:effect` | `data/<ns>/alive/effect/*.json` | datapack | 0 |
| `alive:module_type` | 代码注册 | Java / KJS startup | 0 |
| `alive:condition_type` | 代码注册 | Java / KJS | 0 |
| `alive:module_preset` | `data/<ns>/alive/module_preset/*.json` | datapack | 1 |
| `alive:bodypart_layout` | `data/<ns>/alive/bodypart_layout/*.json` | datapack | 1 |
| `alive:environment_sampler` | `data/<ns>/alive/environment_sampler/*.json` | datapack | 1 |
| `alive:damage_rule` | `data/<ns>/alive/damage_rule/*.json` | datapack | 3 |

## 2. 目录布局

```
data/alive/                    # 基础模块默认值，保守，开箱可用
data/alive_example/            # 进阶系统示例，默认被黑名单禁用
data/<整合包ns>/alive/...      # 作者自己的覆盖
```

## 3. `alive:module`

```json
{
  "schema_version": 1,
  "type": "alive:meter",
  "fields": {
    "max": { "type": "alive:constant", "value": 20 },
    "decay": {
      "type": "alive:mul",
      "a": { "type": "alive:var", "name": "env.temperature" },
      "b": { "type": "alive:constant", "value": 0.001 }
    }
  },
  "buffer": { "type": "alive:var", "name": "thirst.ratio" },
  "thresholds": [
    {
      "id": "dehydrated",
      "when": { "type": "alive:lt", "a": { "type": "alive:var", "name": "thirst.ratio" }, "b": { "type": "alive:constant", "value": 0.2 } },
      "effects": [
        { "type": "alive:mob_effect", "effect": "minecraft:weakness", "amplifier": 0 },
        { "type": "alive:vitality_delta", "value": { "type": "alive:constant", "value": -0.02 } }
      ],
      "cooldown": 40
    }
  ]
}
```

`type` 取值：`alive:meter` / `alive:thermal` / `alive:nutrient` / `alive:condition` / `alive:derived`。

## 4. `alive:profile`

```json
{
  "schema_version": 1,
  "priority": 100,
  "match": {
    "entities": ["minecraft:player"],
    "tags": ["#alive:humanoid"],
    "dimensions": ["minecraft:overworld"],
    "predicate": null
  },
  "module_preset": "alive:human_standard",
  "bodypart_layout": "alive:humanoid_6",
  "overrides": {
    "alive:thirst": { "fields": { "decay": { "type": "alive:constant", "value": 0.002 } } }
  },
  "damage_mode": "off"
}
```

匹配优先级：精确 entity > tag > 通配；同优先级冲突报错。

## 5. `alive:module_preset`

```json
{ "schema_version": 1, "modules": ["alive:thirst", "alive:thermal", "alive:stamina"] }
```

## 6. `alive:bodypart_layout`

```json
{
  "schema_version": 1,
  "extends": "alive:humanoid_6",
  "parts": [
    { "id": "head", "parent": null, "outer": 10, "inner": 15, "vital": true,
      "damage_response": { "#alive:slashing": { "outer": 1.0, "inner": 0.3 } } },
    { "id": "left_eye", "parent": "head", "outer": 2, "inner": 2, "vital": false }
  ]
}
```

- 字段用 `outer` / `inner`（皮肤/肌肉的通用化），不用 `skin` / `muscle`。
- `extends` 继承父布局，只写差异。
- `vital: true` 归零走即死。

## 7. `alive:effect`

```json
{
  "schema_version": 1,
  "priority": 100,
  "targets": "player",
  "condition": {
    "type": "alive:all_of",
    "conditions": [
      { "type": "alive:biome", "biome": "#minecraft:is_cold" },
      { "type": "alive:height", "min": 100 },
      { "type": "alive:near_block", "block": "minecraft:campfire", "radius": 4 }
    ]
  },
  "modifiers": [
    { "module": "alive:thermal", "field": "core_temp", "op": "add",
      "value": { "type": "alive:constant", "value": 0.2 },
      "duration": 200, "decay": "linear" }
  ]
}
```

`targets`：`player` | `matched` | `all`，默认 `player`。
原「六类 effect」全部由 condition 节点表达，不设独立 registry。

## 8. `alive:damage_rule`

```json
{
  "schema_version": 1,
  "mode": "observe",
  "match": { "damage_types": ["#alive:slashing"] },
  "routing": {
    "strategy": "weighted_random",
    "weights": { "head": 0.15, "torso": 0.35, "left_arm": 0.15, "left_leg": 0.175, "right_leg": 0.175 }
  },
  "layer": "outer",
  "scale": { "type": "alive:clamp",
    "input": { "type": "alive:div", "a": { "type": "alive:var", "name": "damage.raw" }, "b": 10 },
    "min": 0, "max": 1 },
  "on_hit": [
    { "condition": "alive:bleeding",
      "severity": { "type": "alive:mul", "a": { "type": "alive:var", "name": "damage.raw" }, "b": { "type": "alive:constant", "value": 0.1 } } }
  ]
}
```

`mode`：`off` | `observe` | `active`。全局 `config.enable_damage_system` 优先于此处。

## 9. `alive:environment_sampler`

```json
{ "schema_version": 1, "interval": 20,
  "type": "alive:kjs", "sampler": "kubejs:cabin",
  "variables": ["env.temperature", "env.humidity", "env.pressure"] }
```

`type`：`alive:vanilla` | `alive:kjs` | `alive:provider`。

## 10. 表达式节点

| 类别 | 节点 |
|---|---|
| 常量/变量 | `constant`、`var`、`module` |
| 算术 | `add`、`sub`、`mul`、`div`、`pow`、`neg`、`abs`、`min`、`max`、`clamp`、`floor`、`mod` |
| 插值 | `lerp`、`smoothstep`、`spline` |
| 三角/指数 | `sin`、`cos`、`sqrt`、`log`、`exp` |
| 逻辑 | `gt`、`lt`、`gte`、`lte`、`eq`、`and`、`or`、`not`、`select` |
| 环境/随机 | `env`、`random`（entity UUID + tick + salt 确定性） |

## 11. Condition 节点

`all_of`、`any_of`、`not`、`biome`、`dimension`、`structure`、`near_structure`、`near_block`、`standing_on`、`near_entity`、`entity_type`、`height`、`light`、`weather`、`time`、`difficulty`、`gamemode`、`module_value`、`entity_tag`。

## 12. 命名与黑名单

- KJS 注册 ID 默认 `kubejs:`；JSON 中必须显式写 `kubejs:xxx`。
- `config.disabled_namespaces`（COMMON，默认 `["alive_example"]`）：匹配 namespace 的条目在 Alive 的 Lookup 层标记 disabled，运行时不参与匹配；`/alive validate` 可见。
- 逻辑禁用，不减少客户端同步体积（已知取舍）。

## 13. 版本化

- 每个 registry 条目带 `schema_version`（int）。
- 加载到更高版本：告警并跳过，不猜。
- 加载到更低版本：按当前 Codec 尝试，缺失可选字段用默认。
- `/alive validate` 输出：文件路径、JSON 路径、期望类型、实际类型。

## 14. 本地化（i18n）

Alive 不自建翻译通道，只用原版 `Language` + 标准资源包 `assets/<ns>/lang/<locale>.json`。唯一需要约定的是 **key 由条目 id 派生**。

### key 派生规则（固定，作者依赖）

| 条目 | key |
|---|---|
| module | `alive.module.<ns>.<path>.name` / `.desc` |
| module 字段 | `alive.module.<ns>.<path>.field.<field>.name` |
| module_preset | `alive.module_preset.<ns>.<path>.name` |
| bodypart_layout | `alive.bodypart_layout.<ns>.<path>.name` |
| bodypart 部位 | `alive.bodypart.<ns>.<layout_path>.<part_id>.name` |
| effect | `alive.effect.<ns>.<path>.name` |
| damage_rule | `alive.damage_rule.<ns>.<path>.name` |
| environment_sampler | `alive.sampler.<ns>.<path>.name` |

- `<ns>.<path>` 就是条目 id 的拆分；bodypart 的 part 是布局内局部 id，所以 key 里带 layout 路径。
- `<path>` 原样保留，**`/` 不替换为 `.`**：path 本身允许 `.`，替换会让 `dir1/bleed.v2` 与 `dir1/bleed/v2` 撞成同一个 key。例：`data/mypack/alive/effect/combat/bleeding.json` → id `mypack:combat/bleeding` → key `alive.effect.mypack.combat/bleeding.name`。
- 渲染一律用 `Component.translatable(key)`，不经过任何 Alive 自定义层。
- **id 与文件路径绑定**：移动文件即改变 id 和 key，已有翻译会静默失效。发布后应保持路径稳定。

### 资源包

- 作者在 `assets/<ns>/lang/en_us.json`、`zh_cn.json` 里补齐上述 key。
- 数据包（`data/`）与资源包（`assets/`）是两个分发物；整合包分发时通常同时给，或用服务器资源包强制下发。
- 纯客户端玩家没装资源包会看到 key 原文，这是原版机制的成本，不在 Alive 内解决。

### KJS

- 用 KubeJS 原生 `ClientEvents.lang('zh_cn', event => event.add(key, value))`，直接写进原版 `Language`；key 同样按上表派生。

### 可选工具

- `/alive lang missing`：按当前客户端语言列出已加载条目中缺失翻译的 key（只读原版 `Language`，不维护额外表）。
- `runData` 生成内置条目的 `assets/alive/lang/en_us.json`。
