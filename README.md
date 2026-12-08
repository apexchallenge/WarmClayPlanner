# 暖陶日程 (WarmClay Planner)

轻量级 Android 日程 App · 黏土拟态 (Claymorphism) · 暖色调 · 完全离线

## 功能

| 需求 | 实现 |
|---|---|
| 添加 / 删除日程 | 右下角 `+` 新建；点日程卡片进入编辑，右上角垃圾桶删除（重复日程整组删除） |
| 三种状态（默认待开始） | **待开始 / 进行中 / 已完成**。卡片右侧状态胶囊点一下即可切换；重复日程每天的状态独立记录 |
| 紧急程度 | **紧急**（今天必须完成）/ **常规**（今天完成为宜）/ **可延后**（非当日必须） |
| 重复方式 | **单次 / 工作日**（周一至周五）/ **每天** |
| 日历来自本机 | 「今天」取自手机系统时钟；可选只读显示系统日历事件（含节假日订阅），拒绝授权也能正常使用 |
| 本地多用户 | 首次启动注册身份（名字 + 头像 + 底色）；点左上角头像切换 / 新建 / 删除身份，各身份日程互相隔离 |

列表排序：未完成在前 → 紧急 > 常规 > 可延后 → 时间先后。
日历格子下方的小圆点：彩色点 = 未完成日程的优先级，绿点 = 当天全部完成，空心圈 = 有系统日历事件。

## 权限与隐私

- **无网络权限**（Manifest 中未声明 INTERNET）。
- 仅申请 `READ_CALENDAR`（只读）。首次进入首页时询问一次，可在「设置」里随时开关。
- 数据存放在 App 私有 SQLite 数据库，`allowBackup=false`，不会被云备份。

## 编译

### 方式一：GitHub Actions（已配置好）

1. 在 GitHub 新建一个仓库（建议私有），把本文件夹全部内容推上去：
   ```bash
   git init && git add . && git commit -m "init"
   git branch -M main
   git remote add origin https://github.com/<你的用户名>/<仓库名>.git
   git push -u origin main
   ```
2. 打开仓库的 **Actions** 页，`Build APK` 工作流会自动运行（约 3–5 分钟）。
3. 运行完成后，在该次运行页面底部的 **Artifacts** 下载：
   - `WarmClayPlanner-release`：已压缩优化的安装包（推荐，约 2–3 MB）
   - `WarmClayPlanner-debug`：调试包
4. 解压得到 `.apk`，传到手机安装（需允许“安装未知来源应用”）。

> release 包使用调试签名，适合个人安装；如需上架应用商店，请在 `app/build.gradle.kts` 中换成自己的签名。

### 方式二：Android Studio

用 Android Studio（Ladybug 2024.2 或更新）打开本文件夹，等待 Gradle 同步后点运行即可。

## 技术栈

- Kotlin 2.1 + Jetpack Compose (Material 3)，minSdk 26 (Android 8.0)，targetSdk 35
- 纯 SQLiteOpenHelper 本地存储，不引入 Room 等额外依赖，体积小
- 黏土效果为自绘：外层双向柔影（右下暖棕阴影 + 左上白色高光）+ 内层光泽渐变与内描边

## 目录

```
app/src/main/java/com/warmclay/planner/
├── MainActivity.kt
├── PlannerViewModel.kt        状态管理
├── data/
│   ├── Models.kt              数据模型、状态/优先级/重复枚举
│   ├── PlannerRepository.kt   SQLite 存储（用户、日程、每日状态）
│   └── SystemCalendar.kt      只读系统日历
└── ui/
    ├── Clay.kt                黏土拟态组件（凸起/凹陷/按钮/输入框/分段选择）
    ├── Calendar.kt            周/月日历
    ├── HomeScreen.kt          首页、状态胶囊、设置
    ├── EditSheet.kt           新建/编辑面板、日期与时间选择
    ├── UserScreens.kt         注册页、身份切换
    └── theme/Theme.kt         暖色调色板
```
