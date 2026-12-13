# 假玩家（bot）测试工具

写插件时最难受的就是“只有我一个人，测不了双人功能”。这个工具用 [mineflayer](https://github.com/PrismarineJS/mineflayer)
在服务端上开出几个**假玩家**，它们是真的登录进服务器、真的会出现在 Tab 列表里、真的能被 `/ride` 骑。

## 前提：测试服要关掉正版验证

假玩家没有正版账号，所以只能连 **`online-mode=false`** 的服务器。

打开测试服的 `server.properties`，改成：

```properties
online-mode=false
```

然后重启服务器。⚠️ 只对**本机测试服**这么做，正式服千万不要关。

正版验证关掉后，你自己的正版客户端照样能进（用你账号的名字），和假玩家互不冲突。

## 安装（只需要做一次）

需要 Node.js 18+（`node -v` 能输出版本号就行）。

```powershell
cd tools\bots
npm.cmd install
```

> PowerShell 里直接敲 `npm` 可能报“禁止运行脚本”，那就用 `npm.cmd`；或者开 `cmd` 窗口执行 `npm install`。

## 使用

1. 先启动测试服，等它出现 `Done (...)`。
2. 在另一个终端：

```powershell
cd tools\bots
node bots.js Alice Bob
```

看到两行“已进入服务器”就成功了。这时游戏里 Tab 列表会多出 Alice、Bob。

3. 在**这个终端里**给假玩家下命令：

```text
Alice /ride Bob          让 Alice 骑 Bob
all /ride list           所有假玩家一起执行
list                     看当前在线假玩家
quit                     退出
```

4. 想开几个就写几个：`node bots.js A B C D E`。
5. 版本识别失败时手动指定：`node bots.js --version 1.21.4 Alice Bob`。

## 怎么测最省事

**1 个真人 + 2 个假玩家** 就能覆盖这个插件的全部场景：

| 想测什么 | 怎么操作 |
| --- | --- |
| 座位高度、有没有穿模 | 你的真实客户端 `/ride Alice`，用眼睛看（假玩家没有画面） |
| 被骑的视角 | 让 `Alice /ride 你的名字`，然后你走动 |
| 人梯 | 你骑 Alice，再让 `Bob /ride 你的名字` |
| 对方关掉“允许被骑” | `Alice /ride toggle`，然后你 `/ride Alice` |

改完插件用 `/reload confirm` 重载，假玩家不用重连，直接继续测。

## 常见问题

| 现象 | 原因 |
| --- | --- |
| `Failed to verify username` | 服务端还是 `online-mode=true` |
| `unsupported protocol version` | 加 `--version 1.21.4` 指定版本 |
| 假玩家不停被踢 | 服务器开了白名单，测试服先 `white-list=false` |
| 命令没反应 | 假玩家名字要和服务端里一致，输入格式是 `<名字> <命令>` |
| 连上后提示 `Unknown command` | 多半连错了服务器（比如你本机还开着一个正式服），用 `--port 测试服端口` 指定 |
