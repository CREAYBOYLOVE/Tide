# 资料与项目出处

[返回首页](../README.md) · [构建与测试](BUILD.md)

## 术后护理

下列资料供读者了解术后护理和一般练习方法。各机构没有为潮息提供个体诊疗意见，项目也未获得这些机构的医学认证。

| 资料 | 在应用中的用途 |
| --- | --- |
| [沈阳市卫生健康委员会 · 痔疮术后无痛治疗，让康复之路更轻松](https://wjw.shenyang.gov.cn/ztzl/xsxxjkdjt/202506/t20250616_4864512.html) | 来自沈阳市肛肠医院的科普，提到病情稳定后再有意识地做提肛运动。应用没有设定自动开始的术后天数。 |
| [Guy’s and St Thomas’ NHS · 痔手术和术后恢复](https://www.guysandstthomas.nhs.uk/health-information/piles-haemorrhoids/surgery) | 区分术后可能出现的少量出血和需要紧急处理的情况。出现大量出血请及时急诊。 |
| [中华中医药学会 · 痔](https://www.cacm.org.cn/spskl/item/?item_id=10009) | 痔病与术后肛门功能锻炼的背景资料。具体训练量应由手术团队结合伤口和症状决定。 |
| [North Tees and Hartlepool NHS · 肛门括约肌练习](https://www.nth.nhs.uk/resources/anal-sphincter-exercises/) | 解释如何轻轻提起肌肉、保持自然呼吸和充分放松。面向控便训练的练习量不能直接套用于术后。 |

## 参考计划

这些资料没有给出适合所有痔疮术后患者的统一节奏。默认数值由不同资料中的一般练习建议和动画设计组合而成，仅作为可编辑的起点。

- **每组 8 次、每天 3 组、每次之间休息至少 5 秒**参考 [Gloucestershire Hospitals NHS 的男性肛门括约肌练习说明](https://www.gloshospitals.nhs.uk/your-visit/patient-information-leaflets/anal-sphincter-exercises-for-men/)。这份资料针对男性控便、控气困难，不能据此推断每位术后患者都适合这一剂量。
- **保持 3 秒**参考[美国国立糖尿病、消化和肾脏疾病研究所（NIDDK）的一般盆底肌练习说明](https://www.niddk.nih.gov/health-information/urologic-diseases/kegel-exercises)。该资料也建议与医疗专业人员商定个人计划。
- **收紧和放松各 1 秒**是为动画和语音衔接设定的过渡时长。按预填值，收紧到保持结束共约 4 秒，再用 1 秒松开，之后休息 5 秒。若医嘱为总共用力 3 秒，应把收紧过程也算进去，具体分配请与医生核对。

计时和预填参数见 [Practice.kt](../app/src/main/java/app/tide/Practice.kt)。完整一次包含收紧、保持、放松和休息。记录表示应用走完了计时流程，无法证明实际动作质量或康复效果。

## 上游代码

本项目是独立维护的 Android 改编版，来源为 [iamshen/Lift](https://github.com/iamshen/Lift)，参考提交 [`1d3a535`](https://github.com/iamshen/Lift/tree/1d3a535ef3a66d3804222a94fd18679ffbdd88af)。感谢原作者 iamshen。上游代码适用 [MIT 许可](../LICENSE-Lift.txt)，版权声明同时随 [APK 内的许可副本](../app/src/main/assets/LICENSE-Lift.txt) 提供。

| 上游位置 | 潮息对应实现与改动 |
| --- | --- |
| [Practice.kt](https://github.com/iamshen/Lift/blob/1d3a535ef3a66d3804222a94fd18679ffbdd88af/android/app/src/main/java/app/lift/Practice.kt) | [阶段计算与记录](../app/src/main/java/app/tide/Practice.kt)。沿用计时思路及余弦缓动，改成可配置的四段动作和逐次保存。 |
| [Reminder.kt](https://github.com/iamshen/Lift/blob/1d3a535ef3a66d3804222a94fd18679ffbdd88af/android/app/src/main/java/app/lift/Reminder.kt) | [每日提醒](../app/src/main/java/app/tide/Reminder.kt)。保留本地闹钟调度，加入已完成目标和通知可用性检查。 |
| [MainActivity.kt](https://github.com/iamshen/Lift/blob/1d3a535ef3a66d3804222a94fd18679ffbdd88af/android/app/src/main/java/app/lift/MainActivity.kt) | [跟练与页面](../app/src/main/java/app/tide/MainActivity.kt)。参考单调时钟和本地日期记录方式，重新实现页面、暂停恢复及计划编辑。 |

## 界面和声音

- [红蓝光花](../app/src/main/java/app/tide/Bloom.kt)由 Android Canvas 实时绘制，配合本项目的[矢量图标](../app/src/main/res/drawable)。未打包原项目的运动桃、勋章、插画或截图。上游的[素材使用说明](https://github.com/iamshen/Lift/blob/1d3a535ef3a66d3804222a94fd18679ffbdd88af/ASSETS.md)与代码许可分别适用。
- 「甜美」与「轻柔」两套普通话提示，使用 [Qwen3-TTS Voice Design](https://huggingface.co/spaces/Qwen/Qwen3-TTS) 按文字描述合成。每套 7 条，经过分句、静音修剪、时长和音量调整。未用真人录音克隆声线，应用也不上传语音或调用在线合成服务。
- [模型说明](https://huggingface.co/Qwen/Qwen3-TTS-12Hz-1.7B-VoiceDesign)列出的 Apache-2.0 许可针对模型本身。仓库中仅提供合成后的提示音频，未分发模型权重。另有两个通过波形合成的提示音。见[音频文件](../app/src/main/res/raw)及[播放逻辑](../app/src/main/java/app/tide/Cues.kt)。

## 构建工具与依赖

- [Gradle Wrapper 8.13](https://gradle.org/release-checksums/) 随项目提供。参见 [Gradle 许可](licenses/GRADLE-LICENSE.txt)与[声明](licenses/GRADLE-NOTICE.txt)。
- 构建使用 [Android Gradle Plugin](https://developer.android.com/build) 和 [Kotlin](https://github.com/JetBrains/kotlin)，单元测试使用 [JUnit 4](https://github.com/junit-team/junit4)。依赖版本见 [根构建文件](../build.gradle)与 [应用构建文件](../app/build.gradle)。
- 各项许可仅覆盖其对应内容。上游代码的 MIT 声明不代表医疗机构背书，也不自动授权转载医疗网站的文字或图片。
