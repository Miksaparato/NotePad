# NotePad · P3R 风格记事本

基于 Android 官方早期示例 **NotePad** 完成的《移动软件开发》期中实验项目。

在保留原示例 `ContentProvider + SQLite` 架构的基础上，扩展了**列表时间戳**、**标题/内容搜索**、**笔记分类**、**多种笔记类型**，并重新设计了浅色 P3R 风格界面与一体化编辑器。项目可直接在 Android Studio 中打开、构建和运行。

> 更详细的数据库设计、迁移过程、逐项测试记录与代码索引见 [docs/实验报告.md](docs/实验报告.md)。

---

## 目录

- [一、评分点对照](#一评分点对照)
- [二、功能清单](#二功能清单)
- [三、界面预览](#三界面预览)
- [四、技术实现](#四技术实现)
- [五、测试与验收](#五测试与验收)
- [六、构建与运行](#六构建与运行)
- [七、项目结构](#七项目结构)
- [八、素材与版权](#八素材与版权)
- [九、已知限制与改进方向](#九已知限制与改进方向)

---

## 一、评分点对照

| 评分项 | 分值 | 完成情况 |
| --- | ---: | --- |
| 基本功能：列表笔记时间戳 | 5 | 已完成，智能显示「今天 / 昨天 / 月日 / 年月日」 |
| 基本功能：笔记内容搜索 | 5 | 已完成，标题、正文、清单条目均可搜索 |
| 扩展功能（3 项，按 2 项计） | 8 | UI 美化、笔记分类、多类型笔记（文本 / 清单 / 图片） |
| README 文档 | 2 | 本文档，包含功能、技术实现、页面截图与测试记录 |

> 评分细则规定：扩展功能每项 4 分，2 项以上最高 8 分；本项目实现 3 项，按 8 分计。

扩展功能说明：

1. **UI 美化**：P3R 浅色视觉、官方角色 Hero 区、自绘斜切卡片、5 种淡色背景、5 种字体；
2. **笔记分类**：默认分类 + 用户自定义分类，支持筛选、计数、增删改、删除迁移；
3. **多类型笔记**：文本、待办清单、图片三种类型，统一在一体化编辑器中编辑。

---

## 二、功能清单

### 2.1 基本功能

#### （1）列表时间戳

列表卡片显示笔记的**最后编辑时间**，根据当前时间智能格式化：

```
今天 09:16
昨天 21:40
11月02日 18:05
2025年12月31日
```

实现位置：`util/TimeText.java`，列表卡片绑定见 `ui/NoteListAdapter.java`。

#### （2）笔记查询

- 搜索框输入时实时过滤，180 ms 防抖；
- 同时匹配**标题**、**正文**、**清单条目 JSON**；
- 可与分类筛选叠加；
- 支持清除搜索，空结果有提示。

实现位置：`NotesList.queryNotes()`；搜索条件使用 `LIKE`，见第四节。

### 2.2 扩展功能

#### （1）UI 美化（P3R 浅色风格）

- 白底 / 深海军蓝文字 / P3 蓝强调色，降低长时间书写疲劳；
- Anton 字体英文标题（`NOTES`、`APPEARANCE`），中文回退系统字体；
- 自绘切角卡片（`SlashDrawable`）、平行四边形标签（`SkewDrawable`），不依赖图片切图；
- 顶部角色 Hero 区使用官方 P3R 手机壁纸；
- 5 种低饱和淡色背景，可**按笔记单独设置**；
- 5 种字体可全局切换；
- 底部工具条、空状态、按压反馈、键盘自适应等细节。

#### （2）笔记分类

- 内置「学习 / 生活 / 工作 / 灵感」四个分类；
- 支持新建分类、改名、改颜色、删除；
- 列表顶部按分类筛选，分类色点 + 分类色条；
- 分类管理页显示每个分类的笔记数量；
- 删除分类时，该分类下的笔记自动移动到「未分类」，不会丢失；
- 编辑器元信息行可直接切换当前笔记的分类。

#### （3）多类型笔记

| 类型 | 内容 | 存储 |
| --- | --- | --- |
| 文本 | 普通标题 + 正文 | `note` 字段 |
| 待办清单 | 可勾选条目、增删条目、完成项置灰划线 | `check_items` JSON |
| 图片 | 相册选图、说明文字、失效提示 | `media_path` + `note` |

- 三种类型共用同一套一体化编辑器；
- 图片复制到应用私有目录（`files/media/`），避免外部 URI 失效；
- 图片解码按目标尺寸采样，避免大图 OOM；
- 列表卡片显示类型标签 `TEXT / LIST / IMAGE` 与内容摘要。

### 2.3 其他完善

- 排序：最近编辑 / 最近创建 / 标题；
- 长按笔记：打开、复制内容、删除（二次确认）；
- 自动保存、返回即保存；
- 空白新建笔记自动清理；
- 新分类默认色、分类计数、Toast 反馈；
- 外观设置「完成」保存、「返回」放弃的明确交互。

---

## 三、界面预览

### 3.1 笔记列表

![笔记列表](docs/screenshots/01-list.jpg)

列表顶部为角色 Hero 区，下面依次是搜索框、分类筛选和笔记卡片。卡片展示标题、摘要、类型标签、分类色点和最后编辑时间。

### 3.2 一体化文本编辑器

![文本笔记](docs/screenshots/02-editor-text.jpg)

标题、最后编辑时间/字数、分类、正文位于同一张“纸”上；底部工具条用于切换字体、背景、文本、清单、图片。

### 3.3 待办清单

![清单笔记](docs/screenshots/03-editor-checklist.jpg)

勾选后文字置灰并加删除线；支持添加、删除条目。

### 3.4 图片笔记

![图片笔记](docs/screenshots/04-editor-image.jpg)

点击图片区域从相册选图，支持填写说明文字；图片保存到应用私有目录。

### 3.5 外观设置（仅当前笔记的背景）

![背景设置](docs/screenshots/05-appearance-background.jpg)

从编辑器进入时显示「背景 / 当前笔记」，提供米白、雾蓝、浅青、浅灰、淡紫 5 种淡色背景；右上角「完成」保存，左上角返回放弃。

### 3.6 外观设置（全局字体）

![字体设置](docs/screenshots/06-appearance-font.jpg)

字体提供默认、衬线、等宽、纤细、紧凑 5 种，应用到全部笔记与列表卡片。

### 3.7 分类管理

![分类管理](docs/screenshots/07-categories.jpg)

分类名称、颜色条、笔记数量一目了然；点击进入编辑，支持改名、改色、删除。

### 3.8 编辑器内切换分类

![分类选择](docs/screenshots/08-category-picker.jpg)

带分类色点的单选列表，当前分类显示勾选。

### 3.9 搜索

![搜索](docs/screenshots/09-search.jpg)

输入关键词后实时过滤，显示匹配数量，支持一键清除。

---

## 四、技术实现

### 4.1 总体架构

```
NotesList / NoteEditor / CategoryManager / AppearanceActivity
                    │ ContentResolver
                    ▼
             NotePadProvider
                    │ SQLiteOpenHelper
                    ▼
        note_pad.db（notes + categories）
```

- UI 通过 `ContentResolver` 访问数据，不直接操作数据库；
- Provider 在写操作后 `notifyChange`，页面通过 `ContentObserver` 自动刷新；
- 保留原示例的 URI / MIME / ContentProvider 设计，支持外部 `ACTION_EDIT`、`ACTION_INSERT` 入口。

### 4.2 数据库设计

`notes` 表：

| 列 | 类型 | 说明 |
| --- | --- | --- |
| `_id` | INTEGER | 主键 |
| `title` | TEXT | 标题 |
| `note` | TEXT | 正文 / 图片说明 |
| `created` | INTEGER | 创建时间 |
| `modified` | INTEGER | 最后编辑时间 |
| `category_id` | INTEGER | 分类 id，0 = 未分类 |
| `note_type` | INTEGER | 0 文本 / 1 清单 / 2 图片 |
| `check_items` | TEXT | 清单 JSON |
| `media_path` | TEXT | 图片相对路径 |
| `background` | INTEGER | 单篇笔记背景序号 0–4 |

`categories` 表：`_id`、`name`、`color`、`sort_order`。

数据库版本为 **4**；`onUpgrade` 会保留旧笔记并通过 `PRAGMA table_info` 补齐新增列，避免升级丢数据。

### 4.3 时间戳与搜索

时间戳：

```java
TimeText.shortTime(modifiedAt); // 今天 09:16 / 昨天 21:40 / 11月02日 18:05
```

搜索 selection：

```sql
(title LIKE ? OR note LIKE ? OR check_items LIKE ?)
AND category_id = ?
```

排序：`modified DESC`、`created DESC` 或 `title COLLATE LOCALIZED ASC`。

### 4.4 分类删除迁移

删除分类前先把属于该分类的笔记移到 0（未分类）：

```java
values.put(NotePad.Notes.COLUMN_NAME_CATEGORY_ID, 0);
db.update(notes, values, "category_id = ?", new String[] { categoryId });
```

再删除分类，并同时通知 `notes` 与 `categories` 两个 URI。

### 4.5 一体化编辑器

- 标题、元信息、正文直铺在页面上，无额外输入框边框；
- 元信息实时显示「最后编辑时间 · 非空白字数」；
- 底部工具条切换文本 / 清单 / 图片，当前类型蓝色高亮；
- 分类通过元信息行右侧的下拉弹窗切换；
- 字体 / 背景进入外观设置：
  - **背景只回传当前笔记**，完成时写入 `notes.background`；
  - **字体写全局偏好**，应用到列表与所有笔记；
  - 返回放弃修改；
- `onPause` 自动保存；空白新建笔记自动删除；
- 打开外观设置时不会触发自动保存/空笔记清理，因此返回后仍在当前编辑页。

### 4.6 外观与 UI 细节

- `util/Appearance`：背景序号、字体序号、`Typeface` 缓存；
- `AppearanceActivity`：临时选择 + 「完成」提交 + 返回取消；
- `SlashDrawable`：切角卡片 + 分类色条 + 右上角强调三角；
- `SkewDrawable`：平行四边形标签；
- 字体：Anton（`assets/fonts/anton.ttf`）用于英文标题；笔记字体使用系统 sans / serif / mono / light / condensed；
- 主页面、分类页固定米白背景；只有编辑器读取当前笔记的 `background`。

### 4.7 关键文件

| 模块 | 文件 |
| --- | --- |
| 数据契约 / URI / 列名 | `app/src/main/java/com/example/android/notepad/NotePad.java` |
| Provider、迁移、默认数据 | `NotePadProvider.java` |
| 列表、搜索、筛选、排序 | `NotesList.java` |
| 一体化编辑器 | `NoteEditor.java` |
| 外观设置 | `AppearanceActivity.java`、`util/Appearance.java` |
| 分类管理 | `CategoryManager.java`、`ui/CategoryAdapter.java` |
| 列表卡片 | `ui/NoteListAdapter.java`、`res/layout/item_note.xml` |
| 时间格式 | `util/TimeText.java` |
| 清单 JSON | `util/CheckItems.java` |
| 图片文件 | `util/MediaFiles.java` |
| 自绘背景 | `ui/SlashDrawable.java`、`ui/SkewDrawable.java` |

---

## 五、测试与验收

**测试环境**

- 模拟器：`Medium_Phone`（Android 17 / API 37，1080 × 2400，420 dpi）
- 构建：Gradle 9.5.0 + AGP 9.3.2 + JDK 25（Android Studio JBR）
- 方式：安装 Debug APK 手工操作，配合 `adb` 截图、`uiautomator` 控件坐标与 `content query` 校验数据库

**关键用例**

| 编号 | 用例 | 结果 |
| --- | --- | --- |
| T01 | 列表时间戳智能显示 | 通过 |
| T02 | 标题 / 正文 / 清单搜索 | 通过 |
| T03 | 分类筛选、分类计数 | 通过 |
| T04 | 新建 / 改名 / 改色 / 删除分类 | 通过 |
| T05 | 删除分类后笔记变为未分类 | 通过 |
| T06 | 文本编辑自动保存 | 通过 |
| T07 | 清单勾选、增删条目 | 通过 |
| T08 | 图片选择、说明文字、保存 | 通过 |
| T09 | 长按复制 / 删除 | 通过 |
| T10 | 排序切换 | 通过 |
| T11 | 单篇背景：A 设为雾蓝，B 与主页面保持米白 | 通过 |
| T12 | 选择背景后按返回，背景不保存 | 通过 |
| T13 | 选择背景后按「完成」，仅当前笔记保存 | 通过 |
| T14 | 字体「完成」保存、「返回」放弃 | 通过 |
| T15 | 新建笔记改背景后「完成」回到编辑页；空笔记返回后自动清理 | 通过 |
| T16 | `gradlew clean assembleDebug` 构建 | 通过 |

完整测试表（含数据库迁移、分类删除、图片持久化等）见 [docs/实验报告.md](docs/实验报告.md)。

---

## 六、构建与运行

1. 使用 Android Studio 打开项目，Gradle JDK 选择 **JDK 17+**（Android Studio 自带 JBR 即可）。
2. 运行 `app` 配置，或命令行构建：

```bat
gradlew.bat assembleDebug
```

APK 输出：`app/build/outputs/apk/debug/app-debug.apk`。

> 命令行构建时请确保 `JAVA_HOME` 指向 JDK 17 或更高版本；`compileSdk 37` 需要较新的 SDK 平台。
> `build.gradle` 已优先配置阿里云 Maven 镜像，避免 Google Maven 访问超时。

---

## 七、项目结构

```
app/src/main/
├── java/com/example/android/notepad/
│   ├── NotePad.java              # 数据契约：notes / categories 表、URI、类型常量
│   ├── NotePadProvider.java      # ContentProvider：CRUD、迁移、默认分类与示例笔记
│   ├── NotesList.java            # 列表页：搜索、分类筛选、排序、长按操作
│   ├── NoteEditor.java           # 一体化编辑器：文本 / 清单 / 图片、自动保存
│   ├── AppearanceActivity.java   # 外观设置：单篇背景 + 全局字体
│   ├── CategoryManager.java      # 分类管理：增删改、颜色
│   ├── TitleEditor.java          # 原示例的标题编辑（alternative action，保留）
│   ├── NotesLiveFolder.java      # 原示例的 Live Folder（保留）
│   ├── ui/                       # 列表适配器、分类标签、自绘 Drawable、字体
│   └── util/                     # 时间格式、清单 JSON、图片文件、分类读取、外观偏好
├── res/layout/                   # 浅色 P3R 布局
├── res/drawable(-nodpi)/         # 图标、Hero、淡色背景、自绘背景
├── res/values/                   # 颜色、样式、中文字符串
└── assets/fonts/anton.ttf        # Anton 字体（SIL OFL 1.1）
```

---

## 八、素材与版权

- **角色壁纸**：官方《Persona 3 Reload》手机壁纸，来源 [p3re.jp](https://p3re.jp/famitsu-wallpaper/)，版权归 **ATLUS / SEGA** 所有，仅用于课程学习与演示。
- **Anton 字体**：SIL Open Font License 1.1，许可证见 `app/src/main/assets/fonts/OFL.txt`。
- 五套淡色纯色背景、应用图标、自绘图形与全部界面代码为本次实验实现。

---

## 九、已知限制与改进方向

1. 图片笔记暂未处理 EXIF 旋转，也未提供裁剪、缩放；
2. 字体仅使用系统字体族，未内置中文手写字体；
3. 清单暂不支持拖拽排序；
4. 分类较多时依赖横向滚动，可考虑两行或底部抽屉；
5. 搜索使用 `LIKE`，大数据量时可改用 FTS；
6. 暂无导出 / 云备份 / 语音 / OCR（本次未选择这些扩展项）；
7. 原示例的 `androidTest` 依赖已被新版 SDK 移除，当前以模拟器手工用例验证，后续可引入 AndroidX Test 与 Room 进行现代化重构。

---

## 相关文档

- [实验报告（详细版）](docs/实验报告.md)
- [界面截图目录](docs/screenshots/)
