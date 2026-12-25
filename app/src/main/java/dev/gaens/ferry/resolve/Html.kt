package dev.gaens.ferry.resolve

/** The entities that show up in the attribute and text values Ferry reads from web pages. */
internal fun unescapeHtml(s: String) = s.replace("&quot;", "\"").replace("&#x27;", "'").replace("&#39;", "'")
    .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
