# 构建与验证

[返回首页](../README.md) · [项目出处](SOURCES.md)

## 获取安装包

普通用户可直接从 [v1.2.0 发布页](https://github.com/CREAYBOYLOVE/Tide/releases/tag/v1.2.0) 下载 `Tide-1.2.0.apk`，无需安装 Android Studio。请同时核对发布页的 `SHA256SUMS.txt`。

| 项目 | 值 |
| --- | --- |
| 最低系统 | Android 8.0（API 26） |
| 正式包名 | `app.tide.xilu` |
| 测试包名 | `app.tide.xilu.qa` |
| 版本 | 1.2.0（versionCode 5） |
| APK SHA-256 | `c3204d232906794800fc17509ef6074789d90e01dd6a22edcb4783a4f5aa87d9` |
| 签名证书 SHA-256 | `199f7a4824c329e950d801cd2cf5d6b1546eb298f8f22e6a247ea29848b99787` |

Windows PowerShell 校验下载文件：

```powershell
Get-FileHash -Algorithm SHA256 -LiteralPath .\Tide-1.2.0.apk
```

## 从源码构建

准备 JDK 17、Android SDK Platform 36 和 Build Tools 35.0.0 或兼容版本。使用 Android Studio 打开仓库根目录，或配置好 `JAVA_HOME` 与 `ANDROID_HOME`。仓库带有 Gradle 8.13 Wrapper，首次构建需要下载依赖。

Windows PowerShell

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease
```

macOS / Linux

```sh
./gradlew testDebugUnitTest assembleDebug assembleRelease
```

- 调试版位于 `app/build/outputs/apk/debug/app-debug.apk`。它与正式版使用不同的应用 ID 和数据目录，适合测试。
- 本地构建的发行版位于 `app/build/outputs/apk/release/app-release-unsigned.apk`。仓库不提供私钥，分发前请自行签名。不同签名不能直接覆盖安装，请勿为测试而卸载含有训练记录的正式版。

## 验证范围

[自动化测试](../app/src/test/java/app/tide/PracticeTest.kt)覆盖阶段边界、收拢与展开、空阶段、分组计数、暂停恢复、参数校验、旧记录读取和试填计划迁移。v1.2.0 的 11 项单元测试已通过。

真机检查覆盖双女声切换、重启应用后选择保留，以及早期版本的动画预览、后台暂停和进程结束后续练。未覆盖所有机型和长时间锁屏场景。实际测试中出现过后台提醒延后，系统省电策略会影响送达时间。

## 权限和本地数据

| 权限 | 用途 |
| --- | --- |
| `POST_NOTIFICATIONS` | 用户设置每日提醒时发送本地通知 |
| `RECEIVE_BOOT_COMPLETED` | 手机重启后尝试重新安排已启用的提醒 |
| `VIBRATE` | 开启振动后提示阶段变化 |

应用不声明联网、录音、定位或通讯录权限。计划、偏好及按日汇总的记录写入本机私有 SharedPreferences，未提供云同步。详见 [AndroidManifest.xml](../app/src/main/AndroidManifest.xml)。
