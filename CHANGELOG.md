# Changelog

## 2.3.6

- 新增 Minecraft 26.3 构建：`mvn package -Pmc26`（Paper API 26.3，Java 25，`api-version: 26.3`），产物 `AsuwiRide-<版本>-mc26.3-{zh,en}.jar`。
- 构建参数化：`pom.xml` 的 `paper.version` / `api.version` / `mc.suffix` 由 profile 控制，普通构建仍是 1.20.1 API + Java 17 字节码。
- GitHub Actions 改为用 JDK 25 同时构建 1.20.x 与 26.3 共四个 jar。
- 已在 Paper 26.3（Java 25）上验证加载、命令与配置生成；骑乘动作未在 26.3 上实测（测试机器人不支持 26.3 协议）。

## 2.3.5

- 修复：蝌蚪座椅会长大变成青蛙（变态会产生新实体，丢失标签和隐形标记，导致残留显形）。现在所有座椅都会锁定年龄。
- 新增：`/ride cleanup frogs` 清理已经变成青蛙的残留（会删除已加载区域内的青蛙，慎用）。
- 新增：`/ride cleanup` 清理残留座椅时兼容旧版本标签（`playerride_seat`、`asisride_seat`）。

## 2.3.4

- 新增：`/ride cleanup` 命令，清理残留/旧版本的座椅实体。
- 启动清理现在同时扫描旧插件名留下的座椅。

## 2.3.3

- 插件改名为 **AsuwiRide**：包名 `me.asuwiride`、权限 `asuwiride.*`、别名 `/asuwiride`、`/asuwicarry`。
- 提供中文默认版（`-zh`）与英文默认版（`-en`）两个构建。

## 2.3.2

- 移除 `asuwiride.bypass` 权限：同意开关对所有人（包括 OP）生效。
- `/ride toggle <玩家>`、`/carry toggle <玩家>` 改用 `asuwiride.admin`。

## 2.3.0

- 内置中文 / 英文两套完整文案，`messages.language` 切换，`/ride reload` 即时生效。

## 2.2.0

- `/ride toggle` 与 `/carry toggle` 拆分为独立开关（允许被骑 / 允许被背互不影响）。

## 2.1.2

- 修复和平难度下敌对生物座椅被原版立刻移除导致“刚骑上就掉”。
- 默认座椅改为 `tadpole`，启动时对敌对生物座椅给出警告。

## 2.1.0

- 默认不再生成座椅实体，直接挂到玩家身上（高度 1.00）。

## 2.0.0

- 重构为单一座椅设计，移除分层与偏移实验。

## 1.x

- 1.0.0 首个版本：`/ride` 骑乘。
- 1.2.0 新增 `/carry` 背人。
- 1.3.0 新增“先输命令、再右键玩家”的选择模式。
- 1.5.0 新增骑乘双方互不伤害；改用无碰撞箱的展示实体座椅。
- 1.6.0 分层座椅（后于 2.0.0 移除）。
- 1.7.x 传送式偏移座椅（实验性，后于 2.0.0 移除）。
