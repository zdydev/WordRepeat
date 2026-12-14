# 安装 Android Studio（给这台电脑）

给客户做 Android 应用，用 Android Studio。语言用 Kotlin，界面用 Jetpack Compose。开发时用电脑上的模拟器，先不插手机。

这篇按 2026-12-12 的官网核对。页面上如果出现更新的版本，下页面上标着 Windows 64 位、Recommended 的那个 exe。

这台电脑是 64 位 Windows 11，Intel Core Ultra 5，内存 32 GB，C 盘剩余约 200 GB。虚拟化已经开着，模拟器可以直接用，不用进 BIOS。

## 只要下载这一个

国内打不开 `developer.android.com` 时，优先用 Google **中国域名**（内容同源，通常能开）：

| 用途 | 地址 |
|---|---|
| **推荐下载页（国内）** | https://developer.android.google.cn/studio |
| 中文安装说明 | https://developer.android.google.cn/studio/install?hl=zh-cn |
| 国际官网（常打不开） | https://developer.android.com/studio |

| 下载什么 | 选哪个文件 |
|---|---|
| Android Studio | Windows 64 位、标着 Recommended 的 `.exe`（约 1.5 GB；文件名会随版本变，例如 `android-studio-*-windows.exe`） |

页面上先同意协议，再下 Windows 那一行的 exe。

### 其它国内镜像（备用）

若 `google.cn` 也慢，可到这些站找同名 Windows 安装包（核对文件名/体积；有条件再对一下官网公布的校验和）：

- https://mirrors.tuna.tsinghua.edu.cn/android/repository/  
  （清华：偏 SDK/系统镜像；Studio 安装包有时在其它目录或需从 google.cn 下）
- https://mirrors.cloud.tencent.com/gradle/ 等镜像主要服务依赖，**安装包仍优先 google.cn**
- 社区整理站（非官方，谨慎）：https://www.androiddevtools.cn/

装好 Studio 后，**SDK / 模拟器镜像**建议在 Android Studio → Settings → Plugins/SDK 相关里配国内代理或镜像（如清华 `https://mirrors.tuna.tsinghua.edu.cn/android/repository/`），否则向导下 SDK 也会很慢。

模拟器不用单独下载，装 Android Studio 时会带上。系统镜像在软件里面下：  
https://developer.android.google.cn/studio/run/emulator?hl=zh-cn

JDK、Kotlin、Gradle、Android SDK 都由 Android Studio 的安装向导带上，不用另外找安装包。

## 这些不用下载

- 不要再装一个 JDK。系统里的 `java` 是 Java 8，Android Studio 用它自带的 JDK，不要把 `JAVA_HOME` 改成 Java 8。
- 不要单独下 Kotlin、Gradle，也不要下华为手机助手。
- 电脑里已有 Visual Studio 的 Android SDK，在 `C:\Program Files (x86)\Android\android-sdk`。留给原来的 .NET 用，Android Studio 向导问 SDK 放哪时，用它建议的默认位置（你的用户目录），不要指到这一份上。

## 安装 Android Studio

1. 双击 `android-studio-rabbit3-windows.exe`。
2. 一路下一步。组件保持默认，里面要有 Android SDK 和 Android Virtual Device。
3. 装完打开 Android Studio。
4. 向导里选 Standard。
5. 主题随便。接下来会下载 SDK 和模拟器，全部接受许可（Accept），等它下完。这一步比较久。
6. 下完后看一眼 SDK 位置：欢迎页右上角更多操作（More Actions）→ SDK Manager。记下 Android SDK Location。一般是 `C:\Users\Administrator\AppData\Local\Android\Sdk`。

SDK Manager 里确认这四项是已安装：

- Android SDK Platform（向导装的最新一项即可）
- Android SDK Build-Tools
- Android SDK Platform-Tools
- Android Emulator

## 做一个模拟器

1. 欢迎页 → More Actions → Virtual Device Manager。
2. 点 Create Device。
3. 手机选 Phone 里的一个 Pixel，下一步。
4. 系统镜像选推荐的那个。旁边有下载图标就先点下载，下完再选它，下一步。
5. 名字不用改，Finish。
6. 列表里这个模拟器右边的三角，点一下。第一次启动要等几分钟，看到安卓桌面即可关掉。

只留这一台模拟器。多开几台会占内存。

## 确认环境能用

1. Android Studio 欢迎页 → New Project。
2. 选 Phone and Tablet 里的 Empty Activity（说明里带 Jetpack Compose 的那个）。
3. 语言选 Kotlin，最低系统版本保持默认即可。
4. 等右下角 Gradle 同步结束。
5. 顶部设备列表选刚才那台模拟器，点运行（绿色三角）。
6. 模拟器里出现这个空应用，环境就好了。

模拟器里有谷歌服务，华为 Nova 8 没有。日常开发用模拟器。要确认客户的华为手机能不能用，以后再装到真机上看一次。第一支应用先不要加谷歌地图、谷歌登录、Firebase。
