# Sonar — 视唱练耳 (MVP)

> **听不准没关系，先把"形状"听出来。**
> 一款面向 Z 世代的 Android 视唱练耳 App，把"旋律形状"作为独立评分维度。

## 文档

- [`docs/PRD.md`](docs/PRD.md) — 产品需求文档
- [`docs/TECH_DESIGN.md`](docs/TECH_DESIGN.md) — 技术架构
- [`docs/DESIGN_SPEC.md`](docs/DESIGN_SPEC.md) — UI / UX 规范（设计语言：Acoustic Mesh）

## 当前状态（v0.1 vertical slice）

- ✅ Gradle 工程 (AGP 9.1.0 / Kotlin 2.2.10 / Compose BOM 2024.09)
- ✅ Acoustic Mesh 设计系统（Plasma 紫 / Sonar 青 / Cherry 粉）
- ✅ 乐理领域模型：MIDI、PitchClass、Interval、Chord、Scale (17 种)、Melody
- ✅ 旋律形状评分引擎 ★（Pitch + Shape + Interval 三维，9/9 单元测试通过）
- ✅ 音频合成器（PCM 正弦 + 谐波 + ADSR 包络）
- ✅ 核心组件：PlasmaButton / GlassCard / ScoreRadar / ContourTrace / NoteOrb / **ContourEditor**
- ✅ 首页、音程训练、旋律训练（含形状画板 + 雷达图结果）
- 🟡 麦克风音准检测（YIN）— 计划中
- 🟡 云端 AI 诊断 — 计划中
- 🟡 进度持久化（Room）— 计划中

## 跑起来

```bash
./gradlew :app:assembleDebug          # 打 debug APK
./gradlew :app:testDebugUnitTest      # 单元测试
adb install app/build/outputs/apk/debug/app-debug.apk
```

最低 Android 8.0 (API 26)，编译目标 SDK 36。

## 关键文件导览

```
app/src/main/java/app/sonar/eartraining/
├── domain/
│   ├── music/        — 乐理领域模型
│   └── scoring/      — ★ 旋律形状评分（差异化核心）
├── audio/            — PCM 合成器
├── ui/
│   ├── theme/        — Acoustic Mesh 设计系统
│   ├── components/   — 设计系统的 Composable
│   ├── screens/      — 首页 / 音程 / 旋律
│   └── nav/          — 导航
└── MainActivity.kt
```

## 差异化卖点速读

| 维度 | 主流竞品 | Sonar |
|---|---|---|
| 评分 | 单一对错 | **Pitch / Shape / Interval 三维独立** |
| 移调容错 | 0 分 | shape ≥ 80 → "形状对了" |
| 输入方式 | 选项 / 唱 | 选项 / 唱 / **画形状** |
| 音阶库 | 大调 + 小调 | 17 种（含中国五声、Blues、教会调式） |
| 视觉 | 教科书 | Z 世代 / 暗色 / 玻璃态 / 渐变 |
