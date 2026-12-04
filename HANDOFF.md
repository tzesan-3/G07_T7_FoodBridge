# FoodBridge — 会话交接文档 (HANDOFF)

> 写给新会话/新助手:请完整阅读本文档再开始工作。所有背景、进度、坑都在这里,不要重新踩。

## 1. 项目是什么

**FoodBridge** — 食物捐赠与再分配系统(FOP 课程项目,Track 7: Community & Social Impact)。
- **用户角色:** Donor(捐食物)、Recipient(申请食物)、Admin(管理/审批/AI 推荐)
- **技术栈:** Java backend(纯 Java,NetBeans 工程)+ Java Swing GUI
- **课程硬性要求(FOP rubric):**
  - 禁止 Java Collections(ArrayList/HashMap 等)存对象 → 必须用 **plain array + int counter**
  - 必须有 **继承 + 多态**(abstract User → Donor/Recipient/Admin)
  - 必须有 **自定义异常**(throw + catch 都要能演示)
  - 数据存 **text file**(重启后恢复)
  - 必须有 **AI feature**(我们做的是 rule-based scoring matcher,100 分制:category 30 + quantity 25 + location 20 + expiry time 25,带解释文字)
  - GUI 必需(console-only 不接受);视频 5-7 分钟,每人讲自己模块

## 2. 团队与分支

| 成员 | 分支 | 职责 |
|---|---|---|
| Tzesan(leader,我) | `tzesan-donation` | Donor & Donation 管理 |
| Angel | `Angel-users-login` | User/register/login/FileManager |
| Xintong | `xintong-request` | Recipient/Request 管理 |
| Celeste | `Celeste-admin` | Admin dashboard/AI matcher/报告 |

**已全部 merge 进 `main`**(四模块合体版)。工作模式:成员在自己 branch 开发,leader 审核后 merge 进 main。文件路径约定:`src/...`(NetBeans 标准布局),数据在 `data/`。

## 3. 数据文件格式(全队统一的"圣经")

**分隔符 = `|`(pipe),无空格,字段内允许逗号**;Java 读写用 `line.split("\\|", -1)`(pipe 要转义)。

```
users.txt      userID|name|email|password|role|donorType
donations.txt  donationID|donorID|foodName|category|quantity|remaining|expiry|location|status
requests.txt   requestID|donationID|recipientID|quantity|status
admin_report.txt  (AdminFrame 生成的统计报告)

donation status: AVAILABLE / RESERVED / COMPLETED(由 FoodDonation.reduceQuantity/restoreQuantity 自动管理)
request status: Pending / Approved / Rejected / (Completed — handover 功能新增)
日期格式: yyyy-MM-dd
```

## 4. 已完成的东西(全部在 main,已 build 通过)

**模型层(`src/model/`):**
- `User`(abstract)→ Donor/Recipient/Admin;`FoodDonation`(含 `reduceQuantity`/`restoreQuantity`,量扣完自动变 COMPLETED,部分扣变 RESERVED);`DonationRequest`

**服务层(`src/service/`):**
- `DonationManager`(array+counter,`addDonation` 带 validation + throw `InvalidDonationException`:空名/零量/日期格式/过去日期/限制食物名逗号;`getDonationsByDonor`、`getAvailableDonations`、`getAllDonations`、`findDonationByID`、`removeDonation`、save/load)
- `UserManager`、`FileManager`(Angel)、`RequestManager`(Xintong,含 approve/reject,approve 时才扣量)、`AdminManager`(Celeste,内置 admin 账号 admin@foodbridge.com/admin123)、`DonationMatcher`(AI 评分)
- `RequestManager.confirmHandover()` 和 `getDonorRequests()` 已设计好代码(见 §6 待办)

**GUI(`src/gui/`):**
- `LoginFrame`:admin→AdminFrame、Donor→DonorFrame、Recipient→RecipientFrame(带 logout 回调 lambda,统一模式)
- `DonorFrame`:两 tab(My Donations 列表 + Add Donation 表单)+ validation 弹窗
- `RecipientFrame`(Xintong,4 参数 constructor + logout 回调)、`AdminFrame`(Celeste,含 report 生成到 admin_report.txt)

**异常:** 只保留 `InvalidDonationException` 和 `InvalidRequestException`(孤儿类 DonationUnavailableException/MatchingException 已删)。

**测试进度:** 全流程已人工测过(donor 加货 → recipient request → admin approve → 扣量 → restart 持久化 → admin report 生成)。发现的问题见 §5/§6。

## 5. 踩过的坑(绝对不要再踩!)

1. **NetBeans 增量编译怪病:** merge 大量文件后 21 个源文件只编 20 个(漏 DonationMatcher)→ `NoClassDefFoundError` 但 jar 里其实有。**解法:删 `build/` + `dist/` 重 F11;或用 `javac -d build/classes $(find src -name "*.java")` 手动编译验证。** 源码末尾少空行可能是诱因。
2. **ID 撞号:** users.txt 里 userID 用 D002 开头,撞 donations 的 donationID D002 → donor 的 My Donations 串号。**决议:userID 一律 U 开头,registerUser 要加检查(Angel 待办)。**
3. **文件里留 sample/坏行:** `Example`、旧 comma 格式行会让 Xintong 的 loader 判定 load 失败 → `safeToSave=false` → "Request storage is not ready" 弹窗。**测试前先清空 data 文件。**
4. **pipe 分隔符带空格会炸:** `"a | b"` split 后字段带前导空格,`equals` 比较全失败。join 必须无空格。
5. **过去日期曾能通过:** `addDonation` 原来只查格式,已加 `LocalDate.parse(...).isBefore(LocalDate.now())` 检查。
6. **JDK platform 问题:** 项目要 JDK 26 但本机是 JDK 25 + 一堆 JRE;最终用 "Downgrade Project Source/Binary Format to 16" 解决。编译 warning `-source 16` 无害可无视。
7. **数据文件是程序写出来的:** 测试 register/login 会在 data/*.txt 留下改动,commit 前要清理或有意保留。
8. **vim 恐慌:** merge commit 会弹 vim —— 按 `i` 打字,Esc 后 `:wq` 退出;或避免进入:给 `git commit -m` 提供消息。
9. **Admin 不在 users.txt:** admin 是 AdminManager 内置的,login 流程先查 adminManager 再查 userManager。

## 6. 当前卡在哪 / 下一步(按优先级)

**正在做(本次会话中断处):** 我(Tzesan)的 "Confirm Handover" 功能 + DonorFrame logout,完整代码方案已由助手给出但**还没贴进 NetBeans**:
1. `RequestManager` 加两个方法:`getDonorRequests(donorId, donationManager)`(count-then-fill 模式)+ `confirmHandover(req)`(只允许 Approved → Completed)
2. `DonorFrame`:加 RequestManager 字段 + constructor 改 4 参数(+logout 回调)+ 第三 tab "Manage Requests"(显示自己 donations 的 requests:ID/Recipient/Food/Qty/Status + Confirm Handover 按钮 + 确认对话框 + 刷新)
3. `LoginFrame` Donor 分支改传 4 参数(代码方案里已给)
4. `buildMyDonationsPanel` 加 Logout 按钮(`logoutAction.run()`)
5. 完成后 F11 → 测试(approve 后 handover → request 变 Completed → admin report 的 Completed 计数自动有数字,顺带解决 Celeste 报告 Completed=0 的问题)→ commit push

**会议已定决议(别人负责):**
- #1 reserve 机制:submit 时就扣量(approve 确认/reject 退回)→ Xintong 改 submitRequest/rejectRequest + 加 cancel pending request 功能(用 `restoreQuantity`)
- #5 Celeste 的 Completed 统计:由我的 handover 功能自动接上,她不用改
- #6 search/filter:由我(Tzesan)做 → 还没开始
- userID U 开头 validation → Angel
- data/*.txt 测试数据全部清空重造(U001/U002/U010 规范账号)→ **还没做**

**之后:** JTable polish(My Donations 换表格)、report 各模块分工、video 脚本(每人讲自己模块 1-1.5 分钟 + 完整 demo)、zip 按 `GroupNo_TrackNo_ProjectName` 命名提交。

## 7. 环境备忘

- 项目路径:`C:\Users\Owner\G07_T7_FoodBridge`(Git repo,NetBeans 工程)
- 运行:F11 build → F6 run;命令行 `java -cp build/classes main.Main`
- GitHub:`github.com/tzesan-3/G07_T7_FoodBridge`;main 只有 leader(我)push
- 旧 branch `request` 已弃用(被 `xintong-request` 取代)
