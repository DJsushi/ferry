package dev.gaens.ferry.resolve.x

/** Reads the photos and videos of a post from what X's own page has loaded. */
object XPage {
    private val POST = Regex("""^https?://(?:www\.|m\.|mobile\.)?(?:x|twitter)\.com/(?:i/web|([^/?#]+))/status(?:es)?/(\d+)(?=[/?#]|$)""", RegexOption.IGNORE_CASE)

    /** True for a single post, the only links that Ferry reads with the account. */
    fun covers(url: String) = POST.containsMatchIn(url)

    /** The post's page, without what X's app adds at every share; [url] is one that [covers] accepts. */
    fun address(url: String): String {
        val (name, id) = POST.find(url)!!.destructured
        return "https://x.com/${name.ifEmpty { "i" }}/status/$id"
    }
}
