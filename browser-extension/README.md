# 单词复读 · 浏览器划词插件

Chrome / Edge（Manifest V3）：划词后右键「加入单词复读」，同步到局域网手机 App。

## 安装

1. 打开 `chrome://extensions` 或 `edge://extensions`
2. 打开「开发者模式」
3. 「加载已解压的扩展程序」→ 选择本目录 `browser-extension`

## 配对

1. 手机与电脑同一 Wi‑Fi
2. App **录入**页打开「局域网接收划词」
3. 复制「地址」和「Token」
4. 点插件图标 →「打开设置」粘贴并保存 →「测试连接」

## 使用

- 网页上选中单词 → 右键 → **加入单词复读：…**
- 或点插件图标，手动输入后提交

## 接口（App）

- `GET /health` → `{ "ok": true, "app": "WordRepeat" }`
- `POST /add`  
  Headers: `Authorization: Bearer <token>`  
  Body: `{ "word": "latency", "token": "<token>" }`
