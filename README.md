# GameTooools-Android

一款 **Material 3** 风格的 Android 游戏工具箱。首期接入「物价统计器」，底部导航预留扩展位，后续可以继续往里加其他小工具。

## 功能：物价统计器

### 物品管理
- 添加物品：物品名称、最低价格、最高价格、物品类型（类型以单选列表选择）。
- 列表卡片展示名称、价格区间、所属类型。
- **点击卡片**进入详细信息；**长按卡片**弹出菜单：编辑 / 详细信息。
- 编辑可修改全部字段；详细信息页展示名称、最低价、最高价、类型、创建时间、更新时间。

### 搜索与筛选
- 顶部搜索框按物品名称实时过滤（忽略大小写）。
- 类型筛选在搜索结果之上二次过滤；筛选下拉的可选类型**只取搜索结果中出现过的类型**，被搜索隐藏的结果不会出现在筛选项里。
- 已选类型被搜索排除后，自动回到「全部」。

### 类型管理
- 主界面右上角按钮进入类型管理。
- 添加类型；点击类型块进入编辑；类型块右侧垃圾桶删除类型。
- 删除类型时，该类型下的物品自动归入「未分类」，不会丢数据。

### 数据持久化
- Room 本地数据库，物品与类型仅保存在本机。

## 底部导航扩展

当前底部栏只有「物价」一个入口。新增工具只需两步：

1. 在 `ui/nav/AppNav.kt` 里加路由和页面，并在 `AppNavHost` 中注册。
2. 在 `ui/nav/AppBottomBar.kt` 的 `tabs` 列表里追加一项 `TabItem(route, 名称, 图标)`。

## 技术栈

| 项 | 说明 |
| --- | --- |
| 语言 | Kotlin |
| UI | Jetpack Compose + Material 3（支持动态取色） |
| 导航 | Navigation Compose |
| 存储 | Room（KSP） |
| 架构 | MVVM + StateFlow（单一 UI 状态） |

## 构建

- JDK 17
- Android SDK Platform 35 / Build-Tools 35.0.0
- minSdk 26，targetSdk 35

用 Android Studio 打开根目录直接 Sync；命令行构建：

```bash
./gradlew assembleDebug      # 调试包
./gradlew assembleRelease    # 发布包（需 keystore.properties）
```

> 仓库未内置 `gradle-wrapper.jar`（二进制文件）。若 `./gradlew` 不可用，用 Android Studio 打开一次让其生成，或执行 `gradle wrapper --gradle-version 8.9`。

### 发布签名

在根目录新建 `keystore.properties`（已被 `.gitignore` 忽略）：

```properties
storeFile=your-release.jks
storePassword=******
keyAlias=your-alias
keyPassword=******
```

存在该文件时 `release` 变体自动签名，否则产出未签名包。

## 目录结构

```
app/src/main/java/com/gametoolbox/price/
├── MainActivity.kt        # 入口，承载 NavHost 与底部栏
├── data/                  # Room 实体、DAO、数据库、仓库
└── ui/
    ├── nav/               # 路由、底部导航
    ├── price/             # 物价统计器页面与 ViewModel
    └── theme/             # Material 3 配色
```

## 发布

安装包在 [Releases](https://github.com/kmh888-creator/GameTooools-Android/releases) 页下载。
