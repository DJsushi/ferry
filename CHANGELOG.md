# Changelog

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
