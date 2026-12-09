package com.example.data

data class QuoteItem(
    val category: String,
    val text: String,
    val author: String
)

object QuotesLibrary {
    val categories = listOf("All", "Design", "Motivation", "Success", "Minimal")

    val quotes: List<QuoteItem> = listOf(
        QuoteItem("Design", "Simplicity is about subtracting the obvious and adding the meaningful.", "John Maeda"),
        QuoteItem("Design", "Good design is as little design as possible.", "Dieter Rams"),
        QuoteItem("Design", "Typography is what language looks like.", "Ellen Lupton"),
        QuoteItem("Motivation", "Dream big, start small, act now.", "Robin Sharma"),
        QuoteItem("Motivation", "Create something today even if it sucks.", "PixelDF"),
        QuoteItem("Motivation", "Every great brand started with a blank canvas.", "PixelDF"),
        QuoteItem("Success", "Stay hungry. Stay foolish.", "Steve Jobs"),
        QuoteItem("Success", "Consistency turns small efforts into remarkable results.", "PixelDF"),
        QuoteItem("Minimal", "CREATE.\nINSPIRE.\nREPEAT.", "PixelDF"),
        QuoteItem("Minimal", "KEEP CALM\nAND\nDESIGN ON", "Studio Classic"),
        QuoteItem("Minimal", "LESS NOISE.\nMORE SIGNAL.", "PixelDF"),
        QuoteItem("Design", "Details are not the details. They make the design.", "Charles Eames")
    )
}
