# 单词复读 · 浏览器划词插件

**Chrome、Edge 都支持**（Chromium + Manifest V3）。

网页划词 / 右键，把单词同步到局域网里的手机 App。

## 完整安装说明

请看仓库文档（含 Chrome / Edge 分步截图式步骤与排错）：

→ [docs/浏览器划词插件安装.md](../docs/浏览器划词插件安装.md)

## 最短步骤

1. 手机 App「录入」打开 **局域网接收划词**，复制地址和 Token  
2. Chrome 打开 `chrome://extensions`，或 Edge 打开 `edge://extensions`  
3. 打开开发者模式 → **加载已解压的扩展程序** → 选中本目录  
4. 插件设置里粘贴地址、Token → **测试连接**  
5. 网页选中单词 → 右键 **加入单词复读**

## 接口

- `GET /health`
- `POST /add`（`Authorization: Bearer <token>`，body：`{ "word", "token" }`）
