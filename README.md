# 拾光课表 (LumiClass)

一款同时适配 **`372×430` 安卓智能手表** 与 **安卓手机原生大屏** 的高中课程表应用（原「腕上课表」），支持 **全局界面控件无损缩放**、**可扩展主题模板体系（流光极光 / 纯黑 OLED 极简黑白灰）**、**单双周独立开关**、**同类课程教室与老师自动同步**、**5 步新手引导**，以及 **轻量公告与 GitHub Releases 更新检查**。核心课表数据 100% 本地存储，零广告、零音频响铃权限，全面适配无物理返回键、无旋转表冠的全触屏手表操作习惯。

> 可前往本仓库 [Releases](https://github.com/5h1iky/LumiClass/releases) 页面直接下载最新安装包（APK）。

---

## 核心特性

### 1. 手表 × 手机双形态原生界面
- **自动识别设备形态**：装在手机上默认进入 **手机原生大屏 UI**（底栏四页横滑 + 完整科目与教室表格 + 快捷作息入口）；装在手表（短边 `<= 640px`）上自动 100% 全屏进入 **手表触屏 UI**。
- **随时按需切换**：在「设置 → 设备界面形态」可在 `自动 / 手机版 / 手表版` 间自由切换；切至「手表版」可在手机上以金属表壳实机预览 `372×430`、`320×380`、`410×502`、`466×466 圆表` 等多种尺寸。
- **全局界面缩放 & 字号微调**：支持 `70% ~ 140%` 全局控件等比缩放、`80% ~ 130%` 独立字号调节、`0 ~ 20dp` 四角安全边距与圆形表盘适配，手表端顶栏长按 `2.5s` 可一键恢复 `100%` 默认缩放。

### 2. 可扩展主题模板体系
- **流光极光（Aurora Glow）**：低功耗暖炭曜石暗底 + 随学科流转的三重极光背景辉光 + 14 组跨色相三段渐变色板，高频科目色相完全错开。
- **极简黑白灰（Minimal Mono）**：纯黑 `#000000` OLED 底面 + 五阶灰度层次 + 亮白高对比度焦点边框，极致克制省电。
- 所有主题统一托管于 `ThemeTemplateRegistry`，支持后续无缝扩展更多视觉皮肤模板。

### 3. 5 步首次启动新手引导
新安装自动进入 5 步向导（之后随时可在设置中重跑）：
1. **全局缩放与字号校准**（先调舒服再看后续页面，实时生效）
2. **视觉主题模板预览**（1:1 正方圆角宝石课程块，实时换肤）
3. **周休制度与单双周独立开关**（适配高一/高二 5 天双休、高三 6 天单休、7 天住校；单双周开关独立控制，关闭不丢失周休天数与双周历史数据）
4. **作息时间核对与当场微调**（住校 12 节 / 走读 9 节模板 + 点任意节次直接 `-5/-1/+1/+5` 调时与自动顺延）
5. **初始排课、目标考试倒计时与课堂静音轻震偏好**

### 4. 贴合中国高中作息的实用工具箱
- **同类课自动同步教室与老师**：修改任一节课的教室或任课老师，默认自动同步至全周所有相同主科目与学科默认值（不覆盖每节各自的课堂备忘 `noteTag`）；支持在「设置」或「排课编辑页」一键关闭以应对走班/特殊情况。
- **此刻看板 / 今日时间流 / 全周课表**：精确 `MM:SS` 下课倒计时、课间下节预告、放学后明日早课预告、临时调休（过零点自动复原）、考试倒计时、课堂静音轻震提醒与 JSON 导入导出备份。
- **公告与检查更新**：启动静默拉取仓库 [`announce.json`](announce.json)（GitHub Contents API 零缓存优先 + jsDelivr 双节点兜底 + HTTPS 域名白名单 + 本地已读去重），并在「设置 → 公告与检查更新」支持查看当前公告与检测 GitHub Releases 新版本。
- **关于作者页**：内置 GitHub 开源仓库、作者个人主页、B 站主页与 MIT 协议入口，无浏览器手表自动降级复制链接。

---

## 技术栈与权限说明

- **语言与 UI**：Kotlin + Jetpack Compose（Material 3 + Material Icons Extended）
- **持久化**：`kotlinx-serialization-json` 本地原子文件读写（零 Room/KSP 依赖）
- **兼容范围**：`minSdk = 24`（Android 7.0）~ `targetSdk = 36`（Android 16），不依赖 Wear OS 共享库，通吃国产安卓手表、Wear OS 与安卓手机
- **权限清单**：
  - `android.permission.VIBRATE`：仅用于可选的课前静音轻震提醒（绝无音频/响铃权限）
  - `android.permission.SCHEDULE_EXACT_ALARM` / `android.permission.RECEIVE_BOOT_COMPLETED`：仅用于开启课前轻震提醒时在息屏 Doze 与设备重启后仍可准时轻震（不开启提醒完全不触发）
  - `android.permission.INTERNET`：仅用于「公告」与「检查更新」访问公开只读的 GitHub API / jsDelivr（支持 ETag 零配额复用与无 API 限流降级），课表本体完全本地离线运行，不收集任何个人信息

---

## 本地构建与运行

1. 准备 JDK 17/21（推荐 Android Studio 内置 JBR 21）与 Android SDK（含 `platforms/android-36`）。
2. 在项目根目录创建 `local.properties`（已加入 `.gitignore`）：
   ```properties
   sdk.dir=/path/to/your/Android/sdk
   ```
3. 运行单元测试与构建：
   ```bash
   # Windows PowerShell
   .\gradlew.bat testDebugUnitTest assembleDebug assembleRelease

   # macOS / Linux
   ./gradlew testDebugUnitTest assembleDebug assembleRelease
   ```

---

## 作者与开源协议

- **作者**：[@5h1iky](https://github.com/5h1iky)
- **个人主页**：https://5h1iky.github.io/portfolio/
- **B 站主页**：https://space.bilibili.com/432122433
- **开源协议**：[MIT License](LICENSE)
