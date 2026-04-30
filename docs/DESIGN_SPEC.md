# Sonar — UI / UX 设计规范

> 设计语言代号：**Acoustic Mesh**（声学网格）
> 灵感：Linear × Spotify Wrapped × Arc Browser × Apple Sport's Energy Rings

---

## 1. 设计原则

1. **Sound is visible** — 每一个声音都有可视化的"形状"。
2. **Dark first** — 深色是主场景，浅色是兼容性。
3. **One thumb away** — 主操作区永远在屏幕下半部 60%。
4. **Texture > flat** — 用渐变光晕、磨砂、噪点对抗 Material Design 的扁平。
5. **Motion has meaning** — 动画反映声音的物理性（推、拉、回弹）。
6. **Quiet by default, loud when needed** — 平时安静专注，正反馈时浓墨重彩。

---

## 2. 色彩系统

### 2.1 品牌色（Z 世代友好的"电子声波"配色）

```kotlin
object SonarColors {
    // Primary — 电波紫
    val Plasma = Color(0xFF7C5BFF)
    val PlasmaSoft = Color(0xFFA68DFF)
    val PlasmaDeep = Color(0xFF4A2DC9)

    // Secondary — 荧光青（用于"形状"维度）
    val Sonar = Color(0xFF00E5C7)
    val SonarSoft = Color(0xFF6FFFE3)

    // Accent — 樱粉（庆祝/正反馈）
    val Cherry = Color(0xFFFF4D8D)
    val CherrySoft = Color(0xFFFF8AB1)

    // Neutral
    val Ink = Color(0xFF0A0A0F)        // 主背景
    val Slate = Color(0xFF14141C)      // 卡片
    val Mist = Color(0xFF2A2A38)       // 边框
    val Ash = Color(0xFF6B6B7B)        // 二级文字
    val Pearl = Color(0xFFE8E8F0)      // 一级文字

    // Semantic
    val Success = Color(0xFF34D399)
    val Warning = Color(0xFFFBBF24)
    val Error = Color(0xFFF87171)
}
```

### 2.2 渐变库

```kotlin
val PlasmaGradient = Brush.linearGradient(
    listOf(Color(0xFF7C5BFF), Color(0xFFFF4D8D))
)
val SonarGradient = Brush.linearGradient(
    listOf(Color(0xFF00E5C7), Color(0xFF7C5BFF))
)
val NightGradient = Brush.verticalGradient(
    listOf(Color(0xFF14141C), Color(0xFF0A0A0F))
)
```

每个训练模块对应一种渐变（识别强）：
- 单音 → Plasma
- 音程 → Sonar
- 和弦 → Cherry × Plasma
- 旋律 → Sonar × Cherry（旗舰功能用最饱和组合）
- 音阶 → 黄绿渐变

---

## 3. 字体系统

| 角色 | 字体 | 用途 |
|---|---|---|
| Display | **Inter Variable** (wght 700) | Hero 数字（分数、连击数） |
| Title | **HarmonyOS Sans** SC Bold | 中文标题 |
| Body | **HarmonyOS Sans** SC Regular | 正文 |
| Mono | **JetBrains Mono** | 数据、音名（如 "F♯5 +12¢"） |

字号阶梯（Compose 体系）：

```kotlin
val Typography = Typography(
    displayLarge = TextStyle(fontSize = 48.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp),
    displayMedium = 36.sp,
    headlineLarge = 28.sp,
    titleLarge = 22.sp,
    titleMedium = 18.sp,
    bodyLarge = 16.sp,
    bodyMedium = 14.sp,
    labelLarge = 13.sp,
    labelSmall = 11.sp,
)
```

---

## 4. 形状与圆角

```kotlin
val SonarShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small      = RoundedCornerShape(12.dp),
    medium     = RoundedCornerShape(20.dp),
    large      = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)
```

卡片默认 `large`（28dp）。Hero 卡片 `extraLarge`（36dp）。按钮 `medium`（20dp）。

---

## 5. 关键组件规格

### 5.1 PlasmaButton（主按钮）

- 高度 56dp
- 圆角 28dp（pill）
- 背景：`PlasmaGradient`
- 文字：Pearl，bold，16sp
- 按下：scale 0.96，haptic light
- 加载态：内嵌脉冲圈

### 5.2 GlassCard（玻璃态卡片）

- API 31+：`Modifier.blur(20.dp).background(Color.White.copy(alpha = 0.06f))`
- API 30-：纯色 `SonarColors.Slate` + 1dp 边框 `Mist`
- 内边距 20dp
- 圆角 28dp

### 5.3 ScoreRadar（三维评分雷达）★

为旋律评分定制的 Composable：

- Canvas 绘制
- 三个轴：Pitch（紫）/ Shape（青）/ Interval（粉）
- 数据点用渐变填充 + 发光描边
- 出现动画：从中心扩散，0.8s spring

### 5.4 ContourTrace（旋律形状对比）★

- 横轴：时间
- 纵轴：相对音高（不显示绝对音名）
- 两条曲线叠加：目标（虚线，Pearl）+ 用户（实线，渐变粗描边）
- 错误段落用 Cherry 高亮
- 可点击某个音查看详情

### 5.5 PianoKeyboard（屏幕钢琴）

- 88 键 / 49 键 / 25 键 三档
- 黑键白键比例 7:11
- 长按可滑奏
- 当前播放音用 Plasma 光圈高亮（0.5s 衰减）

### 5.6 NoteOrb（音符光球）

播放单音 / 和弦时使用：
- 圆球 + 外发光
- 半径随响度脉冲（呼吸 ±10%）
- 颜色对应当前音的"颜色"（用 Scriabin 色谱映射，做差异化）

---

## 6. 动效原则

| 场景 | 时长 | 曲线 |
|---|---|---|
| 进入页面 | 280ms | `EaseOutExpo` |
| 答对反馈 | 600ms | spring(damping=0.6) + 粒子爆破 |
| 答错反馈 | 200ms | 横向震动 ±8dp，2 次 |
| 切换 Tab | 240ms | `FastOutSlowIn` |
| Daily 完成卡片登场 | 1.2s | 多元素 stagger + scale + fade |

**所有动画可在设置里减弱**（Accessibility）。

---

## 7. 触觉反馈

| 事件 | Haptic |
|---|---|
| 答对 | `LongPress`（中等强度） |
| 答错 | `TextHandleMove`（轻微） |
| 选择题选项 | `KeyboardTap` |
| 进入下一题 | `Confirm` |
| 解锁徽章 | 自定义模式（强-停-强-停-长） |

---

## 8. 屏幕信息密度

- **训练态**：极简，只剩当前题目 + 选项 + 进度
- **结果态**：信息密集，雷达图 + 对比图 + 文字诊断
- **Daily 总结**：海报式，可一键分享
- **Insights**：图表为主，最多 3 个并列模块

---

## 9. 关键屏幕清单

| 屏 | 名称 | 状态 |
|---|---|---|
| 01 | Splash / Onboarding | 待设计 |
| 02 | 首页（Daily 入口） | 待设计 |
| 03 | 训练中心 | 待设计 |
| 04 | 训练-单音 | 待设计 |
| 05 | 训练-音程 | 待设计 |
| 06 | 训练-和弦 | 待设计 |
| 07 | 训练-旋律（含形状评分）★ | 待设计 |
| 08 | 训练-音阶 | 待设计 |
| 09 | Daily 结果卡 | 待设计 |
| 10 | 诊断 Insights | 待设计 |
| 11 | 个人中心 | 待设计 |
| 12 | 设置 | 待设计 |
| 13 | Pro 解锁页 | 待设计 |

---

## 10. 可访问性

- 最小触控热区 48×48dp
- 颜色对比度 ≥ AA（关键文字 ≥ AAA）
- 所有图表提供文字替代描述
- 减弱动效开关
- 字号跟随系统设置（最大 200%）
- 听障模式：所有声音事件有视觉等效（闪光/震动）

---

## 11. 资产清单

- App Icon（自适应，Plasma 色）
- 启动屏 Logo Lottie（声波扩散动画）
- 7 种乐器音色 sf2（钢琴 / 电钢 / 合成 / 弦乐 / 吉他 / 木管 / 人声）
- 30 个徽章 SVG
- 引导插画 4 张（Lottie）

> 资产先用 placeholder 推进；MVP 上线前由 designer 替换。
