package dev.gaens.ferry.resolve.x

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.resolve.Answer
import dev.gaens.ferry.resolve.PageScripts
import dev.gaens.ferry.resolve.Seen

/** Reads the photos and videos of a post from what X's own page has loaded. */
object XPage {
    private val JSON = ObjectMapper()
    private val POST = Regex("""^https?://(?:www\.|m\.|mobile\.)?(?:x|twitter)\.com/(?:i/web|([^/?#]+))/status(?:es)?/(\d+)(?=[/?#]|$)""", RegexOption.IGNORE_CASE)

    /**
     * Looks into the stores in which the page keeps what it has loaded: the older page, which X shows to signed-in people, has
     * a Redux store, the newer one a Relay store. Both hang on the page's React components. It only reads.
     */
    private const val LOOK = """(() => {
  const id = "POST", key = e => Object.keys(e).find(k => k.startsWith("__reactFiber") || k.startsWith("__reactContainer"));
  const element = [...document.querySelectorAll("*")].find(key);
  let top = element && element[key(element)], redux, relay;
  while (top && top.return) top = top.return;
  const todo = top ? [(top.stateNode && top.stateNode.current) || top] : [];
  for (let n = 0; todo.length && !(redux && relay) && n < 30000; n++) {
    const part = todo.pop(), props = part.memoizedProps;
    if (props && typeof props === "object") {
      const environment = props.environment || (props.value && props.value.environment);
      if (props.store && props.store.getState) redux = redux || props.store;
      if (environment && environment.getStore) relay = relay || environment.getStore();
    }
    if (part.sibling) todo.push(part.sibling);
    if (part.child) todo.push(part.child);
  }
  const item = m => ({ id_str: m.id_str, type: m.type, media_url_https: m.media_url_https,
    original_info: m.original_info && { width: m.original_info.width, height: m.original_info.height },
    video_info: m.video_info && { duration_millis: m.video_info.duration_millis,
      variants: (m.video_info.variants || []).map(v => ({ bitrate: v.bitrate, content_type: v.content_type, url: v.url })) } });
  const old = () => {
    const all = redux.getState().entities, post = all.tweets.entities[id], error = (all.tweets.errors || {})[id];
    if (!post) return error && { code: error.errors && error.errors[0] && error.errors[0].code };
    const user = all.users.entities[post.user] || {};
    return { name: user.name, text: post.full_text || post.text, media: ((post.extended_entities || {}).media || []).map(item) };
  };
  const fresh = () => {
    const source = relay.getSource(), open = (v, deep) => !v || typeof v !== "object" ? v : Array.isArray(v) ? v.map(x => open(x, deep))
      : v.__ref ? (deep ? open(source.get(v.__ref), deep - 1) : null) : v.__refs ? v.__refs.map(r => r && deep ? open(source.get(r), deep - 1) : null)
      : Object.fromEntries(Object.entries(v).map(([k, x]) => [k, open(x, deep)]));
    const records = source.getRecordIDs().map(i => source.get(i)).filter(r => r);
    const post = records.find(r => r.rest_id === id && r.media_entities2 !== undefined);
    if (post) {
      const user = ((open(post.core, 4) || {}).user_results || {}).result || {}, text = (open(post.details, 1) || {}).full_text;
      return { name: (user.core || {}).name, text, media: (open(post.media_entities2, 3) || []).map(item) };
    }
    const without = records.find(r => r.rest_id === id && r.__typename === "TweetResults"), result = without && open(without.result, 1);
    return result && result.unavailable_reason && { reason: result.unavailable_reason };
  };
  let seen = null;
  for (const look of [redux && old, relay && fresh]) try { seen = seen || (look && look()) || null; } catch (e) { }
  return { path: location.pathname, there: !!seen, scripts: seen ? [JSON.stringify(seen)] : [] };
})()"""

    /** X's code for "not authorized to see this post". */
    private const val PROTECTED = 179
    private val POST_PATH = Regex("""^/(?:[^/]+|i/web)/status/(\d+)/?$""")
    private val SIZE = Regex("""/(\d+)x(\d+)/""")

    private val FILES = Regex("""^https://([a-z0-9-]+\.)+twimg\.com/""")

    /** Whether [url] is on one of X's file servers. */
    fun serves(url: String) = FILES.containsMatchIn(url)

    /** What to run on the page of [url], which must be one that [covers] accepts. The page loads the post by itself, some time after its source. */
    fun scripts(url: String) = LOOK.replace("POST", id(url)).let { PageScripts(it, it, settledMs = 14_000) }

    private fun id(url: String) = POST.find(url)!!.groupValues[2]

    /** True for a single post, the only links that Ferry reads with the account. */
    fun covers(url: String) = POST.containsMatchIn(url)

    /** The post's page, without what X's app adds at every share; [url] is one that [covers] accepts. */
    fun address(url: String): String {
        val (name, id) = POST.find(url)!!.destructured
        return "https://x.com/${name.ifEmpty { "i" }}/status/$id"
    }

    /** [agent] is the user agent that got the page; the files are asked for with the same one. */
    fun read(url: String, seen: Seen, agent: String): Answer {
        val data = seen.scripts.firstOrNull()?.let { runCatching { JSON.readTree(it) }.getOrNull() }
        return when {
            seen.status == 429 -> Answer.Trouble
            !seen.signedIn || seen.path.startsWith("/i/flow/login") || seen.path == "/login" -> Answer.SignedOut
            POST_PATH.find(seen.path)?.groupValues?.get(1) != id(url) || data == null -> Answer.Trouble
            data["media"] != null -> Answer.Post(lines(data, url, agent))
            data["code"]?.asInt() == PROTECTED || data.text("reason") == "Protected" -> Answer.CannotSee
            // A locked account may see the post's address too, so this is no harmless change of the page.
            else -> Answer.Trouble
        }
    }

    private fun lines(post: JsonNode, url: String, agent: String): String {
        val title = XPhotos.title(post.text("name").orEmpty(), post.text("text").orEmpty(), "x.com")
        val media = post["media"].toList()
        return media.mapIndexed { i, item ->
            val picture = item.text("media_url_https")
            val photo = item.text("type") == "photo"
            JSON.writeValueAsString(buildMap {
                put("_type", "video")
                put("id", item.text("id_str"))
                put("extractor", "twitter")
                put("extractor_key", "Twitter")
                put("webpage_url", url)
                put("title", title)
                put("uploader", post.text("name"))
                put("description", post.text("text"))
                if (media.size > 1) {
                    put("playlist_title", title)
                    put("playlist_index", i + 1)
                    put("n_entries", media.size)
                }
                put("duration", item.at("/video_info/duration_millis").takeIf { it.isNumber }?.let { it.asDouble() / 1000 })
                put("thumbnail", if (photo) "$picture?name=small" else picture)
                put("thumbnails", listOf(mapOf("url" to if (photo) "$picture?name=orig" else picture)))
                put("formats", if (photo) emptyList() else formats(item))
                put("http_headers", mapOf("User-Agent" to agent, "Referer" to "https://x.com/"))
            })
        }.joinToString("\n")
    }

    /** The whole files, worst first. The streams in the same sizes would need more requests. */
    private fun formats(item: JsonNode): List<Map<String, Any?>> = item.at("/video_info/variants")
        .filter { it.text("content_type") == "video/mp4" }.sortedBy { it["bitrate"]?.asInt() ?: 0 }
        .map {
            val url = it.text("url").orEmpty()
            val size = SIZE.find(url)?.destructured
            val kbps = (it["bitrate"]?.asInt() ?: 0) / 1000
            mapOf(
                "format_id" to if (kbps > 0) "http-$kbps" else "http", "url" to url, "ext" to "mp4", "protocol" to "https", "tbr" to kbps.takeIf { n -> n > 0 },
                "width" to (size?.component1()?.toInt() ?: item.at("/original_info/width").asInt()),
                "height" to (size?.component2()?.toInt() ?: item.at("/original_info/height").asInt()),
            )
        }

    private fun JsonNode.text(name: String) = get(name)?.takeUnless { it.isNull }?.asText()
}
