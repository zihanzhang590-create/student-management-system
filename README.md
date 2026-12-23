# 学生管理系统 Student Management System

> **作者：张子涵** ｜ **课程：JAVA 程序设计期末课程设计**
> 参考课题：[JAVA课程设计 学生成绩管理（cnblogs/kawajiang）](https://www.cnblogs.com/kawajiang/p/7062407.html)
> 技术栈：Java 8+（纯 JDK 实现）· Java Swing 图形界面 · 文件持久化（UTF-8 TSV 原子写入）· 纯 JDK 流式 OOXML Excel 导出 · 零第三方依赖

![Java](https://img.shields.io/badge/Java-8%2B-orange) ![Swing](https://img.shields.io/badge/GUI-Java%20Swing-blue) ![Tests](https://img.shields.io/badge/自动化自检-25%2F25%20PASS-brightgreen) ![License](https://img.shields.io/badge/License-MIT-green)


> 🚀 **[点此进入 Releases 下载打包好的完整作品包 / 可执行 JAR / Word 课程设计报告](https://github.com/zihanzhang590-create/student-management-system/releases/tag/v1.0.0)**（免编译解压即用）

---

## ✨ 项目亮点

- **100% 覆盖参考课题 9 项要求，并实现博客作者提出的全部 7 项“尚待改进 / 新想法”**（学生端登录查成绩、多窗口独立关闭、小数保留两位、输入严格校验、中文不乱码、多学生成绩对比图、渐变柱状图美化）。
- **纯 JDK 零依赖**：不需要 MySQL、不需要联网下载 Maven 依赖、不需要第三方 Excel/图表库。一键脚本自动寻找本机 JDK 编译运行；Excel `.xlsx` 由程序直接生成标准 OOXML 压缩包（双工作表、蓝底汇总行、两位小数）。
- **双角色权限隔离**：教师/管理员端拥有增删改查、报表导出、10 万压测等全部权限；学生端只能查看本人成绩、与班级均值对比、本人排名和个人成绩柱状图，并支持修改本人密码。
- **安全登录**：密码使用 **PBKDF2WithHmacSHA256（32,768 次迭代 + 随机盐）** 存储哈希，明文不落盘；支持注册新管理员、学生用学号 + 初始密码 `123456` 直接登录。
- **大数据性能实测（10 万学生）**：
  - 10 万正态分布学生生成 + 写入磁盘：**≈ 0.6 秒**（四科均值 ≈ 79.85，标准差 ≈ 7.8，学号唯一不重复）
  - 学号精确查询：**≈ 0 ms**；姓名模糊查询：**≈ 30 ms**（命中 2183 人）
  - 全量成绩报表统计排序：**≈ 0.46 秒**；10 万行 `.xlsx` 导出并 XML 校验：**≈ 0.48 秒**
  - 界面采用**分页表格 + 后台 SwingWorker 异步生成进度条**，10 万数据下界面不卡顿。
- **25 项自动化自检 + 10 张离屏界面渲染图**：自带完整测试程序，一键自检覆盖认证、增删改查、学号游标持久化、分科成绩、模糊/精确查询、排序分页、报表、Excel XML 结构解析、10 万压测和全部 Swing 窗口实例化。

---

## 📸 运行效果预览

| 用户登录界面（支持管理员/学生双角色） | 学生信息管理主界面 |
| :---: | :---: |
| ![登录](docs/screenshots/01-login.png) | ![学生管理](docs/screenshots/02-main-students.png) |

| 学习情况报表（含各科班级平均值与总成绩平均值） | 成绩图表分析（柱状图与成绩分布） |
| :---: | :---: |
| ![报表](docs/screenshots/02-main-report.png) | ![图表](docs/screenshots/02-main-chart.png) |

| 独立报表窗口（首行蓝底班级平均值高亮） | 单人/多人成绩对比柱状图 |
| :---: | :---: |
| ![独立报表](docs/screenshots/03-report-frame.png) | ![对比图](docs/screenshots/04-chart-frame.png) |

| 学生端“我的成绩总览” | 学生端“我的成绩柱状图” |
| :---: | :---: |
| ![学生端总览](docs/screenshots/06-student-my.png) | ![学生端柱状图](docs/screenshots/06-student-mychart.png) |

更多截图见 [`docs/screenshots/`](docs/screenshots/) 目录（共 10 张，由自动化测试程序实际渲染生成）。

---

## 🚀 一键启动（录屏首选，双击即可）

### 环境要求
- 安装 **JDK 8 或更高版本**（推荐 JDK 17 / 21；本作品已在 JDK 26 实测通过）。
- 脚本会自动查找 `JAVA_HOME`、注册表 `JavaSoft\JDK` 和常见安装目录，**并自动避开 Oracle `javapath` 下缺少 `jar.exe` 的转发目录**。无需安装 Maven、无需配置复杂环境。

### 一键脚本说明（均位于项目根目录，双击运行）

| 脚本名称 | 作用 | 适用场景 |
| --- | --- | --- |
| **`一键启动.bat`** | 自动编译源码并打开登录窗口（默认填入 `admin / 123456`，点一下“登录”即可） | **正式录屏标准流程**（演示登录验证） |
| `一键启动-管理员直达.bat` | 编译并自动以 `admin` 登录，直接进入管理员后台 | 录屏重拍、快速进入后台演示功能 |
| `一键启动-学生端直达.bat` | 编译并自动以首名学生（默认演示数据下为学号 `2026000001` 张子涵）登录学生端；也可 `一键启动-学生端直达.bat 2026000002` 指定学号 | 演示学生端查成绩与柱状图 |
| `运行已打包Jar.bat` | 免编译直接运行已打包好的 `dist/StudentManagementSystem-张子涵.jar`（**0.3 秒秒开**） | **录屏多次重拍不等待编译**（首次双击会自动先打包） |
| `一键打包Jar.bat` | 编译并打包生成可独立运行的 `dist/StudentManagementSystem-张子涵.jar`，可选择立即启动验证 | 交付/提交可执行 JAR 包 |
| `一键自检.bat` | 运行全部 25 项自动化测试与 10 万压力测试，自动打开测试报告 `self-test-report.txt` 和截图目录 | 录屏展示“自检查漏、运行无误” |
| `恢复初始演示数据.bat` | 将正式数据恢复为初始 48 人演示数据（自动备份旧数据到 `data/backup/`），不打开界面 | **录屏前清理数据**，保证每次录屏环境一致 |

> **录屏小技巧**：
> 1. 录屏前先双击一次 `恢复初始演示数据.bat` 或 `运行已打包Jar.bat`，把正式 `data` 数据恢复为干净的 48 人初始状态并完成首次编译/JAR 打包。
> 2. 正式录屏时用 `一键启动.bat` 展示从双击脚本 → 编译 → 登录界面 → 完整功能演示的全过程；如果需要重拍后半段，用 `运行已打包Jar.bat`（0.3 秒打开）或 `一键启动-管理员直达.bat`。
> 3. 每步操作说什么、点哪里，直接照着 [`docs/录屏演示全流程脚本.md`](docs/录屏演示全流程脚本.md) 念和操作即可（约 10 分钟覆盖全部评分点）。

---

## 🔑 默认账号与演示数据

| 角色 | 账号（用户名/学号） | 初始密码 | 说明 |
| --- | --- | --- | --- |
| 教师/管理员 | `admin` | `123456` | 首次启动自动创建；可在登录页“注册新用户”新增管理员 |
| 学生（作者本人） | `2026000001`（张子涵） | `123456` | 学生账号即学号；学生初始密码为 `123456`（在管理端改密或本人改密后以用户表密码为准） |
| 学生（同名演示 1） | `2026000002`（李浩然） | `123456` | 同名学生之一，用于演示“按姓名模糊查询同时列出多人” |
| 学生（同名演示 2） | `2026000036`（李浩然） | `123456` | 同名学生之二 |

> 学生登录特殊说明：学生账号存在独立的用户凭据文件 `users.tsv`。未改过密码的学生用初始密码 `123456` 即可直接登录；一旦在“修改登录密码”中修改过密码，下次需使用新密码登录（管理员身份与密码不受学生改密影响）。忘记学生密码时，在管理员端没有改密入口的话，删除 `data/users.tsv` 后重启即可重置所有学生密码为初始密码 `123456`（管理员账号也会按默认配置自动重建）。

---

## 📋 课题要求对照表（与参考博客逐条对应）

| 序号 | 参考博客要求 | 本作品实现情况 | 入口位置 |
| :---: | --- | --- | --- |
| 1 | 添加学生：姓名、学号、性别、出生年月日，学号自动生成且唯一 | ✅ 学号采用持久化游标 `2026000001` 起递增，删除后不复用、重启不回退；出生日期严格校验真实日历日期 | 学生信息管理 → `＋ 添加学生` |
| 2 | 添加成绩：数学、Java、英语、体育四门，可分课程输入成绩 | ✅ 支持单科/任意多科勾选录入，自动重算总成绩与平均分 | 学生信息管理 → `分科录入成绩` |
| 3 | 根据学号查找学生成绩，显示姓名、学号和成绩，不存在给出提示 | ✅ 精确匹配 + 专用“学号查成绩”成绩单卡片；不存在弹窗明确提示 | `学号查成绩` 按钮 / 下拉框 `按学号精确查询` |
| 4 | 根据姓名模糊匹配查找成绩，同名一起显示，不存在给出提示 | ✅ 支持姓名任意子串模糊检索，同名“李浩然”同时列出，不存在弹窗提示 | 下拉框 `按姓名模糊查询` / `全部（学号或姓名）` |
| 5 | 学习情况报表：各科成绩、各科班级平均值、总成绩、班级总成绩平均值，按总成绩平均值降序图形输出并导出 Excel | ✅ 首行蓝底高亮“班级平均值”汇总行 + 默认按总成绩平均值降序 + 7 种排序切换 + 纯 JDK 导出双工作表 `.xlsx` 和 `.csv` | 左侧 `学习情况报表` → `导出 Excel 报表` |
| 6 | 对单个学生各科成绩画柱状分布图 | ✅ 渐变色抗锯齿柱状图 + 班级均值参考虚线 + 数值标签；另支持多人对比图、各科均值图、成绩分布直方图 | `单人成绩柱状图` / 左侧 `成绩图表分析` |
| 7 | 学生信息修改与删除，不能修改学号 | ✅ 学号输入框禁用编辑 + `Student` 模型无 `setId` + DAO 更新强制沿用原学号三重保障；支持单个/批量删除确认 | `修改信息` / `删除选中` |
| 8 | 随机生成 10 万学生：姓名、学号、成绩写入文本文件，学号不同，成绩以 80 为中心正态分布 | ✅ Box-Muller 变换（μ=80, σ=8）截断到 [0,100]；输出实际均值与标准差；自动生成 `.txt` 文本文件并备份旧数据 | 左侧 `10万正态测试` |
| 9 | 用户登录、验证操作 | ✅ 登录窗、PBKDF2 加盐哈希、失败提示、管理员注册、学生学号登录、修改密码、注销重新登录 | 启动即进入登录界面 |

**博客作者“新想法 / 尚待改进”落实情况**：学生端登录 ✅｜子窗口只关闭当前窗口（`DISPOSE_ON_CLOSE`）✅｜Double 保留两位小数 ✅｜输入合法性校验（空值、0~100 分数、真实日期、性别）✅｜中文 UTF-8 不乱码 ✅｜多学生成绩对比图 ✅｜柱状图渐变与阴影美化 ✅。

---

## 🛠️ 手动运行方式（不使用一键脚本时）

### 方式一：命令行 `javac` + `java`（JDK 8 及以上通用）
在项目根目录打开终端（PowerShell / CMD）：
```bat
mkdir build\classes
dir /s /b src\main\java\*.java > build\main-sources.txt
javac -encoding UTF-8 -d build\classes @build\main-sources.txt

java -Dfile.encoding=UTF-8 -cp build\classes com.zhangzihan.sms.StudentManagementApp
```
如需指定数据目录或自动登录：
```bat
java -cp build\classes com.zhangzihan.sms.StudentManagementApp --data-dir data --auto-login admin
```

### 方式二：打包可执行 JAR
```bat
jar cfe StudentManagementSystem.jar com.zhangzihan.sms.StudentManagementApp -C build\classes .
java -jar StudentManagementSystem.jar
```

### 方式三：IntelliJ IDEA / Eclipse / Maven
- 已提供标准 `pom.xml`（Java 8，主类 `com.zhangzihan.sms.StudentManagementApp`），IDE 直接“以 Maven 项目导入”后运行 `StudentManagementApp` 的 `main` 方法即可。
- 若本机安装了 Maven：`mvn compile exec:java`。
- 导入源码时请将源文件编码设为 **UTF-8**。

---

## ✅ 自动化自检查漏

直接双击根目录 **`一键自检.bat`**（或在命令行执行）：
```bat
java -Xmx2g -Dfile.encoding=UTF-8 -cp "build\classes;build	est-classes" com.zhangzihan.sms.test.SelfTestMain build\self-test-work
```

最新实测结果（完整报告见 [`docs/self-test-report.txt`](docs/self-test-report.txt)）：

```text
自检完成：通过 25 项，失败 0 项，总耗时 5388 ms
[10万统计] 耗时=565ms 学号区间=2026000049 ~ 2026100048 均值=[79.84, 79.89, 79.85, 79.85] 标准差=[7.8, 7.84, 7.86, 7.83]
[10万性能] 精确查询=0ms 模糊查询=30ms(命中2183人) 报表=463ms Excel导出+XML解析=481ms
```

自检程序在独立的 `build/self-test-work` 临时目录运行，**绝不会污染你正式演示的 `data` 数据**。测试结束后会自动生成 10 张界面离屏渲染 PNG 截图并保存完整文本报告。

---

## 🏗️ 项目结构与架构设计

采用经典 **分层架构（Model - DAO - Service - UI）**，界面与业务逻辑解耦：

```text
StudentManagementSystem/
├── 一键启动.bat                     # 一键编译+启动登录界面（主入口）
├── 一键启动-管理员直达.bat           # 一键直达管理员后台
├── 一键启动-学生端直达.bat           # 一键直达学生端
├── 一键自检.bat                     # 25 项自动化自检 + 10 万压测
├── 一键打包Jar.bat                  # 打包可执行 JAR 并验证
├── 运行已打包Jar.bat                # 免编译秒开 JAR（录屏重拍神器）
├── 恢复初始演示数据.bat             # 恢复干净的 48 人初始数据
├── pom.xml                          # Maven 配置（兼容 IDEA/Eclipse 导入）
├── LICENSE                          # MIT 开源协议
├── README.md
├── scripts/
│   └── compile.bat                  # 公共 JDK 定位与 UTF-8 编译脚本
├── docs/
│   ├── 课程设计报告_张子涵.docx       # 可打印/提交的 Word 课程设计报告
│   ├── 课程设计报告.md               # Markdown 版课程设计报告
│   ├── 录屏演示全流程脚本.md         # 逐步点击位置+解说词+预期结果
│   ├── self-test-report.txt         # 最新自检报告存档
│   └── screenshots/                 # 10 张真实界面渲染截图
└── src/
    ├── main/java/com/zhangzihan/sms/
    │   ├── StudentManagementApp.java        # 主入口（参数解析、首次初始化、角色分流）
    │   ├── model/                           # Student / ScoreReport / User（不可变学号、两位小数格式化）
    │   ├── dao/                             # StudentDao、UserDao 接口与 File*Dao 文件持久化实现（原子写入、备份、序列游标）
    │   ├── service/                         # StudentService（校验/增删改查/排序/10万Box-Muller生成）、ReportService、AuthService（PBKDF2）、DemoDataGenerator
    │   ├── ui/                              # LoginFrame、MainFrame、ReportFrame、ChartFrame、StudentEditDialog、ScoreEditDialog、RegisterDialog、UiTheme
    │   └── util/                            # ExcelExporter（纯 JDK OOXML 流式写入）、CsvExporter（UTF-8 BOM）、PasswordUtil、AtomicFiles、RowStream
    └── test/java/com/zhangzihan/sms/test/
        └── SelfTestMain.java                # 25 项自检与压力测试 + 10 张截图渲染程序
```

### 关键设计说明
1. **为什么用文件存储而不用数据库？**
   期末课设提交与答辩环境不可控（换电脑、无 MySQL、无驱动 jar），文件持久化保证**任何装了 JDK 的电脑双击即跑**。同时 DAO 接口抽象良好（`StudentDao`），日后可无缝替换为 JDBC 实现而不改上层业务。文件写入采用**“临时文件 + 原子替换（ATOMIC_MOVE）”**，防止写到一半断电/强制关闭导致数据文件损坏；每次大规模覆盖或重置前自动备份到 `data/backup/`。
2. **学号唯一性保障**
   学号格式 `yyyySSSSSS`（前 4 位年份如 `2026`，后 6 位序列号）。序列游标持久化在数据文件元信息中，每次取号 `reserveSequence(1)` 原子递增；删除学生不回退游标，重启后游标从文件恢复，彻底杜绝学号重复或复用。
3. **成绩正态分布**
   使用标准 **Box-Muller** 变换将均匀分布随机数转换为标准正态分布：`z = sqrt(-2 ln u1) * cos(2π u2)`，再映射为 `80 + 8 * z` 并限制在 `[0, 100]` 区间，四科独立采样，实测均值 ≈ 80、标准差 ≈ 8。
4. **纯 JDK 生成真正的 `.xlsx`**
   `.xlsx` 本质是 ZIP 包（`[Content_Types].xml`、`_rels/.rels`、`xl/workbook.xml`、`xl/styles.xml`、`xl/worksheets/sheet*.xml`）。`ExcelExporter` 使用 `java.util.zip.ZipOutputStream` 直接流式写出合法 OOXML，自带表头样式、班级平均值汇总行样式、数值两位小数、列宽设置，且对 `& < > "` 做 XML 转义。相比简单改后缀的伪 Excel，本文件可被 Excel / WPS 原生无警告打开。
5. **多窗口关闭行为**
   主界面（`MainFrame`）退出程序；独立报表窗口（`ReportFrame`）、图表窗口（`ChartFrame`）均设置 `WindowConstants.DISPOSE_ON_CLOSE`，点击右上角 X **只关闭当前窗口，不影响主系统**；所有录入对话框使用 `JDialog` 模态显示并支持取消。

---

## 📦 数据文件说明

首次运行会在 `data/` 下自动生成：
- `data/students.tsv`：学生数据（UTF-8，制表符分隔，9 列：学号、姓名、性别、出生日期、班级、数学、Java、英语、体育，含序列游标元数据）。
- `data/users.tsv`：用户账号（用户名、盐、PBKDF2 哈希、角色、绑定学号、姓名），绝不存明文密码。
- `data/backup/`：覆盖生成 10 万数据或恢复初始数据前的自动备份。
- `output/`（或 `data` 同级导出目录）：界面导出的 `.xlsx` / `.csv` / `.txt` 默认保存位置（导出时也可在文件选择框自由改路径）。

---

## ❓ 常见问题（FAQ）

1. **双击 `.bat` 提示“未找到 JDK”怎么办？**
   你电脑可能只装了 JRE，或者装了多个 JDK 但 `JAVA_HOME` 指错。请安装 JDK 8+（推荐 JDK 21），并在系统环境变量中新建 `JAVA_HOME = C:\\Program Files\Java\jdk-xxx`（填你自己的 JDK 实际安装目录），重新双击脚本即可。
2. **中文乱码怎么办？**
   一键脚本已将 `.bat` 文件统一保存为 **GBK 编码 + CRLF 换行**（Windows 中文系统原生 cmd 默认代码页 936，无需 `chcp 65001`），同时给 `javac` / `java` 传 `-encoding UTF-8` 与 `-Dfile.encoding=UTF-8`，并为控制台输出单独指定 `-Dstdout.encoding=GBK`，确保源码 UTF-8 与窗口显示中文都不乱码。如果是自己在 IDEA 里运行，请把 `Settings -> Editor -> File Encodings` 全部改为 `UTF-8`。
3. **录屏前误删了演示学生或想回到最干净的 48 人数据？**
   双击 `恢复初始演示数据.bat`（或在程序内“10万正态测试”页点击橙色按钮 `恢复演示数据（48人）`）即可，旧数据会自动备份到 `data/backup/`。
4. **10 万人导出 Excel 打不开？**
   10 万行 `.xlsx` 约 8~12 MB，Microsoft Excel / WPS 均可直接打开（单表上限 104 万行，本程序单工作表最大 10 万行，未超上限）。

---

## 📄 开源协议与版权

本项目基于 **MIT License** 开源（见 [LICENSE](LICENSE)），作者为 **张子涵**。欢迎 Star、Fork 和用于课程学习交流；若二次发布请保留作者署名与参考博客出处（[kawajiang](https://www.cnblogs.com/kawajiang/p/7062407.html)）。


---

## 十、录屏工具推荐（Windows 11 原生自带，无需安装）

### 首选：系统自带「截图工具」屏幕录制（`Win + Shift + R`）
1. 双击 `一键启动.bat` 把控制台和学生管理系统登录窗口都开好，并排摆好（或用窗口平铺）。
2. 按 **`Win + Shift + R`**（或开始菜单搜「截图工具」→ 点顶部切换为「录制」图标）。
3. 鼠标框选包含 **命令行窗口 + 学生管理系统 GUI 窗口** 的矩形区域，点击工具栏上的 **麦克风图标** 开启语音讲解（需要的话也打开系统声音）。
4. 点「开始录制」，按 [docs/录屏演示全流程脚本.md](docs/录屏演示全流程脚本.md) 演示操作。
5. 结束时点红色「停止」按钮，预览确认后点右上角「保存」，得到一个 MP4 文件，保存到桌面即可插入期末报告或提交。

### 备选：Xbox Game Bar（`Win + G` / `Win + Alt + R`）
按 `Win + Alt + R` 可直接开始/停止录制当前聚焦的单个应用窗口，录像自动保存在 `C:\Users\<用户名>\Videos\Captures`。适合只录系统 GUI 窗口，不适合同时录外部 cmd 窗口。
