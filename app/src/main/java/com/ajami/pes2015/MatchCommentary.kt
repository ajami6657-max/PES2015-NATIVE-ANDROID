package com.ajami.pes2015

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Device-native offline commentary. Speech quality and available voices depend on
 * Android's installed TTS voice packs; no network service or bundled recordings.
 */
class MatchCommentary(context: Context) {
    enum class Language { PERSIAN, ENGLISH }

    private var language = Language.PERSIAN
    private var ready = false
    private var crowdEnabled = true
    private var lastMatchSlot = -1
    private val recentLines = ArrayDeque<String>()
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

    /** Automatic play-by-play throughout the match; called from the match clock. */
    fun onMatchClock(seconds: Int, homeName: String, awayName: String, homeGoals: Int, awayGoals: Int) {
        val minute = seconds / 60
        val slot = seconds / 30
        if (slot == lastMatchSlot) return
        lastMatchSlot = slot

        val home = homeName.ifBlank { "تیم میزبان" }
        val away = awayName.ifBlank { "تیم میهمان" }
        val lines = if (language == Language.PERSIAN) {
            when {
                seconds < 3 -> listOf("سوت آغاز مسابقه به صدا درمی‌آید. بازی را دنبال می‌کنیم.")
                minute in 44..46 -> listOf("به دقایق پایانی نیمه اول نزدیک می‌شویم. نتیجه بازی $homeGoals بر $awayGoals است.")
                minute >= 90 -> listOf("وقت قانونی مسابقه به پایان رسیده است. داور زمان تلف‌شده را محاسبه می‌کند.")
                homeGoals > awayGoals -> listOf(
                    "$home با نتیجه $homeGoals بر $awayGoals پیش افتاده است. تیم میهمان باید برای جبران تلاش کند.",
                    "بازی در اختیار $home است؛ $away به دنبال راهی برای رسیدن به دروازه می‌گردد.",
                    "تماشاگران تیم میزبان یک‌صدا تیمشان را تشویق می‌کنند."
                )
                awayGoals > homeGoals -> listOf(
                    "$away با نتیجه $awayGoals بر $home پیش است. میزبان برای تغییر نتیجه حمله می‌کند.",
                    "فشار $home بیشتر شده و $away سعی می‌کند بازی را کنترل کند.",
                    "چه مسابقه حساسی؛ اختلاف فقط در نتیجه روی تابلو دیده می‌شود."
                )
                else -> listOf(
                    "دو تیم با احتیاط بازی را دنبال می‌کنند؛ هنوز گلی در این مسابقه ثبت نشده یا نتیجه برابر است.",
                    "توپ در میانه میدان در گردش است و هر دو تیم به دنبال ساختن موقعیت هستند.",
                    "$home و $away برای به دست گرفتن کنترل مسابقه تلاش می‌کنند.",
                    "تماشاگران با شور و هیجان تیم‌هایشان را تشویق می‌کنند."
                )
            }
        } else {
            when {
                seconds < 3 -> listOf("And the referee gets us underway. Welcome to the match.")
                minute >= 90 -> listOf("We are into stoppage time. The referee will decide how much is added.")
                homeGoals > awayGoals -> listOf("$home lead $homeGoals to $awayGoals. The visitors need a response.")
                awayGoals > homeGoals -> listOf("$away are ahead $awayGoals to $homeGoals. The home side are pushing forward.")
                else -> listOf("Both teams are working hard to take control in midfield.", "The crowd is making plenty of noise as the game moves from end to end.")
            }
        }
        val line = lines.filterNot { recentLines.contains(it) }.randomOrNull() ?: lines.random()
        recentLines.addLast(line)
        if (recentLines.size > 5) recentLines.removeFirst()
        say(line)
        if (crowdEnabled && minute > 0 && seconds % 120 == 0) chant()
    }

    fun playByPlay(line: String) {
        if (line.isNotBlank()) say(line)
    }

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
