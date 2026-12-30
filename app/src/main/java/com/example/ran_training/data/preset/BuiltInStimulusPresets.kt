package com.example.ran_training.data.preset

import com.example.ran_training.domain.model.ColorPaletteType
import com.example.ran_training.domain.model.StimulusColor
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.StimulusObject

/**
 * Standardized built-in stimulus pools for RAN / RAS / Stroop protocols.
 * The first 5 entries of each pool represent the canonical clinical 5-item set.
 */
object BuiltInStimulusPresets {

    /**
     * Russian visually distinct letters.
     * Default 5: А, О, С, Н, Т.
     */
    val russianLetters: List<String> = listOf(
        "А", "О", "С", "Н", "Т",
        "Е", "К", "М", "Р", "В",
        "Л", "П", "Д", "И", "У",
        "Г", "З", "Б", "Ж", "Ф"
    )

    /**
     * English letters.
     * Default 5: A, O, T, I, N.
     */
    val englishLetters: List<String> = listOf(
        "A", "O", "T", "I", "N",
        "S", "R", "E", "L", "D",
        "C", "M", "P", "B", "H",
        "G", "K", "U", "V", "W",
        "F", "Y", "Z", "X", "J", "Q"
    )

    /**
     * Digits 1..9 ordered so the default 5 are 2, 4, 6, 7, 9.
     */
    val digits: List<String> = listOf(
        "2", "4", "6", "7", "9",
        "1", "3", "5", "8"
    )

    /**
     * Classic RAN 5-color palette (Red, Yellow, Green, Blue, Brown) plus 3 extras.
     */
    val standardColors: List<StimulusColor> = listOf(
        StimulusColor(
            id = "red",
            nameEn = "Red",
            nameRu = "Красный",
            argbHex = 0xFFD32F2F,
            textOnColorArgbHex = 0xFFFFFFFF
        ),
        StimulusColor(
            id = "yellow",
            nameEn = "Yellow",
            nameRu = "Жёлтый",
            argbHex = 0xFFFBC02D,
            textOnColorArgbHex = 0xFF1A1A1A
        ),
        StimulusColor(
            id = "green",
            nameEn = "Green",
            nameRu = "Зелёный",
            argbHex = 0xFF2E7D32,
            textOnColorArgbHex = 0xFFFFFFFF
        ),
        StimulusColor(
            id = "blue",
            nameEn = "Blue",
            nameRu = "Синий",
            argbHex = 0xFF1976D2,
            textOnColorArgbHex = 0xFFFFFFFF
        ),
        StimulusColor(
            id = "brown",
            nameEn = "Brown",
            nameRu = "Коричневый",
            argbHex = 0xFF6D4C41,
            textOnColorArgbHex = 0xFFFFFFFF
        ),
        StimulusColor(
            id = "purple",
            nameEn = "Purple",
            nameRu = "Фиолетовый",
            argbHex = 0xFF7B1FA2,
            textOnColorArgbHex = 0xFFFFFFFF
        ),
        StimulusColor(
            id = "orange",
            nameEn = "Orange",
            nameRu = "Оранжевый",
            argbHex = 0xFFF57C00,
            textOnColorArgbHex = 0xFF1A1A1A
        ),
        StimulusColor(
            id = "black",
            nameEn = "Black",
            nameRu = "Чёрный",
            argbHex = 0xFF212121,
            textOnColorArgbHex = 0xFFFFFFFF
        )
    )

    /**
     * Okabe-Ito colorblind-friendly (CVD-safe) palette.
     */
    val okabeItoColors: List<StimulusColor> = listOf(
        StimulusColor(
            id = "vermilion",
            nameEn = "Vermilion",
            nameRu = "Алый",
            argbHex = 0xFFD55E00,
            textOnColorArgbHex = 0xFFFFFFFF
        ),
        StimulusColor(
            id = "sky_blue",
            nameEn = "Sky Blue",
            nameRu = "Голубой",
            argbHex = 0xFF56B4E9,
            textOnColorArgbHex = 0xFF1A1A1A
        ),
        StimulusColor(
            id = "bluish_green",
            nameEn = "Green",
            nameRu = "Зелёный",
            argbHex = 0xFF009E73,
            textOnColorArgbHex = 0xFFFFFFFF
        ),
        StimulusColor(
            id = "yellow",
            nameEn = "Yellow",
            nameRu = "Жёлтый",
            argbHex = 0xFFF0E442,
            textOnColorArgbHex = 0xFF1A1A1A
        ),
        StimulusColor(
            id = "blue",
            nameEn = "Blue",
            nameRu = "Синий",
            argbHex = 0xFF0072B2,
            textOnColorArgbHex = 0xFFFFFFFF
        ),
        StimulusColor(
            id = "orange",
            nameEn = "Orange",
            nameRu = "Оранжевый",
            argbHex = 0xFFE69F00,
            textOnColorArgbHex = 0xFF1A1A1A
        ),
        StimulusColor(
            id = "reddish_purple",
            nameEn = "Purple",
            nameRu = "Пурпурный",
            argbHex = 0xFFCC79A7,
            textOnColorArgbHex = 0xFF1A1A1A
        )
    )

    /**
     * High-contrast accessible palette optimized for maximum luminance separation on light surfaces.
     */
    val highContrastColors: List<StimulusColor> = listOf(
        StimulusColor(
            id = "hc_black",
            nameEn = "Black",
            nameRu = "Чёрный",
            argbHex = 0xFF000000,
            textOnColorArgbHex = 0xFFFFFFFF
        ),
        StimulusColor(
            id = "hc_crimson",
            nameEn = "Red",
            nameRu = "Красный",
            argbHex = 0xFFB71C1C,
            textOnColorArgbHex = 0xFFFFFFFF
        ),
        StimulusColor(
            id = "hc_cobalt",
            nameEn = "Blue",
            nameRu = "Синий",
            argbHex = 0xFF0D47A1,
            textOnColorArgbHex = 0xFFFFFFFF
        ),
        StimulusColor(
            id = "hc_emerald",
            nameEn = "Green",
            nameRu = "Зелёный",
            argbHex = 0xFF1B5E20,
            textOnColorArgbHex = 0xFFFFFFFF
        ),
        StimulusColor(
            id = "hc_amber",
            nameEn = "Orange",
            nameRu = "Оранжевый",
            argbHex = 0xFFE65100,
            textOnColorArgbHex = 0xFFFFFFFF
        ),
        StimulusColor(
            id = "hc_magenta",
            nameEn = "Purple",
            nameRu = "Фиолетовый",
            argbHex = 0xFF880E4F,
            textOnColorArgbHex = 0xFFFFFFFF
        ),
        StimulusColor(
            id = "hc_teal",
            nameEn = "Teal",
            nameRu = "Бирюзовый",
            argbHex = 0xFF006064,
            textOnColorArgbHex = 0xFFFFFFFF
        )
    )

    /**
     * 10 familiar high-frequency objects with localized RU/EN labels and vector icon keys.
     */
    val objects: List<StimulusObject> = listOf(
        StimulusObject(id = "house", labelEn = "House", labelRu = "Дом", iconKey = "house"),
        StimulusObject(id = "cat", labelEn = "Cat", labelRu = "Кот", iconKey = "cat"),
        StimulusObject(id = "sun", labelEn = "Sun", labelRu = "Солнце", iconKey = "sun"),
        StimulusObject(id = "apple", labelEn = "Apple", labelRu = "Яблоко", iconKey = "apple"),
        StimulusObject(id = "car", labelEn = "Car", labelRu = "Машина", iconKey = "car"),
        StimulusObject(id = "ball", labelEn = "Ball", labelRu = "Мяч", iconKey = "ball"),
        StimulusObject(id = "fish", labelEn = "Fish", labelRu = "Рыба", iconKey = "fish"),
        StimulusObject(id = "key", labelEn = "Key", labelRu = "Ключ", iconKey = "key"),
        StimulusObject(id = "book", labelEn = "Book", labelRu = "Книга", iconKey = "book"),
        StimulusObject(id = "cup", labelEn = "Cup", labelRu = "Чашка", iconKey = "cup")
    )

    fun lettersFor(language: StimulusLanguage): List<String> = when (language) {
        StimulusLanguage.EN -> englishLetters
        StimulusLanguage.RU -> russianLetters
    }

    fun colorsFor(palette: ColorPaletteType): List<StimulusColor> = when (palette) {
        ColorPaletteType.STANDARD -> standardColors
        ColorPaletteType.COLORBLIND_SAFE -> okabeItoColors
        ColorPaletteType.HIGH_CONTRAST -> highContrastColors
    }
}
