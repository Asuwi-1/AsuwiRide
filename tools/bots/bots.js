#!/usr/bin/env node
'use strict';

/**
 * 本地假玩家（bot）—— 给插件测试凑人数用。
 *
 * 用法：
 *   node bots.js Alice Bob              连上本机 25565，起两个假玩家
 *   node bots.js Alice Bob Carol        起三个
 *   node bots.js --port 25566 Alice     换个端口
 *   node bots.js --version 1.21.4 Alice 版本自动识别失败时手动指定
 *
 * 运行起来后在终端输入：
 *   Alice /ride Bob      让 Alice 执行一条命令
 *   all /ride list       所有假玩家一起执行
 *   list                 看看谁在线
 *   quit                 退出
 */

const readline = require('readline');
const mineflayer = require('mineflayer');

// ---------------------------------------------------------------- 参数
const options = { host: '127.0.0.1', port: 25565, version: null, names: [] };
const argv = process.argv.slice(2);

for (let i = 0; i < argv.length; i++) {
    const arg = argv[i];
    if (arg === '--host') {
        options.host = argv[++i];
    } else if (arg === '--port') {
        options.port = Number(argv[++i]);
    } else if (arg === '--version') {
        options.version = argv[++i];
    } else if (arg === '--help' || arg === '-h') {
        printHelp();
        process.exit(0);
    } else {
        options.names.push(arg);
    }
}

if (options.names.length === 0) {
    options.names = ['Bot1', 'Bot2'];
}

if (!Number.isFinite(options.port) || options.port <= 0) {
    console.error('端口不对，例如 --port 25565');
    process.exit(1);
}

function printHelp() {
    console.log(`
假玩家（bot）测试工具

  node bots.js [--host 127.0.0.1] [--port 25565] [--version 1.21.4] <名字...>

注意：服务端必须设 online-mode=false，否则假玩家连不进去。
进入后在终端输入 <名字> <命令> 即可，例如：

  Alice /ride Bob
  all /ride list
  list
  quit
`);
}

// ---------------------------------------------------------------- 日志
const log = (who, text) => console.log(`[${who}] ${text}`);

// ---------------------------------------------------------------- 建连接
const bots = new Map();

function createBot(username) {
    const settings = {
        host: options.host,
        port: options.port,
        username,
        auth: 'offline'
    };
    if (options.version) {
        settings.version = options.version;
    }

    const bot = mineflayer.createBot(settings);
    bots.set(username, bot);

    bot.once('spawn', () => {
        log(username, `已进入服务器（${options.host}:${options.port}）`);
        // 假玩家不会自己按 Shift 之类的键，需要的话在这里加动作
    });

    bot.on('message', (message) => {
        const text = message.toString();
        // 过滤掉服务器广播里没人关心的空行
        if (!text.trim()) {
            return;
        }
        log(username, text);
    });

    bot.on('kicked', (reason) => {
        log(username, `被服务器踢出：${typeof reason === 'string' ? reason : JSON.stringify(reason)}`);
        bots.delete(username);
    });

    bot.on('error', (err) => {
        log(username, `连接出错：${err.message}`);
        if (/verify|auth|online/i.test(err.message)) {
            console.log('  ↳ 多半是服务端还开着 online-mode=true，改成 false 再重启服务器');
        }
    });

    bot.on('end', () => {
        log(username, '已断开');
        bots.delete(username);
    });

    return bot;
}

// 稍微错开时间登录，避免同时握手太密集
options.names.forEach((name, index) => {
    setTimeout(() => createBot(name), index * 800);
});

// ---------------------------------------------------------------- 命令行交互
const rl = readline.createInterface({ input: process.stdin, output: process.stdout });

rl.on('line', (raw) => {
    const line = raw.trim();
    if (!line) {
        return;
    }

    if (line === 'quit' || line === 'exit') {
        shutdown();
        return;
    }

    if (line === 'list') {
        console.log(bots.size ? `在线假玩家：${[...bots.keys()].join(', ')}` : '当前没有连上的假玩家');
        return;
    }

    if (line === 'help' || line === '?') {
        printHelp();
        return;
    }

    // all /ride list  → 所有假玩家一起执行
    if (line.startsWith('all ')) {
        const command = line.slice(4).trim();
        for (const [name, bot] of bots) {
            bot.chat(command);
            log(name, `> ${command}`);
        }
        return;
    }

    // Alice /ride Bob  或者  Alice: /ride Bob
    const match = line.match(/^([A-Za-z0-9_]{1,16})\s*:?\s+(.+)$/);
    if (!match) {
        console.log('格式：<名字> <命令>，例如 Alice /ride Bob（输入 help 看帮助）');
        return;
    }

    const [, name, command] = match;
    const bot = bots.get(name);
    if (!bot) {
        console.log(`没有叫 ${name} 的假玩家，当前在线：${[...bots.keys()].join(', ') || '无'}`);
        return;
    }
    bot.chat(command);
    log(name, `> ${command}`);
});

rl.on('close', shutdown);

function shutdown() {
    console.log('\n正在断开所有假玩家...');
    for (const bot of bots.values()) {
        try {
            bot.quit();
        } catch (ignored) {
            // 已经断了就忽略
        }
    }
    bots.clear();
    rl.close();
    setTimeout(() => process.exit(0), 300);
}

process.on('SIGINT', shutdown);
