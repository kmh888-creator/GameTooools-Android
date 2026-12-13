# GameTooools-Android

一款采用 **Material 3** 设计的 Android 游戏工具箱。当前首期仅接入「物价统计器」，底部导航预留扩展位，后续可继续追加其他工具。

## 已实现功能：物价统计器

### 物品管理
- 添加物品：物品名称、最低价格、最高价格、物品类型（类型以单选列表选择）。
- 物品列表展示名称、价格区间、所属类型。
- 长按物品卡片弹出菜单：**编辑** / **详细信息** / **删除**（删除前二次确认）。
- 编辑可修改全部字段；详细信息页展示名称、最低价、最高价、类型、创建时间、更新时间。

### 搜索与筛选
- 顶部搜索框按物品名称实时过滤（忽略大小写）。
- 类型筛选在搜索结果之上二次过滤；筛选下拉的可选类型只取搜索结果中出现过的类型，搜索隐藏的结果不会参与筛选。

### 类型管理
- 主界面右上角入口进入类型管理。
- 添加类型；点击类型块进入编辑；类型块右侧垃圾桶删除类型（删除后，原该类型下物品自动归入「未分类」）。

### 数据持久化
- 使用 Room 本地数据库保存物品与类型，数据仅存于本机。

## 技术栈

- Kotlin + Jetpack Compose
- Material 3（支持动态取色）
- Navigation Compose
- Room（KSP 编译）
- MVVM + ViewModel / StateFlow

## 本地构建

- Android Studio Ladybug 或更新版本
- JDK 17
- compileSdk 35 / minSdk 26

克隆后用 Android Studio 打开根目录，等待 Gradle 同步完成即可运行。

## 如何新增一个底部工具

1. 在 `ui/nav/AppNavHost.kt` 中新增目标路由与页面 Composable。
2. 在 `ui/nav/AppBottomBar.kt` 的 `tabs` 列表中追加对应 `TabItem`（路由、名称、图标）。
3. 原页面无需改动，底部栏会自动展示新入口。

## 目录结构

```
app/src/main/java/com/gametoolbox/price/
├── MainActivity.kt
├── data/                 # Room 实体、DAO、数据库、仓库
└── ui/
    ├── nav/              # 路由与底部导航
    ├── price/            # 物价统计器页面与 ViewModel
    └── theme/            # Material 3 配色主题
```
