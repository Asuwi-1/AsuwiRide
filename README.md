# AsuwiRide —— 玩家骑乘玩家插件

让服务器里的玩家可以**骑到另一个玩家的头上**，并且支持多层叠加（人梯）、自动下车保护、开关与冷却。
纯 Bukkit API 实现，不依赖 NMS，所以 Paper / Spigot / Purpur / 各种分支端都能用。

## 功能

- `/ride <玩家>` 骑到对方身上；按 **Shift** 或再输 `/ride` 下来
- `/ride` 空手输入进入**右键选择**：右键一个玩家就骑上去，再输一次取消
- `/carry <玩家>` 把对方背到背上，`/carry` 放下（方向相反：你是“载具”）
- `/carry` 空手输入同样进入右键选择：右键谁就把谁背起来
- **多层叠加**：A 骑 B、C 再骑 A，层数上限可配置
- **防死循环**：A 骑 B 之后，B 不能再骑 A（也不会出现 A 骑自己）
- **允许/禁止被骑**：每个玩家可以自己关掉，开关存在玩家数据里，重启服务器不丢
- **自动下车**：被骑的人受伤 / 死亡 / 掉线，身上的玩家自动下来
- **骑手保护**：可选让骑手免疫伤害；下车时清零摔落距离，不会被带到高空摔死
- **双方互不伤害**：骑乘/背人这一组内部互相攻击无效，贴在一起时剑不会误伤自己人
- **世界黑名单、最大距离、冷却时间、音效、提示文案** 全部可配置
- 不缓存任何骑乘状态，只读 Bukkit 的载具/乘客关系，因此不会出现“幽灵坐骑”

## 兼容性

| 项目 | 说明 |
| --- | --- |
| 服务端（普通构建） | Paper / Spigot / Purpur 1.20.x；1.21.x 理论可用（未实测） |
| 服务端（`-mc26.3` 构建） | Paper / Purpur 26.3 |
| Java | 普通构建需 Java 17+；`-mc26.3` 构建需 Java 25（26.x 服务端本身要求 Java 25） |
| 依赖 | 无（只用服务端自带 API） |

普通构建用 1.20.1 的 API 编译、声明 `api-version: 1.20`，在 1.20.x 上正常加载，在 1.21.x 和 26.3 上也能加载并响应命令（26.3 上只做了加载/命令测试，没有做完整的骑乘实测）。
`-mc26.3` 构建用 Paper 26.3 的 API 和 Java 25 编译、声明 `api-version: 26.3`，面向 26.3 服务端。

## 安装

1. 把 `target/AsuwiRide-1.0.0.jar` 丢进服务端的 `plugins/` 目录；
2. 启动服务器（会自动生成 `plugins/AsuwiRide/config.yml`）；
3. 进游戏输入 `/ride <玩家名>` 就能骑上去，`/ride` 或按 Shift 下来。

## 命令

| 命令 | 说明 | 权限 |
| --- | --- | --- |
| `/ride <玩家>` | 直接骑到该玩家身上（需要 `asuwiride.direct`） | `asuwiride.direct` |
| `/ride` | 骑着时下车；**有人骑在你身上时把他放下来**；都不是则进入右键选择模式 | `asuwiride.use` |
| `/ride <骑手> <被骑者>` | 管理员强制某玩家骑到某玩家身上 | `asuwiride.admin` |
| `/ride toggle [玩家]` | 开/关「允许被别人骑」（带玩家名需要管理员权限） | `asuwiride.toggle` |
| `/carry toggle [玩家]` | 开/关「允许被别人背」（带玩家名需要管理员权限） | `asuwiride.toggle` |
| `/ride list` | 查看当前谁骑在谁身上 | `asuwiride.list` |
| `/ride reload` | 重载配置 | `asuwiride.reload` |
| `/ride cleanup` | 清理残留/旧版本座椅实体 | `asuwiride.reload` |
| `/ride help` | 帮助 | — |
| `/carry <玩家>` | 直接背起该玩家（需要 `asuwiride.direct`） | `asuwiride.direct` |
| `/carry` | 背着时放下；没背时进入右键选择模式 | `asuwiride.carry` |
| `/carry <背人者> <被背者>` | 管理员强制某人背起某人 | `asuwiride.admin` |

命令别名：`/qc`、`/pride`（骑乘），`/br`、`/beiren`（背人）。
> 原版也有一个 `/ride`（1.12.2 加入的管理员指令），本插件会覆盖它。仍想用原版时输入 `/minecraft:ride`。

## 权限

| 权限 | 默认 | 说明 |
| --- | --- | --- |
| `asuwiride.use` | 所有人 | 骑别人 / 下车 |
| `asuwiride.toggle` | 所有人 | 开关「允许被骑」/「允许被背」 |
| `asuwiride.list` | 所有人 | 查看骑乘关系 |
| `asuwiride.reload` | OP | 重载配置 |
| `asuwiride.carry` | 所有人 | 背人 / 放下背上的人 |
| `asuwiride.direct` | 关闭 | 直接 `/ride <玩家>`、`/carry <玩家>`（含玩家名补全） |
| `asuwiride.admin` | OP | 强制指定两个玩家、开关别人的「允许被骑/被背」 |

## 配置（`plugins/AsuwiRide/config.yml`）

```yaml
settings:
  sneak-to-dismount: true        # Shift 下车
  dismount-on-vehicle-damage: true   # 被骑的人挨打 → 乘客下来
  dismount-on-vehicle-death: true    # 被骑的人死亡 → 乘客下来
  protect-riders: false          # 骑手免疫伤害（PvP 服建议关）
  protect-pair: true             # 骑乘/背人双方互相免疫伤害
  reset-fall-on-dismount: true   # 下车清零摔落距离
  notify-vehicle: true           # 通知被骑的人
  play-sounds: true              # 音效
  max-stack: 3                   # 最多几层玩家叠加
  max-distance: 0                # 最大骑乘距离，0 = 不限
  cooldown-seconds: 3            # 骑乘冷却
  select-timeout-seconds: 15     # 右键选择模式的有效期
  block-client-dismount: true    # 屏蔽客户端自己发来的下车（防“刚骑上就弹出”）
  disabled-worlds:               # 禁止骑乘的世界
    - 'example_world'
  seat:                          # 座椅（默认开启，用被动生物，和平难度也能用）
    enabled: true
    entity: tadpole              # 1.22 格；不要用 silverfish/zombie 等敌对生物
  carry:                         # 背人（同一套机制，方向相反）
    enabled: true
    seat-enabled: true
    seat-entity: tadpole
    allow-attack: false
```

> ⚠️ **敌对生物不能当座椅**：`silverfish`、`zombie` 等属于敌对生物，**和平难度**下会被原版立刻移除，
> 玩家会“刚骑上就掉下来”。被动生物（`tadpole` 1.22 / `chicken` 1.49 / `pig` 1.82）没这个问题。
> 插件启动时会检测并给出警告。想用 `silverfish` 就必须把难度调到简单以上。

### 语言

插件内置中文（`zh_cn`）和英文（`en_us`）两套完整文案：

```yaml
messages:
  language: zh_cn     # 或 en_us
```

改完执行 `/ride reload` 立即生效，不用重启。

`messages` 段里单独写的键会覆盖内置文案，所以想改某一条时加一行即可（没写的键继续用内置的）：

```yaml
messages:
  language: zh_cn
  prefix: '&8[&b骑乘&8] &7'
  ride-success: '&a你骑到了 &f{player} &a身上。'
```

> 从旧版本升级：旧配置里整段中文文案会继续覆盖内置文案。想切英文，请把 `messages` 段里除 `language` 以外的自定义行删掉（或删除 `config.yml` 重新生成）。

改完执行 `/ride reload` 立即生效，不需要重启。

## 右键选择模式

不想记玩家名字时，可以“先输命令、再右键目标”：

```text
/ride      → 右键一个玩家 → 骑上去
/carry     → 右键一个玩家 → 背起来
```

- 有效期默认 15 秒（`settings.select-timeout-seconds`），过期自动失效；
- 再输一次同一个命令会取消选择模式；
- 右键的目标不是玩家 → 提示“请右键一个玩家”，选择模式保留；
- 执行失败（对方身上有人、关了开关等）→ **保留**选择模式，可以直接右键下一个人，不用重输；
- 成功后才消耗选择模式；
- 右键事件会被取消，不会连带触发其它交互。

## 背人

`/carry <玩家>` 和 `/ride <玩家>` 用的是同一套载具机制，区别只有方向：

| 命令 | 意思 | 谁当“载具” |
| --- | --- | --- |
| `/ride <玩家>` | 我坐到你身上 | 对方 |
| `/carry <玩家>` | 你坐到我背上 | 自己 |

- 被背的人按 **Shift** 或发 `/carry` 都能下来；背的人发 `/carry` 放下背上的人。
- 被背的人默认**不能攻击**（`settings.carry.allow-attack: false`），防止“移动炮台”。
- 被背的人同样受 `/carry toggle` 开关的限制。
- `/ride list` 会分别显示“骑在”和“背着”。
- 同样的限制：**没法真的“在背后”**，只能抬高，所以看起来像“扛在肩上”。高度由 `settings.carry.seat-entity` 决定（默认 `pig`，约 1.82 格，和骑乘一样贴合）。


## 上服部署（权限组 / LuckPerms）

插件用的是服务端标准的 Bukkit 权限节点，本身不带权限管理，配合 LuckPerms 就能按组发放。

### 默认权限

| 节点 | 默认 | 说明 |
| --- | --- | --- |
| `asuwiride.use` | 所有人 | 进入骑乘选择模式 / 下车 |
| `asuwiride.carry` | 所有人 | 进入背人选择模式 / 放下 |
| `asuwiride.toggle` | 所有人 | 开关「允许被骑」/「允许被背」 |
| `asuwiride.list` | 所有人 | 查看骑乘关系 |
| `asuwiride.direct` | **关闭** | 直接 `/ride <玩家>`、`/carry <玩家>` 指定目标 |
| `asuwiride.admin` | OP | 强制指定两个玩家、开关别人的「允许被骑/被背」 |
| `asuwiride.reload` | OP | 重载配置 |

> 没有 `asuwiride.direct` / `asuwiride.admin` 的玩家，`/ride <Tab>`、`/carry <Tab>` 里**不会出现玩家名**，
> 只补全子命令；输入 `/ride 某玩家` 也会被拒绝并提示改用右键选择。

### 用 LuckPerms 按组配置

1. 把 `LuckPerms.jar` 放进 `plugins/`，重启服务器；
2. 给默认组开基础功能：

```text
/lp group default permission set asuwiride.use true
/lp group default permission set asuwiride.carry true
/lp group default permission set asuwiride.toggle true
/lp group default permission set asuwiride.list true
```

3. 只给 VIP/管理组额外权限：

```text
/lp group vip permission set asuwiride.direct true
/lp group admin permission set asuwiride.reload true
```

4. 想只给特定组用，先把默认组关掉再单独开：

```text
/lp group default permission set asuwiride.use false
/lp group vip permission set asuwiride.use true
```

5. 验证某个玩家的实际权限：

```text
/lp user <玩家名> permission check asuwiride.use
```

> 装 LuckPerms 后以它的数据为准；`plugin.yml` 里的 `default` 只是“没有其它权限插件时”的默认值。

### 上服前检查清单

- 备份 `plugins/AsuwiRide/config.yml`；
- `max-stack` 建议 2~3，`cooldown-seconds` 建议 3~5；
- `disabled-worlds` 填活动世界 / 副本世界，避免在剧情里叠人；
- PvP 服建议保持 `protect-riders: false`、`carry.allow-attack: false`；
- 万一有残留座椅（服务器崩溃等），管理员可以一键清理：`/kill @e[tag=asuwiride_seat]`；
- 每次骑乘 / 背人会生成 1 个隐形实体，下车 5 tick 后自动删除，正常使用不会堆积；如果在线人数多，观察一下 TPS 和实体数；
- 和反作弊、传送类插件一起用时，先小范围试一下。

## 构建

需要 JDK 17+ 和 Maven：

```bash
mvn package
# 产物：target/AsuwiRide-1.4.2.jar
```

Windows 下如果没装 Maven，可以下载 [Maven 3.9.x](https://maven.apache.org/download.cgi) 解压后执行 `bin\mvn.cmd package`。

## 实现说明

- 骑乘直接用 `Player#addPassenger(...)` 完成，位置同步、跨维度、传送全部交给原版处理，所以不会出现坐骑抖动或位置回弹。
- 所有层使用同一种座椅实体（`settings.seat.entity` / `settings.carry.seat-entity`），不再区分第一层与上层。
- 刚骑上去 1.2 秒内会忽略客户端自己发来的“下车”（有些客户端在按着 Shift 右键时会立刻发一次），
  避免“刚骑上就弹出来”；插件主动下车、秒后的 Shift 下车都不受影响。
- 座位高度：原版玩家作为载具的乘客挂点是 `(0,0,0)`，骑手会整个嵌在对方身体里，第一人称视线直接被对方脑袋挡住。
  这个偏移在协议层没有对应字段——客户端是按“载具实体类型”算座椅高度的，所以插件会在骑手和被骑者之间插一个
  **隐形座椅实体**（默认村民）把骑手抬高，详见下面「座位高度」。
- 插件不保存“谁骑着谁”，`player.getVehicle()` 就是唯一数据源（座椅会被自动跳过），重载、掉线、死亡后不会残留关系。

## 座位高度（贴合程度）

第一人称骑在别人身上时，原版把玩家当载具的乘客挂点算成 1.35 格，骑手会压在对方头顶附近。
插件会在骑手和被骑者之间插一个**隐形座椅实体**，最终高度由座椅实体类型决定。

实测（Paper 1.20.1，骑手脚底相对被骑者脚底；对方头顶在 1.8 格）：

| `settings.seat.entity` | 高度 | 与头顶间隙 | 感觉 |
| --- | --- | --- | --- |
| `item_display`（默认） | 1.000 | -0.80 | 无碰撞箱、不挡交互；身体和对方重叠 |
| `tadpole` | 1.225 | -0.58 | 最低的生物，大半个身体插进对方躯干 |
| `endermite` / `silverfish` | 1.325 | -0.48 | 很低 |
| `axolotl` | 1.455 | -0.35 | 低 |
| `chicken` | 1.490 | -0.31 | 明显更低，腿插得深 |
| `bee` | 1.590 | -0.21 | 低 |
| `bat` | 1.675 | -0.13 | 腿插进头里一点 |
| `wolf` | 1.777 | -0.02 | 刚好贴住 |
| `pig` | 1.815 | **+0.02** | 几乎完全贴合（但会挡交互） |
| `parrot` | 1.815 | +0.02 | 同上 |
| `allay` | 1.850 | +0.05 | 一点点悬空 |
| `skeleton` | 1.892 | +0.09 | 一点点悬空 |
| `vex` | 2.000 | +0.20 | 小幅悬空 |
| `zombie` | 2.012 | +0.21 | 小幅悬空 |
| `sheep` | 2.115 | +0.32 | 悬空 |
| `cow` | 2.190 | +0.39 | 悬空 |
| `horse` | 2.340 | +0.54 | 悬空明显 |
| `villager` | 2.462 | +0.66 | 旧默认，就是你会看到的那道缝 |
| `armor_stand` | 2.581 | +0.78 | 比想象中高 |
| `iron_golem` | 3.025 | +1.23 | 很高 |
| `enderman` | 3.175 | +1.38 | 最高 |

> 注意：座位高度并不严格等于“1.35 + 实体挂点”，它会随实体尺寸变化，所以蝌蚪能低到 1.225（低于玩家载具的 1.35）。

### 挡交互怎么办

生物座椅都有**碰撞箱**，高度越高，箱子越容易罩住被骑者的脑袋——这时两个人点方块/实体都会被这个隐形箱子吃掉。

而且**不能靠“隐藏座椅实体”解决**：客户端渲染乘客位置时是根据载具链本地计算的（骑手 → 座椅 → 被骑者），
把座椅从别人的客户端藏掉，别人就算不出骑手在哪，会看到“骑手站在原地不动”（1.5.2 试过，1.5.3 已撤回）。

所以只有两条路：

- **要双方都能正常点** → 用展示实体 `item_display`（默认，宽高 0、无碰撞箱），高度固定 1.0；
- **要“坐在头顶”的外观** → 用生物座椅，并接受被骑者（以及骑手往脚下点时）可能点不到方块。

### 背人（和骑乘同一套机制）

`/carry` 和 `/ride` 用的是**完全相同**的挂载式生物座椅，只是方向相反：

| 命令 | 意思 | 谁当“载具” |
| --- | --- | --- |
| `/ride <玩家>` | 我坐到你身上 | 对方 |
| `/carry <玩家>` | 你坐到我背上 | 自己 |

- 背人默认座椅 `silverfish`（和骑乘一样），高度约 1.33 格；
- 背上有人时再输一次 `/carry` 就会把骑手放下来；
- 被背的人按 **Shift** 也能下来；被背的人默认**不能攻击**（`settings.carry.allow-attack: false`）；
- 双方互相攻击无效（`protect-pair`），`/ride list` 会显示成“背着”。

> 1.9.0 起**移除了传送式偏移**（每 tick 传送座椅那套）：它会带来抖动和碰撞挤压，且需要不断脱挂乘客。
> 现在骑乘和背人都是原版乘客机制，位置完全平滑。

### 分层座椅（默认）

既然挡点击的只有“贴着最底下那个人”的那张座椅，那就分两层配：

| 层 | 配置 | 默认 | 原因 |
| --- | --- | --- | --- |
| 第一层（直接坐在最底下的人身上） | `settings.seat.entity` | `silverfish` | 生物座椅，高约 1.33 格 |
| 第二层及以上 | `settings.seat.upper-entity` | `silverfish` | 同上 |

背人同理：`settings.carry.seat-entity`（第一层）/ `settings.carry.upper-seat-entity`（第二层起）。

实测：A 骑 B 时生成 `silverfish`；C 再骑 A 时上层再生成一个 `silverfish`；逐层下车，两层座椅分别被清理。

```yaml
settings:
  seat:
    entity: item_display   # 默认，不挡交互
    # entity: pig          # 想要“坐在头顶”的外观就换生物，但要接受偶尔点不到方块
```

背人同理，默认 `settings.carry.seat-entity: item_display`。

**怎么调**：

```yaml
settings:
  seat:
    entity: pig     # 换成表里任意一个名字
```

保存 → `/ride reload` → **下来再骑一次**（座椅是骑上去那一刻生成的）。

- 间隙为负 = 骑手脚底嵌进对方头里，数值越大嵌得越深；为正 = 悬空。
- 只能在这些实体之间跳变，**没法填任意小数**：座位点是客户端按“载具实体类型”算的，
  协议里没有偏移字段，这是原版限制。
- 换成表里没有的实体也能试（任何可生成的生物都行），只是高度要自己看。
- `settings.carry.seat-entity` 是背人用的，规则完全一样。

## 已验证

- **Paper 1.21.4**：3 个协议客户端跑 17 项端到端用例，全部通过（骑上、三层叠加、防成环、座位占用、
  Shift 下车、受伤下车、开关、叠乘上限、重载、不踢人）。
- **Paper 1.20.1**：20 项用例全部通过，额外验证了隐形座椅——骑手实际抬高 2.462 格、
  下车/掉线后座椅实体被删干净、没有残留隐形实体。
- **Paper 1.20.1（1.2.0 背人）**：20 项用例全部通过——背人提示、抬高 1.815 格、被背的人攻击无效、
  `/ride list` 区分“背着/骑在”、放下与 Shift 下车、座椅清理、开关与骑乘回归。
- **Paper 1.20.1（1.3.0 右键选择）**：18 项用例全部通过——`/ride`、`/carry` 空手进入选择模式、
  右键玩家执行、再输一次取消、失败保留选择、超时失效、座椅清理、无人被踢。
- **Paper 1.20.1（1.4.1 下车悬空修复）**：`/ride` 下车、Shift 下车、`/carry` 放下、被背者受伤解除
  四条路径全部验证“落地位置 = 地面”，且无残留座椅。
- **Paper 1.20.1（1.5.1 互伤保护 + 不挡交互）**：骑乘双方互相攻击无效（20→20）、下车后恢复伤害、
  展示实体座椅可正常骑乘并落地、无残留座椅。
- **Paper 1.20.1（1.5.3 撤回座椅隐藏）**：1.5.2 的“只把座椅发给骑手”会让被骑者看到骑手站在原地
  （客户端靠载具链本地算乘客位置），已撤回，恢复所有人画面正常。
- **Paper 1.20.1（1.6.0 分层座椅）**：第一层生成 `item_display`、第二层生成 `pig`，
  逐层下车时两层座椅分别清理，服务端关系清空。
- **Paper 1.20.1（2.3.2 开关对所有人生效）**：权限开关对包括 OP 在内的所有人生效；
  `/ride toggle <玩家>`、`/carry toggle <玩家>` 需要 `asuwiride.admin`。
- **Paper 1.20.1（2.3.0 双语）**：内置 `zh_cn` / `en_us` 两套文案，`messages.language` 选择，`/ride reload` 即时切换；
  旧配置里的自定义文案仍会覆盖内置文案。
- **Paper 1.20.1（2.2.0 开关拆分）**：`/ride toggle` 只控制「允许被骑」，新增 `/carry toggle` 控制「允许被背」；
  关掉被骑后别人骑不上但仍能背，反之亦然；管理员可以用 `/ride toggle <玩家>`、`/carry toggle <玩家>` 改别人的开关。

## 本地测试（只有一个人也能测双人功能）

项目自带 `tools/bots` 假玩家工具，能在测试服里开出若干个“真的登录进服务器”的假玩家，
配合你自己的客户端就能测骑乘。用法见 [tools/bots/README.md](tools/bots/README.md)：

```powershell
cd tools\bots
npm.cmd install
node bots.js Alice Bob        # 服务端需要 online-mode=false
```

## 构建

需要 Maven；普通构建用 JDK 17+，26.3 构建需要 JDK 25：

```bash
# 1.20.x 中文版：AsuwiRide-<版本>-zh.jar
mvn clean package

# 1.20.x 英文版：AsuwiRide-<版本>-en.jar
mvn package -Plang-en

# 26.3 中文版：AsuwiRide-<版本>-mc26.3-zh.jar（需要 JDK 25）
mvn clean package -Pmc26

# 26.3 英文版：AsuwiRide-<版本>-mc26.3-en.jar
mvn package -Pmc26,lang-en
```

产物在 `target/` 下。同一服务端版本的两个 jar 功能完全相同，只有首次生成的 `config.yml` 里 `messages.language` 默认值不同；`-mc26.3` 构建用 Paper 26.3 API 编译（`api-version: 26.3`，Java 25 字节码）。

推送 `v*` 标签（如 `v2.3.6`）时，GitHub Actions 会用 JDK 25 构建全部四个 jar 并创建 Release：

```bash
git tag v2.3.6
git push origin v2.3.6
```

## 源码与反馈

- 源码 / Issue：GitHub 仓库（本页面右上角 Source 链接）
- 更新记录：[CHANGELOG.md](CHANGELOG.md)
- 许可证：[MIT](LICENSE)

## 已知限制

- 一个玩家同时只能被一个人直接骑（原版 `addPassenger` 的限制），人梯需要一层一层叠，不能一个头顶两个人。
- 骑手跟着载具移动，载具跑多快骑手就多快，本插件不提供加速/飞行。
- 如果其它插件在骑乘中途把乘客传送到别处，原版会直接把他从座位上拽下来，这属于正常行为。
