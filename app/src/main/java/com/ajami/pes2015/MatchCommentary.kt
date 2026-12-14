package com.ajami.pes2015

import.content.Context
import.speech.tts.TextToSpeech
import java.util.Locale
import kotlin.random.Random

/**
 * Device-native offline commentary. Speech quality and available voices depend on
 * Android's installed TTS voice packs; no network service or bundled recordings.
 */
class MatchCommentary(context: Context) {
    enum class Language { PERSIAN, ENGLISH }

    private var language = Language.PERSIAN
    private var ready = false
    private var crowdEnabled = true
    private val tts = TextToSpeech(context.applicationContext) { status ->
        ready = status == TextToSpeech.SUCCESS
        applyLanguage()
    }

    fun setLanguage(value: Language) {
        language = value
        applyLanguage()
    }

    fun currentLanguage(): Language = language

    fun setCrowdEnabled(enabled: Boolean) {
        crowdEnabled = enabled
    }

    fun isCrowdEnabled(): Boolean = crowdEnabled

    fun goal(homeScored: Boolean) {
        say(if (language == Language.PERSIAN) {
            if (homeScored) "گوووول! چه ضربه‌ای! ورزشگاه منفجر شد!" else "گل برای تیم میهمان! چه لحظه‌ای!"
        } else {
            if (homeScored) "What a goal! The stadium erupts!" else "Goal for the away side! What a moment!"
        })
        if (crowdEnabled) chant(true)
    }

    fun foul(penalty: Boolean) {
        say(if (language == Language.PERSIAN) {
            if (penalty) "داور نقطه پنالتی را نشان می‌دهد!" else "خطا اعلام می‌شود؛ ضربه آزاد."
        } else {
            if (penalty) "The referee points to the spot! Penalty!" else "The referee gives a free kick."
        })
    }

    fun card(red: Boolean) {
        say(if (language == Language.PERSIAN) {
            if (red) "کارت قرمز! بازیکن باید زمین را ترک کند." else "کارت زرد؛ اخطار به بازیکن."
        } else {
            if (red) "It's a red card! The player is sent off." else "A yellow card is shown."
        })
    }

    fun offside() {
        say(if (language == Language.PERSIAN) "آفساید اعلام شد؛ کمک‌داور پرچم را بالا برده است." else "Offside is given. The flag is up.")
    }

    fun chant(celebration: Boolean = false) {
        if (!crowdEnabled) return
        val phrase = if (language == Language.PERSIAN) {
            if (celebration) listOf("ایران! ایران!","بزن بریم!","تشویق کنید!").random()
            else listOf("ایران! ایران!","بزن بریم!").random()
        } else {
            if (celebration) listOf("Ole! Ole! Ole!","Come on! Come on!","Let's go!").random()
            else listOf("Ole! Ole!","Come on!").random()
        }
        say(phrase)
    }

    private fun say(text: String) {
        if (!ready) return
        tts.speak(text, TextToSpeech.QUEUE_ADD, null, "match-${System.nanoTime()}")
    }

    private fun applyLanguage() {
        if (!ready) return
        val locale = if (language == Language.PERSIAN) Locale("fa", "IR") else Locale.UK
        tts.language = locale
    }

    fun release() {
        tts.stop()
        tts.shutdown()
    }
}
