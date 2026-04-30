# Sonar — 技术架构文档

> **平台**：Android 原生（minSdk 26 / targetSdk 35）
> **语言**：Kotlin 2.0+
> **UI 框架**：Jetpack Compose + Material 3
> **构建**：Gradle 8.7+ / Kotlin DSL
> **包名**：`app.sonar.eartraining`

---

## 1. 技术选型与理由

| 领域 | 选型 | 理由 |
|---|---|---|
| **UI** | Jetpack Compose + Material 3 | 声明式 UI，动画/手势/主题切换简洁；Z 世代视觉所需的渐变、玻璃态、粒子效果易实现 |
| **DI** | Hilt | Google 官方，Compose 集成成熟 |
| **异步** | Coroutines + Flow | 音频流 + UI 更新，Flow 自然 |
| **数据库** | Room | 题库、历史、进度本地化 |
| **偏好** | DataStore (Proto) | 现代 SharedPreferences 替代 |
| **音频采集** | `AudioRecord` + Oboe (NDK 可选) | 低延迟麦克风采集，Oboe 提供 < 20ms 延迟 |
| **音频播放** | `MediaPlayer` + `SoundPool` + 自合成（OscillatorEngine） | 钢琴音色用 SoundFont (sf2) + Sonivox / 自定义 PCM 合成 |
| **音准检测** | TarsosDSP（Kotlin port）+ TFLite CREPE 模型 | TarsosDSP 做 YIN 算法（轻量），CREPE 做高精度（Pro 功能） |
| **MIDI / 乐谱** | `android.media.midi` + 自绘乐谱 Compose | 简单乐谱用 Compose Canvas 绘制；复杂用 VexFlow WebView |
| **导航** | Navigation Compose | 类型安全的导航 |
| **测试** | JUnit5 + Turbine + Roborazzi（截图） | 单元 + 流 + UI 截图回归 |
| **CI** | GitHub Actions | 编译 + 测试 + Lint |
| **监控** | Sentry | 崩溃 + 性能 |

> 不选 Flutter / RN：核心痛点是**音频低延迟**与**实时 DSP**，原生才有 Oboe + AAudio 直通；UI 也要充分发挥 Compose 在动画上的能力。

---

## 2. 模块化结构（Multi-Module）

```
earMusic/
├── app/                          # 应用壳，组装所有 feature
├── core/
│   ├── core-ui/                  # 设计系统 (color, type, components)
│   ├── core-data/                # Repository 层，数据来源抽象
│   ├── core-database/            # Room 实体与 DAO
│   ├── core-datastore/           # Proto DataStore
│   ├── core-audio/               # 音频引擎（采集/播放/合成）
│   ├── core-music/               # 乐理领域模型（音符、音程、和弦、音阶）
│   ├── core-pitch/               # 音准检测（YIN / CREPE）
│   ├── core-scoring/             # ★ 评分引擎（含形状评分）
│   ├── core-ai/                  # AI 提示生成（规则 + 云端可选）
│   └── core-common/              # 工具类、扩展函数
├── feature/
│   ├── feature-train-pitch/      # 单音
│   ├── feature-train-interval/   # 音程
│   ├── feature-train-chord/      # 和弦
│   ├── feature-train-melody/     # 旋律 ★
│   ├── feature-train-scale/      # 音阶
│   ├── feature-daily/            # 每日训练
│   ├── feature-insights/         # 诊断
│   ├── feature-onboarding/       # 引导
│   └── feature-settings/         # 设置
└── build-logic/                  # convention plugins
```

每个 module 用 build-logic 的 convention plugin 统一配置（compose、kotlin、hilt）。

---

## 3. 核心领域模型（core-music）

```kotlin
@JvmInline value class Midi(val value: Int)   // 0..127, C4 = 60
@JvmInline value class Cents(val value: Float) // 偏离半音的程度

enum class PitchClass(val semitone: Int) {
    C(0), Cs(1), D(2), Ds(3), E(4), F(5),
    Fs(6), G(7), Gs(8), A(9), As(10), B(11);
}

data class Note(val midi: Midi, val durationMs: Int = 500)

data class Interval(
    val semitones: Int,
    val name: String,        // "P5", "M3"
    val displayName: String  // "纯五度"
) {
    companion object {
        val ALL = listOf(
            Interval(1, "m2", "小二度"),
            Interval(2, "M2", "大二度"),
            // ...
            Interval(12, "P8", "纯八度"),
        )
    }
}

enum class ChordQuality { MAJ, MIN, AUG, DIM, MAJ7, DOM7, MIN7, M7B5, DIM7 }

data class Chord(
    val root: PitchClass,
    val quality: ChordQuality,
    val inversion: Int = 0
) {
    fun toMidi(octave: Int = 4): List<Midi> = …
}

data class Scale(
    val name: String,
    val intervals: List<Int>   // 半音步进
) {
    companion object {
        val MAJOR = Scale("Major", listOf(2,2,1,2,2,2,1))
        val DORIAN = Scale("Dorian", listOf(2,1,2,2,2,1,2))
        val PENTATONIC_CN = Scale("中国五声", listOf(2,2,3,2,3))
        val BLUES = Scale("Blues", listOf(3,2,1,1,3,2))
        // ...
    }
}

data class Melody(val notes: List<Note>) {
    val contour: List<ContourDir> get() = …       // U/D/S
    val intervals: List<Int> get() = …             // 相邻半音差
}

enum class ContourDir { UP, DOWN, SAME }
```

---

## 4. 评分引擎（core-scoring）★ 核心差异化

### 4.1 接口

```kotlin
data class MelodyScore(
    val pitch: Float,       // 0..100
    val shape: Float,       // 0..100
    val interval: Float,    // 0..100
    val final: Float,       // weighted
    val perNoteDeltaCents: List<Float>,
    val annotation: List<NoteAnnotation>
)

interface MelodyScorer {
    fun score(target: Melody, user: Melody): MelodyScore
}
```

### 4.2 形状评分（Levenshtein on contour）

```kotlin
fun shapeScore(target: List<ContourDir>, user: List<ContourDir>): Float {
    val dist = levenshtein(target, user)
    val maxLen = maxOf(target.size, user.size)
    return (1f - dist.toFloat() / maxLen).coerceAtLeast(0f) * 100f
}
```

### 4.3 音程序列评分（DTW 或 mean-abs-diff）

```kotlin
fun intervalScore(target: List<Int>, user: List<Int>): Float {
    if (target.size != user.size) return dtwIntervalScore(target, user)
    val mad = target.zip(user).map { (t, u) -> abs(t - u) }.average()
    return ((6f - mad.coerceAtMost(6.0)) / 6f * 100).toFloat()
}
```

### 4.4 综合分

```kotlin
final = 0.4 * pitch + 0.4 * shape + 0.2 * interval
```

权重可由用户在设置里调（音乐学院模式偏 pitch，流行/扒谱模式偏 shape）。

---

## 5. 音频管线（core-audio + core-pitch）

```
┌─────────────┐
│  AudioRecord │  16kHz / Mono / PCM16
└──────┬──────┘
       │ ByteBuffer (frame=2048, hop=512)
       ▼
┌──────────────┐
│ Pre-process  │  DC offset, normalization, HPF (80Hz)
└──────┬───────┘
       ▼
┌──────────────┐
│ Pitch Detect │  YIN (default) | CREPE (Pro, TFLite)
└──────┬───────┘
       │ f0 (Hz) per frame
       ▼
┌──────────────┐
│ Note Tracker │  median filter + onset detection
└──────┬───────┘
       │ List<Note>
       ▼
┌──────────────┐
│   Scorer     │
└──────────────┘
```

### 关键参数
- 采样率：16 kHz（足够覆盖 ~7 kHz 音乐基频）
- 帧长：2048 samples (~128ms)
- Hop：512 samples (~32ms)
- 延迟目标：< 80ms（采集 + 检测 + 渲染）

### 音准检测的两条路
| 方法 | 精度 | 资源 | 用途 |
|---|---|---|---|
| **YIN** (TarsosDSP) | ±10 cents | CPU 极低 | Free，实时 |
| **CREPE-tiny** (TFLite) | ±5 cents | 模型 ~5MB，CPU/GPU | Pro，高精度 |

---

## 6. UI 设计系统（core-ui）

详见 `DESIGN_SPEC.md`。技术要点：

- `SonarTheme { … }` Composable 包裹整个应用
- Material 3 dynamic color 关闭，使用品牌色
- 自定义 `SonarColors`、`SonarShapes`、`SonarMotion`
- 字体：HarmonyOS Sans（中文）+ Inter Variable（英文）+ JetBrains Mono（数据）
- 动画：Compose 默认的 spring + 自定义 `EaseOutExpo`
- 玻璃态：使用 `Modifier.blur` (API 31+) + 半透明渐变层；低 API 降级为深色卡片
- 触觉：`HapticFeedbackType.LongPress` (答对) / `TextHandleMove` (答错)

---

## 7. 数据层

### 7.1 Room 实体

```kotlin
@Entity
data class TrainingSession(
    @PrimaryKey val id: String,
    val type: TrainingType,    // PITCH/INTERVAL/CHORD/MELODY/SCALE
    val startTime: Long,
    val endTime: Long?,
    val totalQuestions: Int,
    val correctCount: Int,
    val avgScore: Float,
    val payload: String        // JSON: 详细每题数据
)

@Entity
data class UserProgress(
    @PrimaryKey val skillId: String,   // "interval.M3"
    val attempts: Int,
    val correct: Int,
    val lastSeenAt: Long,
    val masteryScore: Float    // 0..1
)

@Entity data class DailyStreak(...)
@Entity data class Badge(...)
```

### 7.2 DataStore（用户偏好）

```protobuf
message UserPrefs {
  bool dark_mode = 1;
  string instrument_pack = 2;       // "piano" / "violin" / "synth"
  AiHintLevel ai_hints = 3;          // SILENT / WHISPER / HANDS_ON
  ScoringWeights scoring = 4;
  string locale = 5;
  ...
}
```

### 7.3 Repository 抽象

```kotlin
interface TrainingRepository {
    suspend fun saveSession(session: TrainingSession)
    fun observeProgress(): Flow<List<UserProgress>>
    suspend fun nextDailyQuestions(): List<Question>
}
```

---

## 8. AI 模块（core-ai）

### 8.1 本地规则引擎（v1 默认）

针对常见错误模式硬编码提示：

```kotlin
class RuleBasedHintEngine : HintEngine {
    fun hintFor(context: HintContext): Hint = when {
        context.consecutiveWrong >= 3 && context.errorPattern.semitoneOff == 1 ->
            Hint("再听一遍 — 这次注意，每个音都比你猜的高一个半音。")
        context.errorPattern.contourFlipped ->
            Hint("方向反了。这段旋律是上行的，你画成了下行。")
        // ... 30+ rules
        else -> Hint("回到参考音再听一次。")
    }
}
```

### 8.2 云端 LLM（Pro，可选）

- API：调用自有后端，后端转发到 Anthropic / OpenAI
- 后端用 Vercel Functions（Node.js / Fluid Compute）
- 输入：本次会话错题序列 + 用户历史弱项
- 输出：JSON schema 严格约束的 3 句反馈
- 频率：每天每用户 ≤ 5 次（防滥用）

---

## 9. 安全与隐私

- 麦克风权限：仅在用户进入"唱"模式时申请；用完即释放
- **音频不上传**：所有 pitch detection 本地完成
- 云端 AI 调用：仅传文本（错误模式编码），不传音频
- Sentry：脱敏处理，不上传 PII
- Room 数据库：默认明文（无敏感数据），可选 SQLCipher

---

## 10. 性能预算

| 指标 | 目标 |
|---|---|
| 冷启动 | < 1.5s（Pixel 7） |
| 首屏 TTI | < 2s |
| 听音播放延迟 | < 50ms |
| 麦克风→反馈延迟 | < 100ms |
| APK 大小 | < 25MB（不含 CREPE 模型） |
| 内存（训练态） | < 150MB |

---

## 11. 测试策略

| 层 | 工具 | 覆盖目标 |
|---|---|---|
| 单元 | JUnit5 | 评分算法、乐理工具 100% |
| 流 | Turbine | ViewModel 状态流 |
| UI | Compose UI Test + Roborazzi | 关键屏幕截图回归 |
| 集成 | Robolectric | Repository → Room |
| E2E | Maestro | 关键用户路径 |

CI 矩阵：API 26 / 30 / 34 / 35 各跑一次。

---

## 12. 路线图

### Sprint 0（本周）
- [x] PRD / Tech / Design Spec
- [ ] 项目脚手架（Gradle + Compose + Hilt + Room）
- [ ] 设计系统骨架（颜色、字体、组件）
- [ ] 音乐领域模型 + 评分引擎单测

### Sprint 1
- [ ] 音频引擎（播放器 + 合成）
- [ ] 单音/音程训练 UI
- [ ] 进度持久化

### Sprint 2
- [ ] 麦克风音准检测（YIN）
- [ ] 旋律训练 + 形状评分 ★
- [ ] AI 规则提示

### Sprint 3
- [ ] 和弦/音阶训练
- [ ] Daily + Insights
- [ ] 引导 + 设置

### Sprint 4（v1.0）
- [ ] 性能调优 + Beta 内测
- [ ] 上架 Google Play
