# 还书提醒 / Book Block

[简体中文](#中文) · [English](#english)

一个只在安卓手机上跑的小工具：记下每本书的归还期限，到期前自动提醒，避免逾期。

A small Android-only app: track each borrowed book's due date and get reminded before it's due, so you never return it late.

个人项目，不联网、不上传、无账号。卸载即清空。

A personal project: no network, no uploads, no accounts. Uninstalling clears everything.

## 截图 / Screenshots

| 在借 / Active | 历史 / History | 新建 / Add |
|---|---|---|
| ![在借](docs/screenshots/01-在借.png) | ![历史](docs/screenshots/03-历史.png) | ![新建](docs/screenshots/04-新建.png) |

| 设置 / Settings | 深色 / Dark | 空状态 / Empty |
|---|---|---|
| ![设置](docs/screenshots/02-设置.png) | ![深色](docs/screenshots/05-深色.png) | ![空状态](docs/screenshots/06-空状态.png) |

---

## 中文

### 做什么 / 不做什么

- 同时管多本在借图书，按到期日排序，逾期置顶标红
- 书名 + 到期日必填；借阅日期、图书馆、备注选填
- 提醒档位全局一套，默认「提前 3 天 / 提前 1 天 / 到期当天」，可增删、可自定义提前 N 天（1–60）
- 到期日当天上午 **9:00** 触发，一条高优先级通知 + 系统提示音 + 震动；不抢屏、不做全屏闹钟
- 卡片上一键「已还」（进历史、撤掉闹钟）、「续借 30 天」（重排闹钟）
- 设置页有「提醒自检」按钮：5 秒后走同一条通道发一条测试通知，用来确认权限和声音是否真的通
- 不做：云同步、多设备、扫码 ISBN、统计图表、界面多语言

### 设计 / Design

界面刻意不用 Material 的默认紫与动态取色（壁纸取色会毁掉这套识别度），改成一套「纸与墨」的固定色板：

- 暖纸底 `#F7F2E7` + 纸白卡片 `#FFFCF5` + 墨色字 `#1B1A16`，朱砂 `#A63C2C` 只留给「新建 / 保存」这类主动作
- 墨绿 `#31584A` 表示安全与「已还」，赭黄 `#8A6420` 表示临近到期 —— 颜色即状态，不用再读文字
- 所有数字用衬线体：剩余天数做成环形进度，一眼看得到「还剩几天」
- 药丸式分段导航、底部抽屉式编辑、手绘书堆空状态、自适应图标与启动页，深色模式（夜读）跟随系统

### 技术实现

- Kotlin + Jetpack Compose（Material3），`minSdk 24 / targetSdk 37`，AGP 9.5 / Gradle 9.6 / Kotlin 2.2
- 存储：手写 `SQLiteOpenHelper`（单表 `loan`），开关用 `SharedPreferences`。不用 Room 是为了避开 KSP 与激进版本号之间的构建风险
- 提醒：`AlarmManager` 精确闹钟，一条记录 × 一个档位 = 一个独立 `PendingIntent`（requestCode 由 `loanId` + 档位稳定推导），触发后由 `AlarmReceiver` 发通知
- 全量重排：新增 / 编辑 / 已还 / 续借 / 改档位 / 开机 / 应用更新 / 改时间或时区，都会把闹钟整套重排一遍，避免增量维护漏条目
- 权限：`POST_NOTIFICATIONS`（13+ 运行时申请）、`USE_EXACT_ALARM`（闹钟类应用，侧载自动授予）、`RECEIVE_BOOT_COMPLETED`、`VIBRATE`
- 兜底：没有精确闹钟授权时降级为不精确闹钟，同时设置页显示警示卡片并提供跳转；通知被关闭时同样提示

### 构建

```bash
# JDK：Android Studio 自带 JBR 即可
export JAVA_HOME=/path/to/Android/Studio/jbr   # Windows: set JAVA_HOME=D:\apps\android\jbr
./gradlew :app:assembleDebug
# 产物 app/build/outputs/apk/debug/app-debug.apk
```

真机安装：`adb install -r app/build/outputs/apk/debug/app-debug.apk`

### 测试

```bash
./gradlew :app:testDebugUnitTest
```

`ReminderMathTest` 钉住 7 项日期算术：默认 30 天到期、剩余天数按日历天算、逾期为负、各档位间隔正好一天、触发时刻是 09:00、跨月加天数、选择器毫秒值与本地日期互转。

已在 Android 17（API 37）模拟器上验证：

1. 新增记录后，`AlarmManager` 正确排上 `due-3` / `due-1` / `due` 三个 09:00 的 `RTC_WAKEUP` 精确闹钟（`exactAllowReason=policy_permission`）
2. 「测试提醒」按钮发出的通知带 `importance=4`、系统提示音、震动波形
3. 「已还」后闹钟出现在系统 `alarm_cancelled` 记录里，记录移入历史页且可恢复

### 已知限制

- 国产 ROM 的「自启动 / 后台限制」可能吃掉闹钟，需要手动允许自启动、关闭电池优化
- 通知横幅默认不弹：渠道本身是 `IMPORTANCE_HIGH`（有铃声、有震动），但部分 ROM 把应用级通知设为「默认」后不弹横幅；想弹横幅要长按通知 → 更多设置 → 打开「横幅通知」或调高级别
- 通知只发一次，不做「不处理就一直响」
- 数据仅在本机，卸载即丢

---

## English

### What it does / doesn't do

- Tracks multiple borrowed books at once, sorted by due date, overdue items pinned to the top in red
- Title + due date required; borrow date, library and note optional
- One global set of reminder offsets — defaults to 3 days / 1 day / on the due date, and you can add or remove them, or use any lead time from 1 to 60 days
- Fires at **09:00** on the due date, posting one high-priority notification with the system sound and vibration. No full-screen alarm, nothing that hijacks the screen
- Per-card actions: **Returned** (moves to history, cancels the alarms) and **Renew +30 days** (reschedules)
- A **Test reminder** button in Settings fires one notification through the exact same path 5 seconds later, so you can confirm permissions and sound really work
- Not included: cloud sync, multi-device, ISBN scanning, charts, app UI localisation

### Design

The UI deliberately avoids Material's default purple and dynamic colour (wallpaper-derived palettes would destroy the identity of this scheme). Instead it uses one fixed "paper and ink" palette:

- Warm paper background `#F7F2E7`, off-white cards `#FFFCF5`, ink text `#1B1A16`; cinnabar `#A63C2C` is reserved for primary actions such as Create and Save
- Moss `#31584A` means safe / returned, ochre `#8A6420` means due soon — colour carries the state, so you don't have to read the text
- Every numeral is set in a serif face; days left is drawn as a progress ring, so "how many days" reads at a glance
- Pill segmented navigation, bottom-sheet editing, a hand-drawn stack-of-books empty state, an adaptive launcher icon and splash screen, and a night-reading dark theme that follows the system

### Implementation

- Kotlin + Jetpack Compose (Material3), `minSdk 24 / targetSdk 37`, AGP 9.5 / Gradle 9.6 / Kotlin 2.2
- Storage: a hand-written `SQLiteOpenHelper` (single `loan` table); toggles live in `SharedPreferences`. Room was skipped to avoid build risk around KSP and aggressive version bumps
- Reminders: `AlarmManager` exact alarms. One record × one offset = one dedicated `PendingIntent`, with the requestCode derived deterministically from `loanId` + offset index; `AlarmReceiver` posts the notification when it fires
- Full rescheduling: creating, editing, returning, renewing, changing offsets, boot, app update, and time or timezone changes all rebuild the whole alarm set, so incremental bookkeeping can never leak stale entries
- Permissions: `POST_NOTIFICATIONS` (runtime request on Android 13+), `USE_EXACT_ALARM` (granted automatically for alarm apps on sideload), `RECEIVE_BOOT_COMPLETED`, `VIBRATE`
- Fallbacks: without exact-alarm permission the app downgrades to inexact alarms and Settings shows a warning card with a shortcut to fix it; the same applies when notifications are turned off

### Build

```bash
# JDK: Android Studio's bundled JBR is enough
export JAVA_HOME=/path/to/Android/Studio/jbr   # Windows: set JAVA_HOME=D:\apps\android\jbr
./gradlew :app:assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

Install on a device: `adb install -r app/build/outputs/apk/debug/app-debug.apk`

### Test

```bash
./gradlew :app:testDebugUnitTest
```

`ReminderMathTest` pins down seven pieces of date arithmetic: the 30-day default due date, days-left counted in calendar days, negative values when overdue, reminder offsets exactly one day apart, the 09:00 trigger time, adding days across a month boundary, and converting between picker milliseconds and local dates.

Verified end-to-end on an Android 17 (API 37) emulator:

1. After creating a record, `AlarmManager` scheduled the three exact `RTC_WAKEUP` alarms at 09:00 for `due-3`, `due-1` and `due` (`exactAllowReason=policy_permission`)
2. The notification sent by the Test reminder button carried `importance=4`, the system sound and the vibration waveform
3. After tapping Returned, the alarms showed up in the system's `alarm_cancelled` history; the record moved to the History tab and could be restored

### Known limitations

- Aggressive OEM ROMs (common on Chinese-brand phones) may kill the alarms through auto-start / background restrictions; you have to allow auto-start and disable battery optimisation manually
- No heads-up banner by default: the channel is genuinely `IMPORTANCE_HIGH` (sound and vibration are there), but some ROMs cap the app-level importance at Default, which suppresses the banner. To get one, long-press the notification, open its settings and enable heads-up or raise the importance
- The notification fires once; there is no "keep ringing until dismissed" behaviour
- Data lives only on this device and is lost when the app is uninstalled
