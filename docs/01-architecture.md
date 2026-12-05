# Alive 架构

## 1. 分层

```
ModuleType（Java/KJS startup 注册，含 Codec schema 与计算逻辑）
    ↑ 被引用
ModuleDefinition（datapack，参数、表达式、阈值、效果）
    ↑ 被引用
ModulePreset（datapack，模块组合）
    ↑ 被引用
Profile（datapack，实体匹配 + preset 引用 + 覆盖）
    ↓ 匹配
InstanceState（AttachmentType 挂在 Entity，运行时状态，服务端权威）
```

全局配置层：`config` 只承载全局开关与默认值，不承载逐实体数值。逐实体数值一律走 datapack / KJS / 命令。

## 2. 模块抽象（五种，不要合并）

| 抽象 | 语义 | 实例 |
|---|---|---|
| `Meter` | 计量条：current / max / buffer / decay | 口渴、水合、体力、氧气扩展、血液量、部位 HP、第三方 mana/stamina 镜像 |
| `Thermal` | 偏离中性的标量 + 舒适带 | 体温 |
| `Nutrient` | 多维向量 + 均衡评分 | 营养 |
| `Condition` | 状态：强度、恶化、持续、治疗 | 出血、感染、骨折、中毒 |
| `Derived` | 由其他值实时计算，不持久化 | 血压、血氧、心率 |

派生量**不存储、不同步**，按需计算。能派生的绝不持久化。

## 3. Tick 模型

每 tick 对每个活跃实体：

```
1. snapshot  ← 冻结所有模块当前值到 Snapshot
2. evaluate  ← 各模块用 Snapshot 求值，产出 delta / modifier 声明
3. clamp     ← 每模块单 tick 变化量上限
4. apply     ← 写入 InstanceState
5. aggregate ← 汇总生机压力
6. sync      ← 脏标记 + 限流发包
```

**关键约束**：第 2 步只读 Snapshot，不读 InstanceState 的实时值。这使模块间互相读取的顺序无关，天然打破循环依赖。

模块执行顺序在快照模型下**不影响结果**，因此无需拓扑排序。

## 4. 表达式引擎

- datapack 中所有可计算字段是 `ValueExpr`，递归 dispatch codec（`type` 字段）。
- 节点集见 `02-data-schema.md`。
- **编译**：加载时编译成 `double[] program`（opcode + 常量池）+ 预分配 `stack` / `vars`，运行时单循环求值。不解释对象树。
- **变量**：`double[] vars`，由 Snapshot + 采样器变量表填充。变量名在编译期校验，未知变量加载即报错。
- **确定性**：`random` 节点以 `entity UUID + tick + salt` 为种子，同一 tick 重算结果一致。
- **熔断**：节点数 ≤1024、深度 ≤64；求值产生 NaN/Inf 时回落默认值并限频告警。
- **热重载**：`/reload` 整体重建编译产物，不迁移状态。

## 5. TimedModifier

所有「改数值」的来源统一到一层：

| 维度 | 取值 |
|---|---|
| 来源 | 模块内建 / 消耗品 / 环境 effect / 第三方 API / KJS / 命令 |
| 目标 | `<module_id>.<field>` |
| 操作 | `add` / `multiply` / `set` / `add_base` |
| 时限 | `permanent` / `duration + decay(none|linear|exp)` |
| 叠加 | 加法合并、乘法连乘、多个 set 取最高优先级 |

规则：**无时限修正每 tick 重新收集、不累积**；只有带时限的才持久化并计时。

## 6. 环境采样器

独立 registry `alive:environment_sampler`，输出**变量表**而非单个温度：

```json
{ "id": "alive_example/kjs_cabin", "interval": 20,
  "type": "alive:kjs", "sampler": "kubejs:cabin" }
```

- `interval` 节流，结果缓存。
- 变量进 `vars`，模块表达式用 `{"type":"alive:var","name":"env.temperature"}` 引用。
- 实现类型：`alive:vanilla`（内置）、`alive:kjs`（脚本注册）、`alive:provider`（Java 外部）。
- 异常 → 保留上次值 + 标记 `stale` + 限频日志，不抛。

**Sable / Aeronautics 兼容 = 注册一个 sampler**，Alive 核心不感知 Sable。

## 7. 生机模型

- 原版 `Health` 是唯一死亡判定。
- 模块只通过「生机压力」间接影响 Health：`vitality_delta` 每 tick 声明，策略为 `sum`。
- 可选 `max_vitality_loss_per_second` 上限（默认关闭，值 `-1`）。
- 每 tick 记录压力来源，供 `/alive trace` 分解。
- 病因（感染、大出血、休克）可用 `AttributeModifier` 临时削减 `MAX_HEALTH`，治愈后归还。
- 致命部位归零 → `kill()`（可配 `kill | damage`）。
- 即死不触发 `LivingDamageEvent`，文档需注明。

## 8. 伤害系统

独立 registry `alive:damage_rule`，默认 `off`。

- 在 `LivingIncomingDamageEvent` 读取**原始伤害**（armor 前），据此计算部位伤害，写入部位状态。原版伤害继续走自己的减伤链。
- 部位伤害独立存储，不受后续 clamp / armor 影响——这是「从另一角度」的全部技术内容。
- `mode`：`off` / `observe` / `active`，按规则粒度配置；`config.enable_damage_system` 为全局总闸。
- 装备对部位/模块的 modifier 走 `DataMap<Item, List<EffectRef>>` + Curios 软依赖。

## 9. 注册表与黑名单

- 所有 datapack registry 条目加载后，由 Alive 自己的 `Lookup` 包装层应用 `disabled_namespaces` 黑名单。
- 黑名单为**逻辑禁用**（不正常加载需要 mixin 加载器，不做）。代价是客户端仍同步数据，可接受。
- 配置放 COMMON，两端一致过滤。
- 引用不存在的条目：跳过 + 告警，不崩溃。

## 10. KJS 集成

- 提供 `KubeJSPlugin`，在插件中注册自定义事件与采样器注册入口。
- KJS 侧 ID 默认命名空间 `kubejs`；**JSON 侧必须显式写 `kubejs:xxx`**，不做省略补全。
- **两阶段校验**：加载期只校验 Codec 结构；引用完整性（sampler / module / profile）推迟到 `ServerEvents.loaded` 之后或首次使用前。
- `/reload` 后脚本重新注册；被删除的采样器运行时回落 vanilla 并标记 `stale`。
- KJS 定义数据包走 `ServerEvents.highPriorityData` 注入 JSON，和 Java 数据包走同一校验路径。

## 11. API 表面

- `alive.api.module`：`ModuleType`、`Meter`、`Modifier`、`ExternalProvider`
- `alive.api.vitals`：`VitalsSnapshot`（HUD/面板/KJS 唯一数据源）
- `alive.api.sampling`：`EnvironmentSampler` 注册
- `alive.api.panel`：`PanelBackend`、`PanelContent`、`AlivePanels`
- `alive.api.kjs`：KJS 绑定与事件

API 包独立、语义版本化，第三方只依赖 `alive_api` 的稳定表面。

## 12. HUD / 面板

- `VitalsSnapshot`：值 + 元数据（id、i18n key、图标 key、颜色、分组、顺序、可见性、格式化），**不含布局**。
- Alive 只提供列表式原版风格 fallback。
- CSSBRe 读 `VitalsSnapshot` 画条；风格化面板由整合包作者用 LDLib2 / KJS 画。
- 面板打开：`AlivePanels.open(viewer, target)` / `canOpen` / `self`，服务端校验 ACL 后发快照，打开期间 5–10 tick 增量刷新。
- ACL 三项：`allow_self_panel`、`allow_other_panel`（含距离与权限）、`allow_panel_via_item`。
- 所有展示文本走 `Component.translatable`，key 派生规则见 `02-data-schema.md` §14。

## 13. 兼容策略

| 对象 | 策略 |
|---|---|
| 原版 hunger / air | 不接管；上限调整走可选 mixin 组（始终 apply、运行时判断） |
| AppleSkin | 监听 `HUDOverlayEvent`，取消并重绘 |
| ParCool | 体力镜像或让位，二选一配置 |
| CSSBRe | 读 `VitalsSnapshot`，Alive 不硬依赖 |
| Dragon Survival | 部位布局数据驱动 + `ExternalProvider` 接管体温/饥饿 |
| Sable / Aeronautics | 环境采样器 + `ExternalProvider`，Alive 不写内建适配 |
| Iron's Spells / Ars | 魔力作为 Meter 镜像，Alive 不扣费 |

## 14. 性能预算

目标：单人 <1 ms/tick，20 人 + 500 实体 <3 ms/tick。

- 只为被 Profile 匹配的实体创建状态（懒加载 Attachment）。
- 分级 tick：玩家每 tick；近处每 4 tick；其余每 20 tick。
- 环境采样按 `interval` 缓存；方块/结构/实体邻近查询限频。
- `alive:effect` 的 `targets` 默认 `player`，非玩家实体只吃 profile 内联模块。
- 网络：脏标记 + 阈值 + 批量，HUD 数据单包聚合。

## 15. 包结构

```
com.alive
  api/            公开接口
  module/         Meter/Thermal/Nutrient/Condition/Derived 框架
  content/        thirst, thermal, stamina, nutrition, blood, wound, bodypart
  data/           codec、registry 类型、默认数据、编译
  platform/       1.21.1 适配层
  client/         HUD、面板、屏幕
  compat/         kubejs, dragonsurvival, ironsspells, ars, parcool, sable, artifacts
  command/
  network/
  mixin/          仅限：FoodData 上限（可选）、Gui 显示（无 CSSBRe 时）
```
