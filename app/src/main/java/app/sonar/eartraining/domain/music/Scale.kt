package app.sonar.eartraining.domain.music

/**
 * A scale is defined by the semitone steps between consecutive degrees.
 * The sum of [intervals] equals 12 for octave-repeating scales.
 */
data class Scale(
    val key: String,
    val displayName: String,
    val displayNameZh: String,
    val family: ScaleFamily,
    val intervals: List<Int>,
    val moodTag: String = "",
) {
    /** Returns MIDI degrees of the scale starting from the given root. */
    fun degrees(root: Midi): List<Midi> {
        val out = mutableListOf(root)
        var acc = root.value
        for (step in intervals) {
            acc += step
            out += Midi(acc)
        }
        return out
    }

    companion object {
        // Basic
        val MAJOR = Scale("major", "Major", "大调", ScaleFamily.BASIC, listOf(2,2,1,2,2,2,1), "明亮")
        val NATURAL_MINOR = Scale("nat_minor", "Natural Minor", "自然小调", ScaleFamily.BASIC, listOf(2,1,2,2,1,2,2), "深情")
        val HARMONIC_MINOR = Scale("har_minor", "Harmonic Minor", "和声小调", ScaleFamily.BASIC, listOf(2,1,2,2,1,3,1), "戏剧")
        val MELODIC_MINOR = Scale("mel_minor", "Melodic Minor", "旋律小调", ScaleFamily.BASIC, listOf(2,1,2,2,2,2,1), "流畅")

        // Modes
        val IONIAN = Scale("ionian", "Ionian", "伊奥尼亚", ScaleFamily.MODAL, listOf(2,2,1,2,2,2,1), "等同大调")
        val DORIAN = Scale("dorian", "Dorian", "多利亚", ScaleFamily.MODAL, listOf(2,1,2,2,2,1,2), "酷爵士")
        val PHRYGIAN = Scale("phrygian", "Phrygian", "弗里几亚", ScaleFamily.MODAL, listOf(1,2,2,2,1,2,2), "异域")
        val LYDIAN = Scale("lydian", "Lydian", "利底亚", ScaleFamily.MODAL, listOf(2,2,2,1,2,2,1), "梦幻")
        val MIXOLYDIAN = Scale("mixolydian", "Mixolydian", "混合利底亚", ScaleFamily.MODAL, listOf(2,2,1,2,2,1,2), "蓝调摇滚")
        val AEOLIAN = Scale("aeolian", "Aeolian", "爱奥尼亚", ScaleFamily.MODAL, listOf(2,1,2,2,1,2,2), "等同自然小调")
        val LOCRIAN = Scale("locrian", "Locrian", "洛克利亚", ScaleFamily.MODAL, listOf(1,2,2,1,2,2,2), "不安")

        // Jazz / Blues
        val BLUES = Scale("blues", "Blues", "蓝调", ScaleFamily.JAZZ, listOf(3,2,1,1,3,2), "灵魂")
        val BEBOP = Scale("bebop", "Bebop Major", "比波普大调", ScaleFamily.JAZZ, listOf(2,2,1,2,1,1,2,1), "炫技")
        val ALTERED = Scale("altered", "Altered", "变化", ScaleFamily.JAZZ, listOf(1,2,1,2,2,2,2), "外向")
        val HALF_WHOLE_DIM = Scale("hwdim", "Half-Whole Diminished", "半全减音阶", ScaleFamily.JAZZ, listOf(1,2,1,2,1,2,1,2), "悬疑")

        // World
        val PENTATONIC_CN = Scale("pent_cn", "Chinese Pentatonic", "中国五声", ScaleFamily.WORLD, listOf(2,2,3,2,3), "古典")
        val HIRAJOSHI = Scale("hirajoshi", "Hirajoshi", "日本平调子", ScaleFamily.WORLD, listOf(2,1,4,1,4), "禅意")
        val HUNGARIAN_MIN = Scale("hun_min", "Hungarian Minor", "匈牙利小调", ScaleFamily.WORLD, listOf(2,1,3,1,1,3,1), "吉普赛")

        // Modern / Symmetric
        val WHOLE_TONE = Scale("whole_tone", "Whole Tone", "全音阶", ScaleFamily.MODERN, listOf(2,2,2,2,2,2), "漂浮")
        val CHROMATIC = Scale("chromatic", "Chromatic", "半音阶", ScaleFamily.MODERN, listOf(1,1,1,1,1,1,1,1,1,1,1,1), "上色")

        val ALL = listOf(
            MAJOR, NATURAL_MINOR, HARMONIC_MINOR, MELODIC_MINOR,
            DORIAN, PHRYGIAN, LYDIAN, MIXOLYDIAN, LOCRIAN,
            BLUES, BEBOP, ALTERED, HALF_WHOLE_DIM,
            PENTATONIC_CN, HIRAJOSHI, HUNGARIAN_MIN,
            WHOLE_TONE,
        )
    }
}

enum class ScaleFamily(val displayNameZh: String) {
    BASIC("基础"),
    MODAL("教会调式"),
    JAZZ("爵士/蓝调"),
    WORLD("民族/世界"),
    MODERN("现代/对称")
}
