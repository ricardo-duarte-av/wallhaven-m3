# Fram3 plan

Each milestone ends in a tagged release. A feature is done when it has tests, strings in `strings.xml`, a `ScreenshotTest` case and works without an account where the API allows.

## Coverage of the API

| Endpoint | Used for | Milestone |
|---|---|---|
| `GET /search` | Explore, search, filters, tags, uploaders | 1 |
| `GET /w/{id}` | Wallpaper details | 1 |
| `GET /settings` | Checking the API key | 1 |
| `GET /settings` | Using the account's own defaults and blacklists | 2 |
| `GET /collections`, `/collections/{user}`, `/collections/{user}/{id}` | Own and public collections | 2 |
| `GET /tag/{id}` | Not used: `/w/{id}` has the same tag details | |

The API is read-only. Uploading, adding favorites on the site and editing collections are not possible, so favorites are kept on the device (milestone 3).

## Milestone 1: browse and apply (0.1)

1. Project, theme, adaptive navigation (bottom bar or rail)
2. API client with the 45-a-minute limit, typed errors, paging
3. Explore, search and the filter sheet
4. Details: set as wallpaper, download, share, open in browser, tags, uploader
5. API key entry, checked before saving and encrypted on the device; "account needed" message for NSFW
6. Explore feeds as tabs, uploader profiles, and images that move between screens
7. CI: tests, lint, debug and release APKs on every push; screenshots on tags

## Milestone 2: account and viewer (0.2)

1. ~~Own collections, including private ones, and any user's public collections~~ (done)
2. ~~Offer the Wallhaven account's own filters as the app's defaults~~ (done)
3. ~~Tag page with aliases~~ (done; `/w/{id}` includes them, so `/tag/{id}` is not needed)
4. ~~Full-screen viewer with zoom and swipe between results~~ (done)
5. ~~More search help: exclude tags, file type, exact resolutions, more ratios~~ (done)

## Milestone 3: on this device (0.3)

1. ~~Favorites, with export and import~~ (done). Local collections are put off: favorites and Wallhaven collections cover most of it.
2. ~~Recent and saved searches~~ (done)
3. ~~View history that can be cleared or turned off~~ (done)
4. ~~Similar wallpapers, found through shared tags~~ (done)
5. ~~Offline copy of the last results~~ (done)

## Milestone 4: automatic wallpapers and other features (0.4)

1. ~~Automatic wallpapers on a schedule from Explore, a saved search, a collection or favorites (WorkManager), with Wi-Fi, charging and shape conditions~~ (done)
2. ~~Crop and position preview before applying~~ (done)
3. ~~Opening `wallhaven.cc/w/...` links in the app, or sharing them to it~~ (done; also `w.wallhaven.cc/full/...` and `th.wallhaven.cc/...`, handled by `LinkActivity` in a task of its own so back returns to the calling app; Explore shows a dismissible banner when only some of the addresses are chosen in Android's settings)
4. ~~Settings: grid size, data saver, cache size, hiding NSFW in recents~~ (done)

Maybe later: Quick Settings tile for "next wallpaper", home screen widget, local collections.

## Milestone 5: polish (0.5)

1. Visual tweaks across the app, theme setting. Done: headers that hide while scrolling, filled chips
   without check marks, whole wallpapers on the details page with their colors and an endless gallery of
   similar ones, settings on pages of their own, theme, pure black and Fram3's own palette,
   and an open wallpaper's colors on the screens about it, worked out while its thumbnail is in the list
2. ~~Accessibility: descriptions for screen readers, room for large text, and Google's checks on every
   screen in CI~~ (done)
3. ~~Portuguese, and texts ready for Google Play to translate into other languages~~ (done)

Maybe later: a baseline profile. The app already starts fast enough without one.

## Milestone 6: subscriptions (0.6)

Built, to be tried on a phone:

1. ~~Subscribe to uploaders, tags, public collections and saved searches, on this device~~
2. ~~A page with what is new in all of them, and how much each one has~~
3. ~~Notifications, off until turned on: one for everything, without pictures~~
4. ~~Export and import, in the favorites file~~
5. ~~A language setting inside the app~~

Wallhaven's API has no subscriptions, so those on the website can't be read. The app compares the start of
each list with the wallpapers it has seen there. For a collection that relies on the last one added being
listed first, which is how it looks but isn't documented.

## Milestone 7: Play Store (1.0)

1. ~~Privacy policy, store text and pictures, and answers for the data safety and rating forms~~ (written, see [PLAY.md](PLAY.md))
2. ~~What Google asks of apps with user uploads: reporting, blocking users, a question about age before the first API key, two steps before Sketchy shows~~ (done)
3. Internal test track, then production

**NSFW on Play:** the Play build keeps NSFW, declared in the content rating. It stays off until the user adds a key, which asks for their age, and turns it on. The app itself isn't limited to adults. Google also restricts sexual content separately from the age rating, so a rejection is possible; the GitHub releases don't depend on Play.

**Blocking:** search results don't name uploaders and can't leave them out, so the app looks up a blocked uploader's three newest and three most popular pages, remembers the IDs, and leaves them out of every list. It looks for new ones at most every six hours. A wallpaper it missed is recognized when opened. Favorites and the user's own collections keep everything.

**Age:** asked only before the first API key. Without one, Wallhaven never sends NSFW, but it does send Sketchy (about 124,500 wallpapers on 2026-12-27). Decided: Sketchy needs neither a key nor an age, only the confirmation, as it has no nudity.

**Reporting:** the API has nothing for it, so reports are emails to the addresses on Wallhaven's contact page.

**Website:** stays at `/wallhaven-m3/`.

## API behavior that the documentation doesn't mention

Checked on 2026-12-26.

- `sorting=hot` works.
- `ratios` also accepts `portrait` and `landscape`, but ignores them next to an exact ratio. Ratios the website doesn't offer, such as `9x20`, work.
- `atleast` makes it ignore `resolutions`.
- `id:{tag}` finds nothing together with other words or exclusions, though `type:` works. `-id:{tag}` is ignored, so exclusions go by name.
- `-@user` means the same as `@user`, so uploaders can't be left out. Search results don't name the uploader either.
- The key alone doesn't change a search that says its `purity` and `categories`. Whether it applies the account's tag blacklist is unknown, so the app does.
- `-pine tree` leaves out only "pine"; `-"pine tree"` leaves out the whole tag. Two `type:` filters together find nothing.
- `/settings` answers 404 to an unknown key; `/search` answers 401.
- Without a key, NSFW is silently dropped from searches. There is no error, so the app has to explain it.
- `meta.per_page` is a number for guests and a string with a key.
- `q=like:{id}` gets a Cloudflare browser check (403), with or without a key. That is why "similar" uses tags instead.
- Every word and tag in `q` must match; there is no "or". Pairs of a wallpaper's newest tags (highest ID) find closer matches than pairs of its first tags.
- `/collections` needs a key (404 without one) and doesn't name its owner, and neither does `/settings`. Listing a collection's wallpapers needs that name, so the app asks for it with the key. `/collections/{user}` is 404 only for a user that doesn't exist, which confirms the name.
- `/collections/{user}/{id}` with another user's name answers 200 with an empty list, and with an unknown ID it seems to list that user's first collection.
- Lists and details are sent as `no-cache, private` without an ETag, so they can't be revalidated cheaply. Images may be kept for 30 days.
- Collections aren't listed by upload date but, it seems, by when each wallpaper was added, the last one first. `sorting` and `order` have no effect on them.
