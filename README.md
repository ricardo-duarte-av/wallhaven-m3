# Fram3

An unofficial Android client for [wallhaven.cc](https://wallhaven.cc), written in Kotlin with Jetpack Compose and Material 3 Expressive. It has a [website](https://ricardo-duarte-av.github.io/wallhaven-m3/) with a [privacy policy](https://ricardo-duarte-av.github.io/wallhaven-m3/privacy/) and [support](https://ricardo-duarte-av.github.io/wallhaven-m3/support/).

## Download

- Latest build: <!-- build:start -->[build-70](https://github.com/ricardo-duarte-av/wallhaven-m3/releases/tag/build-70)<!-- build:end -->
- Latest release: <!-- release:start -->[v0.8.4](https://github.com/ricardo-duarte-av/wallhaven-m3/releases/tag/v0.8.4)<!-- release:end -->

**Coming from 0.6.0 or earlier?** The app ID changed, so newer versions install as a separate app. Export your favorites in the old one, import them in the new one, then uninstall the old one. Subscriptions are included.

Requires Android 10 or later. Every push publishes a debug and a release APK; pick the release one unless you are testing.

## Features

- Hot, Latest, Top and Random feeds, with a period from the last day to the last year for Top
- The last results of each feed stay available without a connection
- Search by keyword, tag or uploader, sorted seven ways, with filters for shape, minimum or exact resolution, file type and color, and tags to leave out
- Recent searches, and saved ones that keep their filters
- Lists that fill the screen: the header and its filters hide while you scroll down
- Content and category filters above every list, with defaults you choose or copy from your Wallhaven account, blacklisted tags included
- Full-screen viewer: swipe through the results, zoom in to every pixel, rotate, and save the wallpaper
- The whole wallpaper in sight on its details page, next to the details on tablets
- The main colors of each wallpaper: tap one to find others with it
- An endless gallery of similar wallpapers below each one, found through its tags
- Automatic wallpapers: a new one every hour to every week, from your favorites, Explore, a saved search or a collection
- Set a wallpaper on the home screen, lock screen or both, after moving, zooming and rotating it to fit your screen
- Download or share the original file
- Open Wallhaven links in the app, including links to full images and thumbnails, or share them to it from your browser; going back returns to the app the link was in, and Explore points out any kinds of link that Android still sends to the browser
- Favorites kept on your device and marked with a heart in every list, no account needed, with export to and import from a file, subscriptions included
- A history of the wallpapers you opened, which you can clear or turn off
- Your Wallhaven collections, private ones included, and other people's public ones
- Uploader profiles, and tag pages with each tag's other names
- Three thumbnail sizes, a data saver for mobile data, and a limit on the space that saved images take up
- Block uploaders, hide single wallpapers, and report either to Wallhaven in an email that the app writes for you
- SFW only at first: Sketchy wallpapers ask for confirmation the first time, and an API key, which NSFW needs, asks for your date of birth, which isn't kept
- NSFW wallpapers can be hidden from the list of recent apps
- Subscriptions to uploaders, tags, public collections and saved searches, kept on your device: their new wallpapers together in one list, with a notification if you want one
- Light or dark, as your phone or as you choose, with pure black for OLED screens
- Your phone's colors or Fram3's own, on phones and tablets
- An open wallpaper gives its colors to the screens about it, unless you turn that off
- In English and Portuguese, as your phone or as you choose
- Works with screen readers and large text: wallpapers are described by their tags, colors by name

No account is needed, except for NSFW wallpapers and your own collections: those need your Wallhaven username and an API key, which is encrypted on your device.

The app has no ads or tracking, and its developer receives no data: see the [privacy policy](PRIVACY.md).

<!-- screenshots:start -->
## Screenshots

The artwork is generated, not from Wallhaven.

### Phone

<table>
<tr><td align="center"><img src="screenshots/phone/01_explore.png" width="200" alt="Explore"><br>Explore</td><td align="center"><img src="screenshots/phone/02_detail.png" width="200" alt="Detail"><br>Detail</td><td align="center"><img src="screenshots/phone/03_search.png" width="200" alt="Search"><br>Search</td><td align="center"><img src="screenshots/phone/04_filters.png" width="200" alt="Filters"><br>Filters</td></tr>
<tr><td align="center"><img src="screenshots/phone/05_explore_dark.png" width="200" alt="Explore dark"><br>Explore dark</td><td align="center"><img src="screenshots/phone/06_settings.png" width="200" alt="Settings"><br>Settings</td><td align="center"><img src="screenshots/phone/07_account_needed.png" width="200" alt="Account needed"><br>Account needed</td><td align="center"><img src="screenshots/phone/08_profile.png" width="200" alt="Profile"><br>Profile</td></tr>
<tr><td align="center"><img src="screenshots/phone/11_profile_picture.png" width="200" alt="Profile picture"><br>Profile picture</td><td align="center"><img src="screenshots/phone/12_viewer.png" width="200" alt="Viewer"><br>Viewer</td><td align="center"><img src="screenshots/phone/15_detail_download_failed.png" width="200" alt="Detail download failed"><br>Detail download failed</td><td align="center"><img src="screenshots/phone/16_collections.png" width="200" alt="Collections"><br>Collections</td></tr>
<tr><td align="center"><img src="screenshots/phone/17_collections_guest.png" width="200" alt="Collections guest"><br>Collections guest</td><td align="center"><img src="screenshots/phone/18_collection.png" width="200" alt="Collection"><br>Collection</td><td align="center"><img src="screenshots/phone/19_settings_connected.png" width="200" alt="Settings connected"><br>Settings connected</td><td align="center"><img src="screenshots/phone/20_account_name_missing.png" width="200" alt="Account name missing"><br>Account name missing</td></tr>
<tr><td align="center"><img src="screenshots/phone/21_filters_exact.png" width="200" alt="Filters exact"><br>Filters exact</td><td align="center"><img src="screenshots/phone/22_default_filters.png" width="200" alt="Default filters"><br>Default filters</td><td align="center"><img src="screenshots/phone/23_tag.png" width="200" alt="Tag"><br>Tag</td><td align="center"><img src="screenshots/phone/24_favorites.png" width="200" alt="Favorites"><br>Favorites</td></tr>
<tr><td align="center"><img src="screenshots/phone/25_favorites_empty.png" width="200" alt="Favorites empty"><br>Favorites empty</td><td align="center"><img src="screenshots/phone/26_past_searches.png" width="200" alt="Past searches"><br>Past searches</td><td align="center"><img src="screenshots/phone/27_history.png" width="200" alt="History"><br>History</td><td align="center"><img src="screenshots/phone/28_history_off.png" width="200" alt="History off"><br>History off</td></tr>
<tr><td align="center"><img src="screenshots/phone/29_similar.png" width="200" alt="Similar"><br>Similar</td><td align="center"><img src="screenshots/phone/30_offline.png" width="200" alt="Offline"><br>Offline</td><td align="center"><img src="screenshots/phone/31_auto_wallpaper.png" width="200" alt="Auto wallpaper"><br>Auto wallpaper</td><td align="center"><img src="screenshots/phone/32_auto_wallpaper_options.png" width="200" alt="Auto wallpaper options"><br>Auto wallpaper options</td></tr>
<tr><td align="center"><img src="screenshots/phone/33_crop.png" width="200" alt="Crop"><br>Crop</td><td align="center"><img src="screenshots/phone/34_privacy.png" width="200" alt="Privacy"><br>Privacy</td><td align="center"><img src="screenshots/phone/35_appearance.png" width="200" alt="Appearance"><br>Appearance</td><td align="center"><img src="screenshots/phone/36_small_thumbnails.png" width="200" alt="Small thumbnails"><br>Small thumbnails</td></tr>
<tr><td align="center"><img src="screenshots/phone/37_data_saver.png" width="200" alt="Data saver"><br>Data saver</td><td align="center"><img src="screenshots/phone/38_viewer_data_saver.png" width="200" alt="Viewer data saver"><br>Viewer data saver</td><td align="center"><img src="screenshots/phone/39_storage.png" width="200" alt="Storage"><br>Storage</td><td align="center"><img src="screenshots/phone/40_explore_scrolled.png" width="200" alt="Explore scrolled"><br>Explore scrolled</td></tr>
<tr><td align="center"><img src="screenshots/phone/41_detail_tall.png" width="200" alt="Detail tall"><br>Detail tall</td><td align="center"><img src="screenshots/phone/42_color.png" width="200" alt="Color"><br>Color</td><td align="center"><img src="screenshots/phone/43_account.png" width="200" alt="Account"><br>Account</td><td align="center"><img src="screenshots/phone/44_pure_black.png" width="200" alt="Pure black"><br>Pure black</td></tr>
<tr><td align="center"><img src="screenshots/phone/45_new_wallpapers.png" width="200" alt="New wallpapers"><br>New wallpapers</td><td align="center"><img src="screenshots/phone/46_subscriptions.png" width="200" alt="Subscriptions"><br>Subscriptions</td><td align="center"><img src="screenshots/phone/47_subscriptions_empty.png" width="200" alt="Subscriptions empty"><br>Subscriptions empty</td><td align="center"><img src="screenshots/phone/48_nothing_new.png" width="200" alt="Nothing new"><br>Nothing new</td></tr>
<tr><td align="center"><img src="screenshots/phone/49_subscribed_search.png" width="200" alt="Subscribed search"><br>Subscribed search</td><td align="center"><img src="screenshots/phone/50_notifications.png" width="200" alt="Notifications"><br>Notifications</td><td align="center"><img src="screenshots/phone/51_notifications_blocked.png" width="200" alt="Notifications blocked"><br>Notifications blocked</td><td align="center"><img src="screenshots/phone/52_language.png" width="200" alt="Language"><br>Language</td></tr>
<tr><td align="center"><img src="screenshots/phone/53_age.png" width="200" alt="Age"><br>Age</td><td align="center"><img src="screenshots/phone/54_too_young.png" width="200" alt="Too young"><br>Too young</td><td align="center"><img src="screenshots/phone/55_report.png" width="200" alt="Report"><br>Report</td><td align="center"><img src="screenshots/phone/56_block.png" width="200" alt="Block"><br>Block</td></tr>
<tr><td align="center"><img src="screenshots/phone/57_blocked_uploader.png" width="200" alt="Blocked uploader"><br>Blocked uploader</td><td align="center"><img src="screenshots/phone/58_hidden_wallpaper.png" width="200" alt="Hidden wallpaper"><br>Hidden wallpaper</td><td align="center"><img src="screenshots/phone/59_blocked.png" width="200" alt="Blocked"><br>Blocked</td><td align="center"><img src="screenshots/phone/60_sketchy.png" width="200" alt="Sketchy"><br>Sketchy</td></tr>
<tr><td align="center"><img src="screenshots/phone/61_colors_on_black.png" width="200" alt="Colors on black"><br>Colors on black</td><td align="center"><img src="screenshots/phone/62_links_missing.png" width="200" alt="Links missing"><br>Links missing</td><td align="center"><img src="screenshots/phone/63_settings_links_missing.png" width="200" alt="Settings links missing"><br>Settings links missing</td></tr>
</table>

### Tablet

<table>
<tr><td align="center"><img src="screenshots/tablet/01_explore.png" width="400" alt="Explore"><br>Explore</td><td align="center"><img src="screenshots/tablet/02_detail.png" width="400" alt="Detail"><br>Detail</td></tr>
<tr><td align="center"><img src="screenshots/tablet/03_search.png" width="400" alt="Search"><br>Search</td><td align="center"><img src="screenshots/tablet/04_filters.png" width="400" alt="Filters"><br>Filters</td></tr>
<tr><td align="center"><img src="screenshots/tablet/05_explore_dark.png" width="400" alt="Explore dark"><br>Explore dark</td><td align="center"><img src="screenshots/tablet/06_settings.png" width="400" alt="Settings"><br>Settings</td></tr>
<tr><td align="center"><img src="screenshots/tablet/07_account_needed.png" width="400" alt="Account needed"><br>Account needed</td><td align="center"><img src="screenshots/tablet/08_profile.png" width="400" alt="Profile"><br>Profile</td></tr>
<tr><td align="center"><img src="screenshots/tablet/11_profile_picture.png" width="400" alt="Profile picture"><br>Profile picture</td><td align="center"><img src="screenshots/tablet/12_viewer.png" width="400" alt="Viewer"><br>Viewer</td></tr>
<tr><td align="center"><img src="screenshots/tablet/15_detail_download_failed.png" width="400" alt="Detail download failed"><br>Detail download failed</td><td align="center"><img src="screenshots/tablet/16_collections.png" width="400" alt="Collections"><br>Collections</td></tr>
<tr><td align="center"><img src="screenshots/tablet/17_collections_guest.png" width="400" alt="Collections guest"><br>Collections guest</td><td align="center"><img src="screenshots/tablet/18_collection.png" width="400" alt="Collection"><br>Collection</td></tr>
<tr><td align="center"><img src="screenshots/tablet/19_settings_connected.png" width="400" alt="Settings connected"><br>Settings connected</td><td align="center"><img src="screenshots/tablet/20_account_name_missing.png" width="400" alt="Account name missing"><br>Account name missing</td></tr>
<tr><td align="center"><img src="screenshots/tablet/21_filters_exact.png" width="400" alt="Filters exact"><br>Filters exact</td><td align="center"><img src="screenshots/tablet/22_default_filters.png" width="400" alt="Default filters"><br>Default filters</td></tr>
<tr><td align="center"><img src="screenshots/tablet/23_tag.png" width="400" alt="Tag"><br>Tag</td><td align="center"><img src="screenshots/tablet/24_favorites.png" width="400" alt="Favorites"><br>Favorites</td></tr>
<tr><td align="center"><img src="screenshots/tablet/25_favorites_empty.png" width="400" alt="Favorites empty"><br>Favorites empty</td><td align="center"><img src="screenshots/tablet/26_past_searches.png" width="400" alt="Past searches"><br>Past searches</td></tr>
<tr><td align="center"><img src="screenshots/tablet/27_history.png" width="400" alt="History"><br>History</td><td align="center"><img src="screenshots/tablet/28_history_off.png" width="400" alt="History off"><br>History off</td></tr>
<tr><td align="center"><img src="screenshots/tablet/29_similar.png" width="400" alt="Similar"><br>Similar</td><td align="center"><img src="screenshots/tablet/30_offline.png" width="400" alt="Offline"><br>Offline</td></tr>
<tr><td align="center"><img src="screenshots/tablet/31_auto_wallpaper.png" width="400" alt="Auto wallpaper"><br>Auto wallpaper</td><td align="center"><img src="screenshots/tablet/32_auto_wallpaper_options.png" width="400" alt="Auto wallpaper options"><br>Auto wallpaper options</td></tr>
<tr><td align="center"><img src="screenshots/tablet/33_crop.png" width="400" alt="Crop"><br>Crop</td><td align="center"><img src="screenshots/tablet/34_privacy.png" width="400" alt="Privacy"><br>Privacy</td></tr>
<tr><td align="center"><img src="screenshots/tablet/35_appearance.png" width="400" alt="Appearance"><br>Appearance</td><td align="center"><img src="screenshots/tablet/36_small_thumbnails.png" width="400" alt="Small thumbnails"><br>Small thumbnails</td></tr>
<tr><td align="center"><img src="screenshots/tablet/37_data_saver.png" width="400" alt="Data saver"><br>Data saver</td><td align="center"><img src="screenshots/tablet/38_viewer_data_saver.png" width="400" alt="Viewer data saver"><br>Viewer data saver</td></tr>
<tr><td align="center"><img src="screenshots/tablet/39_storage.png" width="400" alt="Storage"><br>Storage</td><td align="center"><img src="screenshots/tablet/40_explore_scrolled.png" width="400" alt="Explore scrolled"><br>Explore scrolled</td></tr>
<tr><td align="center"><img src="screenshots/tablet/41_detail_tall.png" width="400" alt="Detail tall"><br>Detail tall</td><td align="center"><img src="screenshots/tablet/42_color.png" width="400" alt="Color"><br>Color</td></tr>
<tr><td align="center"><img src="screenshots/tablet/43_account.png" width="400" alt="Account"><br>Account</td><td align="center"><img src="screenshots/tablet/44_pure_black.png" width="400" alt="Pure black"><br>Pure black</td></tr>
<tr><td align="center"><img src="screenshots/tablet/45_new_wallpapers.png" width="400" alt="New wallpapers"><br>New wallpapers</td><td align="center"><img src="screenshots/tablet/46_subscriptions.png" width="400" alt="Subscriptions"><br>Subscriptions</td></tr>
<tr><td align="center"><img src="screenshots/tablet/47_subscriptions_empty.png" width="400" alt="Subscriptions empty"><br>Subscriptions empty</td><td align="center"><img src="screenshots/tablet/48_nothing_new.png" width="400" alt="Nothing new"><br>Nothing new</td></tr>
<tr><td align="center"><img src="screenshots/tablet/49_subscribed_search.png" width="400" alt="Subscribed search"><br>Subscribed search</td><td align="center"><img src="screenshots/tablet/50_notifications.png" width="400" alt="Notifications"><br>Notifications</td></tr>
<tr><td align="center"><img src="screenshots/tablet/51_notifications_blocked.png" width="400" alt="Notifications blocked"><br>Notifications blocked</td><td align="center"><img src="screenshots/tablet/52_language.png" width="400" alt="Language"><br>Language</td></tr>
<tr><td align="center"><img src="screenshots/tablet/53_age.png" width="400" alt="Age"><br>Age</td><td align="center"><img src="screenshots/tablet/54_too_young.png" width="400" alt="Too young"><br>Too young</td></tr>
<tr><td align="center"><img src="screenshots/tablet/55_report.png" width="400" alt="Report"><br>Report</td><td align="center"><img src="screenshots/tablet/56_block.png" width="400" alt="Block"><br>Block</td></tr>
<tr><td align="center"><img src="screenshots/tablet/57_blocked_uploader.png" width="400" alt="Blocked uploader"><br>Blocked uploader</td><td align="center"><img src="screenshots/tablet/58_hidden_wallpaper.png" width="400" alt="Hidden wallpaper"><br>Hidden wallpaper</td></tr>
<tr><td align="center"><img src="screenshots/tablet/59_blocked.png" width="400" alt="Blocked"><br>Blocked</td><td align="center"><img src="screenshots/tablet/60_sketchy.png" width="400" alt="Sketchy"><br>Sketchy</td></tr>
<tr><td align="center"><img src="screenshots/tablet/61_colors_on_black.png" width="400" alt="Colors on black"><br>Colors on black</td><td align="center"><img src="screenshots/tablet/62_links_missing.png" width="400" alt="Links missing"><br>Links missing</td></tr>
<tr><td align="center"><img src="screenshots/tablet/63_settings_links_missing.png" width="400" alt="Settings links missing"><br>Settings links missing</td></tr>
</table>
<!-- screenshots:end -->
## Development

- [Roadmap](docs/PLAN.md)
- [Releasing, signing and Play Store setup](docs/RELEASING.md)

The download links and screenshots on this page are updated by GitHub Actions.

Fram3 is not made or endorsed by wallhaven.cc.
