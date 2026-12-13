# 单词复读

自己用的安卓应用：平时把要练的词粘进词库，骑车时点播放，锁屏后按顺序或随机把词读出来，每个词后面留一段跟读时间。

用 Android Studio 打开本目录。Kotlin + Jetpack Compose，包名 `local.wordrepeat`。方案见 `docs/单词复读App开发方案.md`。

## 已实现（第一版）

- **录入**：多行粘贴 → 去标点/小写 → 下载美音并缓存到 `files/audio/`；可一键导入内置 **AI / 开发词包**（`agent`、`prompt`、`RAG` 等，列表见 `docs/ai-dev-wordpack.txt`）
- **词库**：列表、播放次数、左滑删除（含音频文件）、重新获取发音；词条持久化在 `files/words.json`
- **播放**：大播放键、顺序/随机、跟读间隔、语速、当前词；前台服务 + MediaSession + 音频焦点
- **音源链**：本地缓存 → 有道 `type=2`（校验 >1KB）→ Free Dictionary → 系统 TTS

## 另一台电脑怎么跑

1. `git clone` / `git pull` 本仓库
2. 按 `local.properties.template` 配置本机 `sdk.dir`
3. Android Studio 打开工程，同步 Gradle，装到手机

公共约定在 `local.wordrepeat.common`：业务失败用 `ApiResult`，`ResultCode == 0` 为成功。
