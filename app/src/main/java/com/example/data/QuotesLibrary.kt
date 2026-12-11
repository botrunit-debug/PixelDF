package com.example.data

data class QuoteItem(
    val category: String,
    val text: String,
    val author: String
)

object QuotesLibrary {
    val categories = listOf("All", "Bangla", "Design", "Motivation", "Success", "Friendship", "Minimal")

    val quotes: List<QuoteItem> = listOf(
        QuoteItem("Bangla", "স্বপ্ন সেটা নয় যা তুমি ঘুমিয়ে দেখো, স্বপ্ন হলো সেটাই যা তোমায় ঘুমাতে দেয় না।", "এ.পি.জে. আব্দুল কালাম"),
        QuoteItem("Bangla", "নিজেকে কখনো ছোট ভাববে না, প্রতিটি মানুষের ভেতরেই অসীম শক্তি লুকিয়ে আছে।", "কাজী নজরুল ইসলাম"),
        QuoteItem("Bangla", "যে নিজেকে জয় করতে পারে, সে পৃথিবীর সবকিছুই জয় করতে পারে।", "বাংলা অনুপ্রেরণা"),
        QuoteItem("Bangla", "ধৈর্য ও পরিশ্রম একসাথে থাকলে অসম্ভব বলে কিছুই থাকে না।", "PixelDF বাংলা"),
        QuoteItem("Bangla", "ভালো কাজের শুরু আজ থেকেই হোক, আগামীকালের অপেক্ষায় থেকো না।", "রবীন্দ্র ভাবনা"),
        QuoteItem("Bangla", "সৃজনশীলতা হলো মনের ভাষাকে সুন্দর রূপে প্রকাশ করার শিল্প।", "PixelDF বাংলা"),
        QuoteItem("Design", "Simplicity is about subtracting the obvious and adding the meaningful.", "John Maeda"),
        QuoteItem("Design", "Good design is as little design as possible.", "Dieter Rams"),
        QuoteItem("Design", "Typography is what language looks like.", "Ellen Lupton"),
        QuoteItem("Design", "Details are not the details. They make the design.", "Charles Eames"),
        QuoteItem("Design", "Design creates culture. Culture shapes values.", "Robert L. Peters"),
        QuoteItem("Motivation", "Dream big, start small, act now.", "Robin Sharma"),
        QuoteItem("Motivation", "Create something today even if it sucks.", "PixelDF"),
        QuoteItem("Motivation", "Every great brand started with a blank canvas.", "PixelDF"),
        QuoteItem("Motivation", "Do it with passion or not at all.", "Rosa Nouchette"),
        QuoteItem("Success", "Stay hungry. Stay foolish.", "Steve Jobs"),
        QuoteItem("Success", "Consistency turns small efforts into remarkable results.", "PixelDF"),
        QuoteItem("Success", "Success is not final, failure is not fatal.", "Winston Churchill"),
        QuoteItem("Friendship", "True friendship multiplies the good in life.", "Baltasar Gracian"),
        QuoteItem("Friendship", "Good friends are like stars — you don't always see them, yet they're always there.", "PixelDF"),
        QuoteItem("Minimal", "CREATE.\nINSPIRE.\nREPEAT.", "PixelDF"),
        QuoteItem("Minimal", "KEEP CALM\nAND\nDESIGN ON", "Studio Classic"),
        QuoteItem("Minimal", "LESS NOISE.\nMORE SIGNAL.", "PixelDF"),
        QuoteItem("Minimal", "THINK\nCREATE\nINSPIRE", "PixelDF")
    )
}
