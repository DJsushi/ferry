# Design

## Context

See proposal.md for the motivation. Ferry loads a post's embed page (`embed.reddit.com`), takes the first video from it and gives its DASH manifest to yt-dlp. If that page brings no video, a hidden WebView opens the post itself. The sheet, the job and the list already
handle posts with photos and videos mixed, from Instagram and X: `Listing.photo` makes a photo's item, `Photos.fetch` downloads it.

### What a Reddit post can hold

Looked up on 2026-12-29 in the embed pages of about 35 public posts, most of them from the test lists and issues of gallery-dl and yt-dlp. The page's `shreddit-screenview-data` names the post's `type` and `url`:

| Post | `type` | `url` | Where its media are in the page |
|---|---|---|---|
| Video | `video` | `v.redd.it/<id>` | `shreddit-player` |
| Picture | `image`, sometimes `link` | `i.redd.it/<id>.<ext>` | the address itself |
| GIF | `gif` | `i.redd.it/<id>.gif` or `v.redd.it/<id>` | the address itself |
| Gallery | `gallery` | `reddit.com/gallery/<post>` | `gallery-carousel`, all of it; pictures as `preview.redd.it/<title>-v0-<id>.<ext>`, GIFs as `i.redd.it/<id>.gif` |
| Text with media | `multi_media` | the post | pictures as in a gallery, videos as `shreddit-player` with `v.redd.it/link/<post>/asset/<id>/…` |
| Poll with media | `poll` | the post | as above |
| Crosspost | `crosspost` | what the first post holds | only the address |
| Picture elsewhere | `image` | its address | a copy on `external-preview.redd.it`, 640 wide |
| Other link | `link` | its address | nothing |
| Text | `text`, also `multi_media` | the post | nothing |
| Quarantined | none | none | nothing |

- Every picture tried loads from `i.redd.it/<id>.<ext>` in full and without a signature, also those of galleries and texts. So does the manifest of a video in a text, from `v.redd.it/<id>/DASHPlaylist.mpd`.
- `type` is not reliable: the same kind of post comes as `image` or `link`. The address and the page's elements are.
- Galleries hold up to 20 pictures and GIFs. Reddit announced videos in galleries in 2020; none was found, and no source says that they came. Pictures and videos mixed exist in texts.
- An item of a gallery that failed to upload is left out by the page. A deleted gallery has its address, but no carousel.
- Adult posts are in the page like others, behind a cover that only the browser draws.
- Checked before building, on the same day: a crossposted gallery (its address is `reddit.com/gallery/<first post>`), galleries of 20 and an adult one of 18 items, all complete in the page. Of 36 galleries, 12 had no pictures: they were deleted or removed by moderators, and the post's own page has none either. So an empty page is an answer.
- The post's own page in the hidden WebView has the same addresses inside `shreddit-post`, for a gallery of 20, a text with a picture and two videos, and a crossposted gallery, there with the pictures of the first post. It also has avatars from `preview.redd.it/snoovatar/…`, and it can be read half loaded.
- With a wrong community in its address the page has no content ("Not supported post"), but it links to the post under the right one.

## Goals / Non-Goals

**Goals:** one reading of the page that finds all media of a post, whatever its type is called.

**Non-Goals:** comments, albums on other sites, an account.

## Decisions

### One parser that goes by addresses, not by the type
In this order: the media in the carousel or the text, in the page's order; else what the post's address says. Each is known by its `<id>`, so a picture that the page shows in several sizes counts once, and the preview picture of a video, which has the video's id, does not count.
Only the post's own elements are read, not the whole page: it also holds icons.
*Alternative:* a reader for each type. More code, and the types have changed and are not reliable.
*Alternative:* Reddit's JSON or feeds. Both refuse visitors without an account.

### Originals from `i.redd.it`
The page's addresses are signed and at most 640 or so wide. The original has the same id. The page's copy serves as the thumbnail.

### GIFs count as photos
They are fetched as they are and stay GIFs. The sheet says "Photo", as there is no word of its own for them. Where Reddit made a video of a GIF, it is a video without sound, as today.
*Alternative:* convert them to MP4. It loses the GIF that the user saw.

### Videos keep their id
A video's item is known by its manifest's address, `https://v.redd.it/<id>/DASHPlaylist.mpd`. Those of texts get the same form, so that earlier downloads are found, and a video that is in two posts is one item. A photo's id is its address on `i.redd.it`.

### Several videos are read at the same time
Each needs a run of yt-dlp of its own for its qualities. One that cannot be read stays in the picker with guessed qualities, as the videos of a playlist do, and fails when it is downloaded. So one lost video does not hide the rest of the post.
A post with a single video that cannot be read fails at once, as today.

### Crossposts and links are followed once
If the address leads to another Reddit post, Ferry reads that one; if it leads to a site that Ferry names as supported, Ferry reads it like a shared link. A second step is never made, so two posts that link to each other cannot go round. The default and the row in the list are those of Reddit, as that is what was shared.

### Pictures elsewhere come from where they are
Reddit's copy in the page is only 640 wide. So Ferry asks for the original first, over HTTPS and only if the address ends like a picture (`.jpg`, `.jpeg`, `.png`, `.gif`, `.webp`), and takes the copy if that fails. `Photos.fetch` already turns away what is not a picture. That server then sees the phone's address, as it would if the user opened the post's link.
*Alternative:* only Reddit's copy. No other server, but small pictures.

### The WebView only when the embed page is no answer
Today it runs whenever there is no video, so a text post takes several seconds longer to be turned away. A page that names the post and holds nothing is an answer. The WebView is left for a page that failed or does not name the post. What it reads goes through the same parser.

### Links without a community
`redd.it/<id>`, `/gallery/<id>` and `/comments/<id>` do not name it, and the embed page needs it. Ferry loads the page with a made-up one, takes the right address from the link in it, and loads it again. That address is also the one the link is remembered under.
*Alternative:* follow the redirect of `redd.it`. It ends at `/comments/<id>`, still without the community.

### A Reddit link no longer counts as one item
With a default for saving, Ferry closed at once and left the reading to the job. A gallery would then be saved whole, or not at all. So Ferry looks first, as for X. The cost is a short wait for those who have such a default.

## Risks / Trade-offs

- [Reddit changes the page, as it does every few months] → The parser holds on to addresses, not to classes. Saved pages as fixtures show what broke. The automated daily tests that are planned should get a picture and a gallery.
- [Reddit closes the embed page to visitors, as it did with its JSON in 2026] → The WebView stays as the second way.
- [The WebView may see a text or a gallery cut, or other posts' media below it] → Task 1.2 looks at it; only the shared post's element is read, as today.
- [20 videos in one text would mean 20 runs of yt-dlp] → At most as many at once as the engine allows; not seen in any post.
