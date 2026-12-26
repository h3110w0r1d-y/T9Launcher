<div align="center">
  <img src="./image/icon.png" alt="T9启动器" width="128" height="128">
  <h1>T9启动器</h1>

[![GitHub release](https://img.shields.io/github/v/release/h3110w0r1d-y/T9Launcher)](https://github.com/h3110w0r1d-y/T9Launcher/releases)
[![CI/CD](https://github.com/h3110w0r1d-y/T9Launcher/actions/workflows/release.yml/badge.svg)](https://github.com/h3110w0r1d-y/T9Launcher/actions/workflows/release.yml)
![Android](https://img.shields.io/badge/Android-8.0%2B-blue)
![License](https://img.shields.io/github/license/h3110w0r1d-y/T9Launcher)
![GitHub stars](https://img.shields.io/github/stars/h3110w0r1d-y/T9Launcher?style=social)
</div>

---

## 技术栈

- Kotlin
- Jetpack Compose UI

## 项目背景

习惯了氢OS的上划九键搜索，换到 ColorOS 后虽然可以下划搜索，但是不带九键键盘、内容冗杂、体验很差。其他替代品大多不支持全拼，搜索速度慢，所以自己造一个。

## 安装应用

   - [![Get it on Play Store](image/google-play-badges.svg)](https://play.google.com/store/apps/details?id=com.h3110w0r1d.t9launcher)

   - [Latest Release](https://github.com/h3110w0r1d-y/T9Launcher/releases/latest)

   > 关于 Xposed 版本：~~借助Xposed实现应用保活，保证每次使用时不用等待加载应用列表。Play商店版本无Xposed功能。~~
   > 已经把保活功能单独做成了Xposed模块：https://github.com/h3110w0r1d-y/phoenix

## 主要功能

- 支持全拼、首字母、多音字搜索
- 支持全拼/首字母混合输入（比如搜索“T9启动器”，可以输入qidq/qdongq/qdqi/qdq）
- 支持特殊字符(除中英文和数字外的字符)，使用0表示（比如搜索1DM+，可以输入1dm0）
- 支持英文通过空格、大写字母分词
- 支持自定义应用列表的列数、高度、图标、字号和间距，预览可开关彩色尺寸标注
- 支持第三方图标包和 Android 13 及以上的主题化图标
- 支持自定义键盘样式，包括键盘高度、宽度、底部边距
- 快速输入时不会丢字符（按下按钮后手指移出按钮范围再抬起，按下的数字也会上屏。同类竞品很多没实现这个功能，导致快速输入时有时输入不上）
- 支持隐藏系统应用、隐藏自定义应用
- 支持按近 7 天的启动次数排序，同一启动入口更新或重装后仍保留窗口内的记录


## 使用说明

- 长按`⚙️`进入设置界面
- 点击`⌫`删除一个字符，长按/滑动`⌫`清空所有输入
- 长按任意数字显示隐藏应用
- 在「设置 → 应用列表样式 → 图标包」中选择并预览 ADW / Nova 兼容图标包。优先显示专属图标，未适配的应用按图标包的背景、缩放、遮罩和叠加层合成。没有合成规则时保留原图标。下拉应用列表可刷新图标。
- 在「应用列表样式」中可切换普通圆角和平滑圆角。默认图标和图标包分别保存圆角大小，图标包初始值为 0，保留原有轮廓。
- Android 13 及以上可选择「主题化图标」，使用应用提供的单色图层和 T9Launcher 当前主题配色。未提供单色图层的应用保留原图标。此功能不读取厂商主题商店的私有图标。
- Android 12 及以上：在「设置 → 悬浮启动器」中进入系统无障碍设置，为 T9Launcher 配置系统快捷方式。开启服务即显示面板；点击上方空白区域、返回或打开应用后会停用服务，下次使用快捷方式可重新打开。不额外显示自绘悬浮按钮。
- Android 8–11：启用悬浮启动器并开启无障碍服务后，显示应用图标按钮。按钮支持拖动吸边、闲置淡化和位置重置，点击可展开面板。
- 悬浮启动面板始终底部对齐并保留顶部退出区域，不受主页「全屏显示」开关影响。无障碍服务不读取其他应用的屏幕内容，不执行自动点击。

## 搜索示例

- `冰箱IceBox` → `bxib`（支持大写首字母分词）
- `Bambu Handy` → `bh`（支持空格分词）
- `高德地图` → `gaodeditu`（支持全拼）
- `高德地图` → `gddt`（支持首字母）
- `高德地图` → `gdedt`（支持首字母+全拼混合）
- `高德地图` → `ditu`（支持从中间开始搜索）
- `QQ邮箱` → `qqyo`（支持最后一个字拼一半）
- `1DM+` → `1dm0`（支持特殊字符，用0表示）


如有建议或问题欢迎提交 Issue 反馈。
