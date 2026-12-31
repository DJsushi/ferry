# Changelog

## [0.2.6](https://github.com/DJsushi/ferry/compare/v0.2.5...v0.2.6) (2026-12-31)


### Features

* long lists and the settings also spring back at their end ([cd7e5a6](https://github.com/DJsushi/ferry/commit/cd7e5a6f585889cc69126ca1026575768e377bf3))

## [0.2.5](https://github.com/DJsushi/ferry/compare/v0.2.4...v0.2.5) (2026-12-31)


### Features

* photos and videos open in Ferry, and songs play in a small panel ([5942fc2](https://github.com/DJsushi/ferry/commit/5942fc2e23289dcc53d3e0d9f3b9104a28240bda))

## [0.2.4](https://github.com/DJsushi/ferry/compare/v0.2.3...v0.2.4) (2026-12-31)


### Features

* "Download all again" on the page of a share gets all its missing files back at once, each in its old place, type and quality ([c448962](https://github.com/DJsushi/ferry/commit/c44896212b122fcd1c67f0b7d3ad985acff947e6))
* a missing file on the page of a share is downloaded again right away, without choosing it in the sheet again ([5a67ed5](https://github.com/DJsushi/ferry/commit/5a67ed50b64fec86d0adbe2757d6442e367a7eb4))
* a tap on a share whose files are all gone opens its page, where all of them can be downloaded again ([8031a19](https://github.com/DJsushi/ferry/commit/8031a19037246ad5f814cf0e71f52906404197ab))
* Ferry asks before a shorter period or less space deletes sent files ([3d940bb](https://github.com/DJsushi/ferry/commit/3d940bb540ac16cca3d26fa4635c7c3e88b92d13))
* files that were only sent can be saved to the gallery or the music, without downloading them again ([4181484](https://github.com/DJsushi/ferry/commit/4181484e7da7376098ba73bffd8fc63ff11e6232))
* Instagram stories, after signing in: all parts of a story, with the shared one picked ([c6c0162](https://github.com/DJsushi/ferry/commit/c6c0162964e26b8c8b4b3a577dc1126326782032))
* rows say "Cleaned up" for files that Ferry deleted by itself and "File missing" for others, and the search can filter by both ([1a31e00](https://github.com/DJsushi/ferry/commit/1a31e009e3f3917eab1c60977e84eab6827d795e))


### Bug Fixes

* a download whose retry was cancelled keeps "Retry" when another one of the same retry is no longer available ([1eb350a](https://github.com/DJsushi/ferry/commit/1eb350af5f6fb680daf43d2c447b2740c5b23f8a))

## [0.2.3](https://github.com/DJsushi/ferry/compare/v0.2.2...v0.2.3) (2026-12-30)


### Features

* photos and videos of YouTube posts ([9c08288](https://github.com/DJsushi/ferry/commit/9c08288c6c55390e4a01c9ccd10cb8df44a0c088))
* the search has one chip each for app, type, sent or saved, and state, with a menu to tick several and the number of files behind each ([a9d8053](https://github.com/DJsushi/ferry/commit/a9d8053ed9c0b52809e46faf29807a38f66a2075))


### Bug Fixes

* a search menu opens below its chip on old Android versions too, and "Clear all" fits its row with large text ([9a015f9](https://github.com/DJsushi/ferry/commit/9a015f97bcdad00cd27743766fab6829e07fd875))
* the choices of a search menu stay in their places with the first tick, and their numbers line up ([ef21172](https://github.com/DJsushi/ferry/commit/ef21172476cb0ff8c6fb99cdf46376d5e8a34805))

## [0.2.2](https://github.com/DJsushi/ferry/compare/v0.2.1...v0.2.2) (2026-12-29)


### Features

* photos, GIFs, galleries and mixed posts from Reddit ([6549e6a](https://github.com/DJsushi/ferry/commit/6549e6a5c77f5aaa554132a7aae1720836021e44))


### Bug Fixes

* recognise Reddit videos every time, not only most of the time ([bdf206f](https://github.com/DJsushi/ferry/commit/bdf206f575e202dcf8c5e8649e5aabb06823b90c))

## [0.2.1](https://github.com/DJsushi/ferry/compare/v0.2.0...v0.2.1) (2026-12-28)


### Features

* a button and a tap on "Recent" lead back to the top of a long list ([77fa0af](https://github.com/DJsushi/ferry/commit/77fa0af280363735029bb757207732019cfd63c2))
* scrolling quickly by date runs smoothly, with rows left out while the finger is too fast ([001d3dc](https://github.com/DJsushi/ferry/commit/001d3dcf9014484af647ce0f765548da6285b4e3))
* the list springs a little when it arrives at its top ([e0e8511](https://github.com/DJsushi/ferry/commit/e0e8511597b6068c14028fdc1a47573216a00f93))


### Performance Improvements

* Android compiles the code for the list ahead of time ([7f69c03](https://github.com/DJsushi/ferry/commit/7f69c03bad2e338b1604530e534e0619ff3f894c))
* pictures that only fly past while scrolling by date are no longer loaded ([e952840](https://github.com/DJsushi/ferry/commit/e952840e197c149c6258770d2fe0c557b1905a22))

## [0.2.0](https://github.com/DJsushi/ferry/compare/v0.1.2...v0.2.0) (2026-12-28)


### ⚠ BREAKING CHANGES

* At most 100 items of a link can be downloaded at a time. Until now it was up to 300.

### Features

* divide the list of downloads by day and month ([461bf25](https://github.com/DJsushi/ferry/commit/461bf25278a5c58d0e5c58fb89b405872bff1306))
* download at most 100 items at a time, with "Pick next 100" for long playlists ([ef4656f](https://github.com/DJsushi/ferry/commit/ef4656f2467780e3d2cd06df36cd47cabe200aad))
* keep downloads in the list when their file is gone, and download them again with one tap ([2de9a11](https://github.com/DJsushi/ferry/commit/2de9a110ce7a503350a6eeb16adc62afb457f27d))
* keep the place in the list after a visit to the settings ([8799f20](https://github.com/DJsushi/ferry/commit/8799f20be1f0b8699b93387b2cd74230f5cb6cfd))
* list downloads that failed with the reason and a button to try them again ([114d53a](https://github.com/DJsushi/ferry/commit/114d53ad87b8fb0269bfda00afc8693aeaf4de4b))
* mark what a search found, and say how much it was ([2b26cdb](https://github.com/DJsushi/ferry/commit/2b26cdb018a34089c5142206494523ed85e9cab1))
* narrow a search in the list down with filters ([457255f](https://github.com/DJsushi/ferry/commit/457255ff5f08d7e5af37dddd6bf2b0b154891b6f))
* offer "No limit" for sent files, and show how much space they take ([d123ce5](https://github.com/DJsushi/ferry/commit/d123ce55c8e780f6225489975ee15fc12bef7128))
* offer whole playlists from Spotify, YouTube and SoundCloud, up to 10,000 items ([ff26b86](https://github.com/DJsushi/ferry/commit/ff26b86797c80533075b0e8c996bb670cdd22c65))
* open the page of a share when its notification is tapped ([b0d14ef](https://github.com/DJsushi/ferry/commit/b0d14ef7bc92aea01854ad9d2f4ee4db36260ce8))
* put the search in the right corner, and the help in the settings ([5c75200](https://github.com/DJsushi/ferry/commit/5c75200998f960c36ec3606d8fd1b3013c42d9d0))
* put the time of each row level with its button ([b1578f9](https://github.com/DJsushi/ferry/commit/b1578f93878f41d5591f5b956883ae598ee0a61e))
* remember which quality was chosen when a video has only a lower one ([9d5e330](https://github.com/DJsushi/ferry/commit/9d5e3302c8a2d509437325a8bad2931055d3c363))
* say "Deleted" in place of "File deleted" in the list ([ff1c6ab](https://github.com/DJsushi/ferry/commit/ff1c6ab6625397a64c4c72c7fcc03562a60cef48))
* say at the handle for scrolling by date how to make bigger steps ([39e578f](https://github.com/DJsushi/ferry/commit/39e578f298abe830bdb970767825fa62d68e20aa))
* say how many files a group has only on its picture, unless some are deleted ([ccbf192](https://github.com/DJsushi/ferry/commit/ccbf192a6a78216f68bf4e93addeef09b750bdeb))
* say how much of a long playlist is loaded, also during a search ([6a4752f](https://github.com/DJsushi/ferry/commit/6a4752f1ef55ea13008a057609d2bf925c95e5ff))
* say when YouTube refuses downloads for now, instead of calling the content private ([d9b89cf](https://github.com/DJsushi/ferry/commit/d9b89cf33f937cea17565872200334a2a3c13364))
* scroll a long list by date with a handle at its edge ([202fb51](https://github.com/DJsushi/ferry/commit/202fb517faa6385d5df54e63977ec598c13c3d42))
* search the files of one share on its page ([f0c3ddc](https://github.com/DJsushi/ferry/commit/f0c3ddc20c543bbd070570bfac35957ca004fc60))
* search the list of downloads by title, post, artist and site ([3923839](https://github.com/DJsushi/ferry/commit/3923839594e3bcc8838533db43fedf1b7290f886))
* show how Ferry works when it is opened for the first time ([9eec01b](https://github.com/DJsushi/ferry/commit/9eec01b823870efa8887f0a69a16a7201e152034))
* show on a share's page when it was last used and first downloaded ([7f3f796](https://github.com/DJsushi/ferry/commit/7f3f7962a37e16f439127b3161f9ace7733e5499))
* show on each row when it was last used ([80f80db](https://github.com/DJsushi/ferry/commit/80f80db4383e2de766832df45f0f2bfebe0c69ec))
* show one short time or date on each row in the list ([8f97362](https://github.com/DJsushi/ferry/commit/8f973625e86afb7996f61ee823442f07722b4ff5))
* show running downloads in the list, with a page of their items that can be cancelled one by one ([c23e654](https://github.com/DJsushi/ferry/commit/c23e6544796558ae2815aa1a7e1a6c878e400aab))
* show the site's logo on the picture, and type, quality and format of each row at a glance ([d766885](https://github.com/DJsushi/ferry/commit/d7668852c99bfa6557c1bb148167d2fb2159b9f2))
* stay at the same spot when switching between groups and files ([9906431](https://github.com/DJsushi/ferry/commit/990643165c98ab8b6007c7b1bfe930185bdbd0cf))
* swipe sideways to change between groups and files ([7a446e4](https://github.com/DJsushi/ferry/commit/7a446e41614c806892a4ec11710408788f64fdee))
* wait for the connection when it drops during a download, and ask YouTube for nothing more after five refusals ([b7bb2a0](https://github.com/DJsushi/ferry/commit/b7bb2a0c7732821d396f50c73ca3e04359dcd79b))


### Bug Fixes

* do not download a song again that Spotify lists twice ([3d753b4](https://github.com/DJsushi/ferry/commit/3d753b456a7ba0bbfdbb9a64ce9957274416ceee))
* fade the whole logo of a deleted file ([59a7d73](https://github.com/DJsushi/ferry/commit/59a7d732569c544a896c52d9a37bb8d80d3bce7a))
* line up the times of rows with and without a button ([4aec22d](https://github.com/DJsushi/ferry/commit/4aec22d7a884ffbb9fe70c6439f5926bd75a72a5))
* say "Nothing downloaded yet" in the empty list, as entries no longer end by themselves ([8dcc489](https://github.com/DJsushi/ferry/commit/8dcc489b9752a97c83084eabd93208ee93100f97))
* say how many files a group has only on its picture, also when some are deleted ([038f92f](https://github.com/DJsushi/ferry/commit/038f92fcfc4a428591355e7763e9b22298ed5b19))


### Performance Improvements

* prepare both lists beside the drawing, so that a swipe does not jerk with thousands of rows ([11ede66](https://github.com/DJsushi/ferry/commit/11ede6612acde4248fd05e5f1163ece118106a0c))
* read downloads, titles and searches of a long playlist once instead of again and again ([9c8d8ad](https://github.com/DJsushi/ferry/commit/9c8d8ad2710babd206a2463106eed0c7a656c211))

## [0.1.2](https://github.com/DJsushi/ferry/compare/v0.1.1...v0.1.2) (2026-12-27)


### Features

* download the songs of Spotify lists and name those that are missing ([187ebfe](https://github.com/DJsushi/ferry/commit/187ebfe79c2b09652c58b73b771dae3ca5fffffb))
* list all items on a screen of its own, with search and "Pick all" ([8ae514e](https://github.com/DJsushi/ferry/commit/8ae514e1f8384409d731bfe5a05b9bd8bbd64a9f))
* list the supported apps with their icons on the help screen ([4d98d48](https://github.com/DJsushi/ferry/commit/4d98d48075bb2df9e189a4303a01777fa44acc38))
* pick many items at once by dragging over the list after a long press ([54d6648](https://github.com/DJsushi/ferry/commit/54d66486efc3b401a4bb834e993ea91523860205))
* read the songs of Spotify albums, playlists and artists ([4637742](https://github.com/DJsushi/ferry/commit/4637742b9f34c32318822191334f7137a60ba202))
* say on the help screen which Spotify links work ([88249e1](https://github.com/DJsushi/ferry/commit/88249e1a97433f2a60074d79a0172dee78aea4fc))
* show the title above the items, with "Pick all" and "Show all" right below it ([743063d](https://github.com/DJsushi/ferry/commit/743063dfb463f1d323f2f9dbf37357f332200315))


### Bug Fixes

* ask Spotify and YouTube Music once more when no answer comes, and say so when that fails too ([6c5a64a](https://github.com/DJsushi/ferry/commit/6c5a64a90d6db2a63f84e65689dcefb905261817))
* keep the progress bar of several items from jumping back ([0b43ff2](https://github.com/DJsushi/ferry/commit/0b43ff2f0a40cb8497115715381e36ab7dc5a2be))

## [0.1.1](https://github.com/DJsushi/ferry/compare/v0.1.0...v0.1.1) (2026-12-27)


### Features

* read X posts that need a login with your own account ([eba5f08](https://github.com/DJsushi/ferry/commit/eba5f08acead2d81a949aeb5f5660553c216eed2))


### Bug Fixes

* recognize an X post that was shared before ([1415c4f](https://github.com/DJsushi/ferry/commit/1415c4f8f1b88d632b6098408dc8b93982fb01b1))

## [0.1.0](https://github.com/DJsushi/ferry/compare/v0.0.2...v0.1.0) (2026-12-27)


### ⚠ BREAKING CHANGES

* links to other sites that yt-dlp happens to read, such as Twitch or Bluesky, no longer work.

### Features

* download Instagram posts and reels that need a login, with your own account ([b80c9f5](https://github.com/DJsushi/ferry/commit/b80c9f59e80cf7f9fc07debd5d1320d06b9e8ccc))
* read links and start downloads much faster ([f295c27](https://github.com/DJsushi/ferry/commit/f295c273e3e1e5e8f6cf8cb54904514e6432df20))
* save each item of a post or playlist as soon as it is downloaded, and keep the finished ones after a cancel ([c787f00](https://github.com/DJsushi/ferry/commit/c787f00b23a55237bf2776465b2823e171e5aafd))
* say at once when a site isn't supported, and only read the sites Ferry names ([ea0bfb1](https://github.com/DJsushi/ferry/commit/ea0bfb16a6b7452a3520e0c0b1d9ec4acc12e8b9))
* say how many items were saved when a save is cancelled ([b7ed93a](https://github.com/DJsushi/ferry/commit/b7ed93a1e9d138c85872d9863bdc696df4adf880))
* support Facebook videos and reels, without the view counts in their titles ([16a2144](https://github.com/DJsushi/ferry/commit/16a2144b9d5f6fdfe6e3c26c79b150b40f764925))
* support SoundCloud tracks and sets, and say when only a preview is available ([c3f3ced](https://github.com/DJsushi/ferry/commit/c3f3ced110e81644d09181f73f8d5188d907a467))
* support TikTok videos, and pick from a TikTok profile that has a default ([a4c3ee3](https://github.com/DJsushi/ferry/commit/a4c3ee317b386bc877694bd1df129a8d4af5734d))


### Bug Fixes

* name X posts that mix photos and videos by their text, not "3 items" ([66457fd](https://github.com/DJsushi/ferry/commit/66457fd327648353b19aa615faace767303812a2))
* offer a Facebook video as a video also when Facebook doesn't tell its size ([74b00ee](https://github.com/DJsushi/ferry/commit/74b00ee7fcf6ffdf2231ab193091f69c6608b73c))
* open an Instagram post at once when it is shared again ([ab4c400](https://github.com/DJsushi/ferry/commit/ab4c4004e1559498efa9f98f7ad0dff6f381c265))
* read SoundCloud links in less than half the time ([c785886](https://github.com/DJsushi/ferry/commit/c785886f425ffdf84559ae1f4f4868f17a7e9ef2))


### Miscellaneous Chores

* release 0.0.3 ([992f16d](https://github.com/DJsushi/ferry/commit/992f16d2ba80c974b75cf56057890cacd9f03421))
* release 0.1.0 ([93aee6a](https://github.com/DJsushi/ferry/commit/93aee6a56515d4380b3950ee4a6b6db2cb604c4a))

## [0.0.2](https://github.com/DJsushi/ferry/compare/v0.0.1...v0.0.2) (2026-12-26)


### Features

* add a quick settings tile that pastes a copied link over any app ([9240e89](https://github.com/DJsushi/ferry/commit/9240e894df2399c42d4234b61177266427bc3533))
* deselect several downloads by holding a selected one and dragging ([47e89b0](https://github.com/DJsushi/ferry/commit/47e89b0c6f660f41ea7f248baa360c1e02a03102))
* paste a copied link into Ferry, for apps that can't share it ([21b2f99](https://github.com/DJsushi/ferry/commit/21b2f992f0b622c094d11bceac1a9ace5f3aa282))
* scroll the list while dragging near its edges ([158b10b](https://github.com/DJsushi/ferry/commit/158b10b28e2c7ab4877e66cfe8ef5b63cbe22991))
* select several downloads by holding one and dragging over the others ([5e52f2c](https://github.com/DJsushi/ferry/commit/5e52f2cd29fcec9098b6053cfbd3e5058755355c))
* select whole groups in the list to send or remove them together ([ec6b445](https://github.com/DJsushi/ferry/commit/ec6b445494334a752ab01690e695f6ba25c8f8c3))


### Miscellaneous Chores

* release 0.0.2 ([5a12f99](https://github.com/DJsushi/ferry/commit/5a12f99408200b9862994b87b4ffcd91acf98fb4))

## 0.0.1 (2026-12-25)


### Features

* first public release ([a69c01d](https://github.com/DJsushi/ferry/commit/a69c01da3f62e80bcaddbea9d36e21ac95abf8f2))
