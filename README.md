# 还书提醒（book block）

一个只在安卓手机上跑的小工具：记下每本书的归还期限，到期前自动提醒，避免逾期。

自用项目，不联网、不上传、无账号。卸载即清空。

## 截图

| 进行中 | 设置 | 历史 |
|---|---|---|
| ![进行中](docs/screenshots/01-进行中.png) | ![设置](docs/screenshots/02-设置.png) | ![历史](docs/screenshots/03-历史.png) |

## 做什么 / 不做什么

- 同时管多本在借图书，按到期日排序，逾期置顶标红
- 书名 + 到期日必填；借阅日期、图书馆、备注选填
- 提醒档位全局一套，默认「提前 3 天 / 提前 1 天 / 到期当天」，可增删、可自定义提前 N 天（1–60）
- 到期日当天上午 **9:00** 触发，一条高优先级通知 + 系统提示音 + 震动；不抢屏、不做全屏闹钟
- 卡片上一键「已还」（进历史、撤掉闹钟）、「续借 30 天」（重排闹钟）
- 设置页有「提醒自检」按钮：5 秒后走同一条通道发一条测试通知，用来确认权限和声音是否真的通
- 不做：云同步、多设备、扫码 ISBN、统计图表、多语言

## 技术实现

- Kotlin + Jetpack Compose（Material3），`minSdk 24 / targetSdk 37`，AGP 9.5 / Gradle 9.6 / Kotlin 2.2
- 存储：手写 `SQLiteOpenHelper`（单表 `loan`），开关用 `SharedPreferences`。不用 Room 是为了避开 KSP 与激进版本号之间的构建风险
- 提醒：`AlarmManager` 精确闹钟，一条记录 × 一个档位 = 一个独立 `PendingIntent`（requestCode 由 `loanId` + 档位稳定推导），触发后由 `AlarmReceiver` 发通知
- 全量重排：新增 / 编辑 / 已还 / 续借 / 改档位 / 开机 / 应用更新 / 改时间或时区，都会把闹钟整套重排一遍，避免增量维护漏条目
- 权限：`POST_NOTIFICATIONS`（13+ 运行时申请）、`USE_EXACT_ALARM`（闹钟类应用，侧载自动授予）、`RECEIVE_BOOT_COMPLETED`、`VIBRATE`
- 兜底：没有精确闹钟授权时降级为不精确闹钟，同时设置页显示警示卡片并提供跳转；通知被关闭时同样提示

## 构建

```bash
# JDK：Android Studio 自带 JBR 即可
export JAVA_HOME=/path/to/Android/Studio/jbr   # Windows: set JAVA_HOME=D:\apps\android\jbr
./gradlew :app:assembleDebug
# 产物 app/build/outputs/apk/debug/app-debug.apk
```

真机安装：`adb install -r app/build/outputs/apk/debug/app-debug.apk`

## 测试

```bash
./gradlew :app:testDebugUnitTest
```

`ReminderMathTest` 钉住 7 项日期算术：默认 30 天到期、剩余天数按日历天算、逾期为负、各档位间隔正好一天、触发时刻是 09:00、跨月加天数、选择器毫秒值与本地日期互转。

已在 Android 17（API 37）模拟器上验证：

1. 新增记录后，`AlarmManager` 正确排上 `due-3` / `due-1` / `due` 三个 09:00 的 `RTC_WAKEUP` 精确闹钟（`exactAllowReason=policy_permission`）
2. 「测试提醒」按钮发出的通知带 `importance=4`、系统提示音、震动波形
3. 「已还」后闹钟出现在系统 `alarm_cancelled` 记录里，记录移入历史页且可恢复

## 已知限制

- 国产 ROM 的「自启动 / 后台限制」可能吃掉闹钟，需要手动允许自启动、关闭电池优化
- 通知只发一次，不做「不处理就一直响」
- 数据仅在本机，卸载即丢
