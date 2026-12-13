# 幻璃 PhantomGlass

微信 8.0.80 的 Xposed 模块，玻璃拟态界面风格。

## 功能

- **防撤回**：对方撤回的消息保留可见
- **扫码解锁**：扫码后自动解锁，免手势
- **玻璃主题**：四套配色（极光 / 樱花 / 深海 / 墨白），深浅色自适应
- **隐私保护**：隐藏在线状态、已读回执等
- **扩展功能**：多项附加开关

## 版本

当前版本 `1.2.1`（versionCode 4），minSdk 26，targetSdk 34。

历史版本：
- `1.2.1` 修复 Android 11+ 安装失败、帧率、统计与导航问题
- `1.2.0` 新增 12 项功能
- `1.1.0` 动漫液体玻璃主题、应用内更新、新图标
- `1.0.0` 首个版本

## 安装

1. 安装 APK
2. LSPosed 中启用模块，作用域只勾选 `com.tencent.mm`
3. 强行停止微信后重新打开

> 作用域不要勾选系统框架，否则会导致无法开机。

## 构建

```
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-arm64
javac → jar → d8 --min-api 26 → aapt package → apksigner
```

注意：targetSdk ≥ 30 时 `resources.arsc` 必须不压缩存储并 4 字节对齐，否则 Android 11+ 安装报 `-124`。

## 作者

baopyi / [@baopyi](https://github.com/baopyi)

下载 https://github.com/Xposed-Modules-Repo/io.github.kyan201314_blip.phantomglass/releases/download/4-1.2.1/-1.3.0.apk

