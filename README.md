# 日常账本 Android V0.2（混合测试工程）

**本压缩包为工程源代码，不是 APK。** 当前 ChatGPT 容器没有 Android SDK/Gradle，网络 DNS 不通，未完成 Android 编译和真机测试。不能将 zip 改名为 apk 安装。

## 推荐：GitHub Actions 生成 APK（无需本机安装 Android SDK）
1. 解压工程。登录 GitHub，创建空的私有仓库（只上传源码，不要上传真实账单或备份）。
2. 将工程目录内全部文件上传到仓库根目录，保留 `.github/workflows/build-apk.yml` 隐藏目录。用 Git 可在解压后的工程根目录执行 `git init`、`git add .`、`git commit -m "Initial Android ledger"`、`git branch -M main`，按新仓库页面的命令添加 remote 并 push。
3. 打开仓库 Actions → Build Android test APK → Run workflow（push 到 main/master 也会触发）。若 Actions 被关闭，需要先启用。配置使用 JDK 17、Gradle 8.9、AGP 8.7.3、Android SDK 35。
4. 构建成功后，在运行记录底部 Artifacts 下载 `DailyLedger-v0.2-debug-APK`，解压得到 `app-debug.apk`。若失败请查看日志。工作流尚未实际运行验证。
5. 将 APK 传到 Android 手机（Android 8.0/API 26 或更高），允许文件管理器安装来自此来源的应用。该 APK 为调试签名，只适合自测。GitHub 临时构建可能使用不同调试签名，后续覆盖安装可能失败；升级前请完整备份 JSON，正式版本需固定签名密钥。

## 本地构建（Windows）
安装 Android Studio、SDK Platform 35、Build Tools 35.0.0、JDK 17 及 Gradle 8.9（本工程没有预生成 Gradle Wrapper）。配置 JAVA_HOME、ANDROID_HOME 和 Gradle PATH，在工程根目录运行 `gradle :app:assembleDebug`，或使用 Android Studio 打开工程、配置 Gradle 和 JDK、同步并构建 Debug APK。输出为 `app/build/outputs/apk/debug/app-debug.apk`。

## 功能与限制
- 保留 V0.1 账单、AA 活动/分摊、待收待付、实验室报销/填报/到账、长期分摊与使用扣减、筛选、月收入及固定开支预算、CSV 导入和 JSON 备份。账本仍为本地 WebView 存储，不是 Room/SQLite；凭证多时可能超出本地存储配额，请频繁备份。
- 新增 Android 通知监听、待确认候选列表、主动授权和关闭开关、候选手动归类、原生文件保存/文件选择入口。应用不申请 INTERNET 权限。候选最多100条，重复文本在2分钟内合并；同额不同订单可能需要手动补录。已保存候选通过 externalId 防止同一候选重复入账，但不能保证跨平台/手动记账不重复。
- 规则尝试匹配微信、支付宝、美团、抖音、闲鱼、12306、华住会、淘宝、京东的指定包名及含支付成功和明确金额的通知。真实平台通知格式、包名、系统后台限制仍需真机验证。没有通知或通知缺少内容时不会生成账单。退款、转账等保守排除，不等于支持退款核销；支付候选需人工确认。
- 无障碍服务、跨应用读取订单页、原生 OCR、悬浮窗和 Room 数据库尚未实现。界面是原网页账本+原生功能层，并非 Kotlin/Compose 全原生重写。
- 原网页的 JSON 备份可尝试在 Android 版恢复（保持数据格式）；不自动迁移浏览器数据。卸载、清除应用数据可能导致丢失，请先备份。未确认候选原文只保存在本机候选列表中，不纳入账本备份。

## 测试现状
- JDK 21 编译并运行独立纯 Java 支付规则：12 个用例通过。运行 `javac -encoding UTF-8 -d out app/src/main/java/com/dailyledger/local/PaymentRules.java tests/PaymentRulesTest.java`，随后 `java -cp out PaymentRulesTest`。
- Node.js 对改版账本 JavaScript 做语法检查通过。尝试 Chromium 集成测试时，浏览器策略阻止了页面加载，未完成该测试。
- 未运行 Android Gradle 编译、WebView 文件选择/原生导出、实际通知权限及真机支付流程。

## 真机测试顺序
1. 打开首页，载入演示账本，测试 AA、报销、长期消费和筛选。
2. 创建测试账单，关闭再打开 App，检查保存；导出 JSON 并恢复测试。
3. 在顶部“通知识别设置”阅读说明、主动开启和授权。正常消费后查看待记账候选，核对金额/日期/内容，选择分类后保存。不要为测试专门花钱。
4. 检查同一交易是否在支付和商家通知中重复出现。仅在确认后入账。
5. 如有异常，请记录手机型号、Android/系统版本、App 版本及脱敏通知内容或截图（不要发送账号、验证码等敏感信息）。
