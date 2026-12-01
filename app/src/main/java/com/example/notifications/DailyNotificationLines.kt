package com.example.notifications

import com.example.util.DateUtil
import java.util.Calendar
import java.util.TimeZone

/**
 * Provides a fresh, non-repeating daily reminder line for every day of the month (31 unique lines)
 * in both English and Bangla. Uses a UTC epoch-day index so consecutive calendar days always select
 * a different line, including across month and year boundaries.
 */
object DailyNotificationLines {

    val englishLines: List<String> = listOf(
        "Did you log today's spending? It takes just 3 seconds.",
        "A quick tea or bus fare adds up — drop today's coins in your jar.",
        "Small daily check-ins build big monthly savings. Log today's expenses!",
        "Before the day wraps up, capture what you spent today.",
        "Keep your logging streak alive — tap once to add today's spending.",
        "Every coin tracked gives you a clearer picture of your month.",
        "How did today's spending go? Take 3 seconds to jot it down.",
        "Don't let tiny cash expenses slip away — record them while fresh.",
        "Checking in! Log today's meals, rides, or snacks before bedtime.",
        "Your future self will thank you for tracking today's budget.",
        "Calm money habits start with one quick daily note.",
        "Spot where your money went today — add your entries now.",
        "Stay ahead of your monthly goal with a quick evening log.",
        "Fresh day, fresh jar — did you record everything you spent today?",
        "Half a minute now saves surprises at the end of the month.",
        "Tea, groceries, or transport fare? Drop today's numbers in.",
        "One quick tap keeps your safe-to-spend limit accurate for tomorrow.",
        "Good evening! Ready to close out today's expense jar?",
        "Consistency beats perfection — log even the smallest expense today.",
        "Keep your month-end forecast sharp by logging today's spending.",
        "A quick glance at your wallet — anything to add to today's list?",
        "End the day with clarity: record today's flexible spending.",
        "Track today so tomorrow's daily limit stays right on target.",
        "Small habits, peaceful finances. Take 3 seconds to log today.",
        "Before you unwind tonight, drop today's receipts into your jar.",
        "Every entry counts toward a smarter month-end surplus.",
        "Quick check-in: did any cash leave your pocket today?",
        "Wrap up today's budget in a few taps — your jar is waiting.",
        "Mindful spending begins with noticing today's choices.",
        "Keep the momentum going! Log today's expenses before midnight.",
        "Another day, another step toward calmer monthly control. Log now!"
    )

    val banglaLines: List<String> = listOf(
        "আজকের খরচ কি লিখেছেন? মাত্র ৩ সেকেন্ড লাগবে।",
        "চা বা ভাড়ার ছোট খরচও জমে বড় হয় — আজকের হিসাব লিখে রাখুন।",
        "প্রতিদিনের ছোট হিসাবই মাসের শেষে বড় সঞ্চয় গড়ে তোলে।",
        "দিন শেষ হওয়ার আগে আজকের খরচগুলো জারে যোগ করে নিন।",
        "আপনার ধারাবাহিকতা ধরে রাখুন — এক ট্যাপেই আজকের খরচ লিখুন।",
        "প্রতিটি টাকার হিসাব রাখলে পুরো মাসের ছবি পরিষ্কার থাকে।",
        "আজকের খরচ কেমন হলো? ৩ সেকেন্ডে টুকে রাখুন।",
        "খুচরা নগদ খরচ ভুলে যাওয়ার আগেই এখনই লিখে ফেলুন।",
        "শুভ সন্ধ্যা! ঘুমের আগে আজকের খাবার, যাতায়াত বা নাস্তার হিসাব দিন।",
        "আজকের হিসাব রাখলে মাসের শেষে নিজেকেই ধন্যবাদ দেবেন।",
        "সুন্দর আর্থিক অভ্যাস গড়ে ওঠে প্রতিদিনের ছোট একটি নোটে।",
        "আজ টাকা কোথায় গেল দেখে নিন — এখনই এন্ট্রি যোগ করুন।",
        "মাসিক লক্ষ্যের সাথে তাল মেলাতে সন্ধ্যার হিসাবটা সেরে ফেলুন।",
        "নতুন দিন, নতুন হিসাব — আজকের সব খরচ কি লেখা হয়েছে?",
        "এখন আধা মিনিট সময় দিলে মাসের শেষে দুশ্চিন্তা কমে যায়।",
        "চা, বাজার নাকি যাতায়াত ভাড়া? আজকের অঙ্কগুলো জারে রাখুন।",
        "একটি ছোট এন্ট্রি আগামীকালের নিরাপদ খরচের সীমা নিখুঁত রাখে।",
        "সন্ধ্যা হয়ে এলো! আজকের খরচের জারটা কি আপডেট করবেন?",
        "নিখুঁত না হলেও নিয়মিত হোন — আজকের ছোট খরচটাও লিখে রাখুন।",
        "মাস শেষের পূর্বাভাস ঠিক রাখতে আজকের খরচ যোগ করুন।",
        "মানিব্যাগে একবার চোখ বুলান — আজকের তালিকায় কিছু যোগ করার আছে?",
        "স্পষ্ট হিসাব নিয়ে দিন শেষ করুন: আজকের নমনীয় খরচ লিখে নিন।",
        "আজকের হিসাব রাখুন যেন আগামীকালের দৈনিক সীমা ঠিক থাকে।",
        "ছোট অভ্যাস, নিশ্চিন্ত মন। মাত্র ৩ সেকেন্ডে আজকের খরচ লিখুন।",
        "রাতে বিশ্রামের আগে আজকের সব খরচ জারে তুলে রাখুন।",
        "প্রতিটি এন্ট্রি মাসের শেষে উদ্বৃত্ত বাড়াতে সাহায্য করে।",
        "একটু মনে করিয়ে দিচ্ছি: আজ পকেট থেকে কোনো খরচ হয়েছে কি?",
        "কয়েক ট্যাপেই আজকের বাজেট গুছিয়ে নিন — আপনার জার অপেক্ষায়।",
        "সচেতন খরচের শুরু হয় প্রতিদিনের হিসাব খেয়াল রাখা থেকে।",
        "গতি ধরে রাখুন! রাত ১২টার আগেই আজকের খরচগুলো লিখে ফেলুন।",
        "আরও একটি দিন, মাসিক বাজেটে আরও সুন্দর নিয়ন্ত্রণ। এখনই লিখুন!"
    )

    fun lineForDate(dateInt: Int = DateUtil.todayInt(), isBangla: Boolean = false): String {
        val lines = if (isBangla) banglaLines else englishLines
        val d = DateUtil.fromDateInt(dateInt)
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(d.year, d.month - 1, d.day)
        }
        val epochDay = utcCal.timeInMillis / 86_400_000L
        val index = (((epochDay % lines.size) + lines.size) % lines.size).toInt()
        return lines[index]
    }
}
