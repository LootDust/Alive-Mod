# Alive 路线图

> 目标：先验证架构，再堆内容。每个 Phase 都有可验收产出，不验收不进入下一阶段。

## 时间基准

全职约 4–6 个月到 1.0；业余约 9–12 个月。Phase 0–2 即可发 0.x。

## Phase 0 — 垂直切片（已完成）

**目标**：用最小的一个模块把全链路打通，验证架构。

**交付**
- 表达式引擎：`constant / var / add / sub / mul / div / clamp / gt / lt / select`，编译为扁平指令，快照求值
- `alive:module`、`alive:profile`、`alive:effect` 三个 registry + Codec
- 一个 Meter：口渴 + 水合
- `AttachmentType` 状态 + 脏标记同步
- 内置极简 HUD
- `/alive` 命令：`module`、`profile`、`trace`、`export`、`simulate`、`validate`、`refresh`
- KJS：`KubeJSPlugin` 骨架、`ServerEvents.highPriorityData` 注入 JSON、采样器注册事件

**验收**（一条即可）
`/reload` 后共改：口渴衰减速率、新增一条热汤 `ConsumeEffect`、新增一条寒冷群系 effect。三者全部即时生效；KJS 能生成等价 JSON；`/alive trace` 能分解出生机压力来源。

**风险**
- 两阶段校验的时机：KJS 脚本与 datapack 加载顺序不固定，必须验证
- 快照模型在单模块时看不出价值，要刻意留测试点

**完工记录**

实际交付：

- 表达式引擎（树求值；扁平指令编译推迟到 Phase 1）
- `alive:module` / `alive:profile` / `alive:effect` + `alive:consume` DataMap
- 口渴模块、阈值 + `alive:mob_effect`、群系效果、消耗品效果
- Attachment 状态、网络同步、HUD 水滴条、模块集合变更全量同步
- 命令组：module list / get / get all / set / prune / reset / refresh / trace / simulate / export / validate / tick freeze|unfreeze|step|sprint
- 中英本地化
- KubeJS 插件骨架

未完成（转入 Phase 1）：

- `ServerEvents.highPriorityData` 示例
- `/alive trace` 的生机压力来源（生机模型在 Phase 1）
- 表达式扁平指令编译

## Phase 1 — 框架固化（2–3 周）

**交付**
- 五种模块抽象全部落地（Meter/Thermal/Nutrient/Condition/Derived）
- 完整表达式节点 + condition 节点
- `TimedModifier` 统一通道
- `module_preset`、`bodypart_layout`（只定义、不实现伤害路由）
- `environment_sampler` registry + `alive:vanilla` 实现
- 生机聚合（sum）+ 压力来源追踪 + 可选每秒上限
- `MAX_HEALTH` 削减通道
- `VitalsSnapshot` 统一数据源
- HUD 布局系统：`assets/alive/hud/layout.json` + `RegisterGuiLayersEvent#wrapLayer` 平移原版条，见 `04-hud-layout.md`
- `/alive simulate` 输出 N tick 推演

**验收**
用 `bodypart_layout` 的 `extends` 定义 20 部位布局并加载成功；用 `simulate` 演示「连续 600 tick 不喝水」的数值轨迹，不改变游戏状态。

## Phase 2 — 基础模块（3–4 周）

**交付**
- 体力（含睡眠/疲劳）
- 体温（环境模型：群系、高度、维度、方块热源、水/雨、保温值）
- 营养（`DataMap<Item, NutrientProfile>` + 均衡评分）
- `alive:vanilla` 采样器完整实现
- 伤害系统 `observe` 模式（只记录，不施加）
- AppleSkin `HUDOverlayEvent` 适配、ParCool 体力镜像
- 内置列表面板 + `PanelBackend` 骨架

**验收**
- 三人服务器：一人正常、一人异常热、一人在飞艇式高海拔，HUD 与面板数据正确
- 关闭体力模块后，相关 HUD 消失且无残留 modifier
- `observe` 模式下受伤，部位记录正确但 Health 无变化

## Phase 3 — 医疗层（4–6 周）

**交付**
- 血液量、出血（伤口栈）、感染、疼痛
- `alive:damage_rule` registry + 三态（off/observe/active）
- 部位伤害路由 + outer/inner 双生命值
- 致命部位即死、非致命部位生机压力
- 治疗物品 / 手术 / 药物（示例）
- 装备 modifier：`DataMap<Item, List<EffectRef>>` + Curios 软依赖
- `MAX_HEALTH` 削减与恢复

**验收**
- 同一把武器打玩家与打「启用部位的 Boss」，部位记录一致；Boss 的 `observe` 不改变其 Health
- `active` 模式下部位归零触发预期后果；关闭总闸后全部回退原版行为
- 死亡重生后状态按策略重置

## Phase 4 — 生态与兼容（持续）

**交付**
- CSSBRe 条对接（读 `VitalsSnapshot`）
- `PanelBackend` 的 LDLib2 实现
- KJS 完整 API + 文档 + 示例脚本
- Sable / Aeronautics 采样器示例
- Dragon Survival 部位布局示例
- Iron's Spells / Ars 魔力镜像示例
- 三套整合包作者可复制的示例包

**验收**
作者能在不改 Java 的前提下，完成「新增一个自定义模块 + 一个采样器 + 一条伤害规则 + 面板里加一行」。

## Phase 5 — 维护期

- 风格化面板主题（未知伤亡式、ViScriptShop 式各一套，用户自选）
- 性能压测（500 实体）与优化
- 文档站、示例整合包
- 1.21.1 → 后续版本移植评估

## 跨阶段风险

| 风险 | 缓解 |
|---|---|
| 表达式/condition 组合爆炸导致加载慢 | 编译期常量折叠 + 节点数上限 |
| 非玩家实体环境 effect 拖垮 TPS | `targets` 默认 player；分级 tick |
| 与 Sable 等侵入性模组 mixin 冲突 | Alive 的 mixin 面只保留 FoodData/Gui 两项 |
| `setHealth` 静默伤害导致第三方受伤监听失效 | 默认 `observe`；`active` 文档明示代价 |
| 20 部位 UI 工作量 | 列表式先行，人体图延后 |
| datapack schema 过早发布后难改 | Phase 0 只开三个 registry |

## 待定

1. `alive:nutrient` 的向量维度与均衡函数的具体形状（Phase 2 前定）
2. 部位伤害的「层」在装备格挡下的优先级（Phase 3 前定）
3. 是否提供 `alive:derived` 的持久化开关（默认不持久化）
