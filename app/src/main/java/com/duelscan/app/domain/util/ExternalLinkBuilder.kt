package com.duelscan.app.domain.util

import java.net.URLEncoder

object ExternalLinkBuilder {
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun google(q: String, extra: String) =
        "https://www.google.com/search?q=" + enc("$q $extra".trim().replace(Regex("\\s+"), " "))

    fun googlePrice(name: String, code: String, rarity: String, extra: String = "") =
        google("$name $code $rarity cardmarket price", extra)

    fun googleDirect(name: String, code: String, extra: String = ""): String {
        val codePart = if (code.isBlank()) "" else " \"$code\""
        return google("site:cardmarket.com/en/YuGiOh \"$name\"$codePart", extra)
    }

    fun cardmarket(name: String, code: String) =
        "https://www.cardmarket.com/en/YuGiOh/Products/Search?searchString=" + enc(code.ifBlank { name })

    fun ebaySold(name: String, code: String) =
        "https://www.ebay.com/sch/i.html?_nkw=" + enc("$name $code".trim()) + "&LH_Sold=1&LH_Complete=1"
}
