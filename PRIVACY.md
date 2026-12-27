# Fram3 privacy policy

Last updated: 27 December 2026

Fram3 is an unofficial Android app for browsing [wallhaven.cc](https://wallhaven.cc). It is made by [ricardo-duarte-av](https://github.com/ricardo-duarte-av) ("the developer") and isn't affiliated with Wallhaven. This policy covers the app with the ID `pt.aguiarvieira.fram3`, from Google Play or from GitHub.

## In short

- The developer receives no data from the app. There are no ads, analytics, crash reports or tracking, and no server of the developer's.
- What you do in the app stays on your device, except for the requests that Wallhaven needs to show you wallpapers.
- You don't need an account.

## What is sent to Wallhaven

The app gets everything it shows directly from Wallhaven, over encrypted connections (HTTPS). As when you visit a website, Wallhaven receives:

- **Your IP address** and basic technical details of the connection.
- **What you ask for:** your searches and filters, and the wallpapers, tags, uploaders and collections you open.
- **Your Wallhaven API key**, only if you enter one. It goes with the app's requests for lists and details, so Wallhaven can tell they come from your account.
- **Your Wallhaven username**, only if you enter one, to confirm that it exists and to list your collections.

If you turn on automatic wallpapers or notifications of new wallpapers, the app also makes these requests in the background, as often as you chose. It also looks for new wallpapers in your subscriptions when you open the pages that show them.

If you block an uploader, the app looks up their wallpapers now and then to know which ones to leave out. Wallhaven sees these as searches; it isn't told that you blocked anyone.

The app sends this only to do what you asked of it. What Wallhaven does with it is described in [Wallhaven's privacy policy](https://wallhaven.cc/privacy-policy).

## What is kept on your device

- Your settings and default filters
- Your favorites, saved searches and subscriptions, with the new wallpapers found in them
- The uploaders you blocked, the wallpapers you hid, and the IDs of the blocked uploaders' wallpapers
- Whether you are old enough to add an API key. The app asks for your date of birth the first time and doesn't keep it, unless you are too young: then it keeps the day from which you can add one.
- Your last 20 searches and the last 500 wallpapers you opened. You can turn this history of wallpapers off.
- The last results of the feeds, and saved images, so that the app works faster and without a connection
- Your Wallhaven username and API key, if you enter them. The key is encrypted with a key held by Android's Keystore.

The app keeps this in its private storage and leaves it out of Android's backups. The developer can't see it.

## What leaves the app when you choose so

- **Sharing** a wallpaper gives the picture to the app you pick.
- **Downloading** puts the picture in your device's shared storage, where other apps with access to pictures can see it.
- **Exporting** writes your favorites and subscriptions to a file where you choose. That file isn't encrypted. It never holds your API key.
- **Setting a wallpaper** gives the picture to Android.
- **Reporting** a wallpaper or uploader opens your email app with a message to Wallhaven: the address of the wallpaper, the uploader and the reason. Nothing is sent until you send it, and Wallhaven then sees your email address.

## Permissions

- **Internet and network state:** to load wallpapers, and to use less mobile data if you want.
- **Set wallpaper:** to change your wallpaper when you ask for it, or on the schedule you set.
- **Notifications:** only asked for if you turn on notifications of new wallpapers.

Android's own background work may add permissions that you aren't asked about, such as keeping the device awake while a check finishes.

## Keeping and deleting data

Data stays on your device until you delete it:

- Clear your searches, viewing history and saved images in the app.
- Remove favorites, saved searches and subscriptions one by one in the app.
- Unblock uploaders and show hidden wallpapers again in the app's settings.
- Disconnect your account in the app's settings to delete the username and API key from the device.
- Uninstall the app, or clear its storage in Android's settings, to delete everything at once. Downloaded pictures and exported files stay until you delete them.

The developer holds no data about you, so there is nothing to request or delete there. For what Wallhaven holds, [contact Wallhaven](https://wallhaven.cc/contact). You can also make an API key useless by creating a new one in your Wallhaven account.

## Age

The app starts with wallpapers that Wallhaven rates as safe for work. NSFW wallpapers need a Wallhaven API key, and the app accepts one only from people aged 18 or over: it asks for a date of birth before the first key.

## Google Play

If you install the app from Google Play, Google handles data about the installation under [its own privacy policy](https://policies.google.com/privacy). Depending on your device's settings, Google may give the developer anonymous statistics and crash reports. The app itself doesn't collect those.

## The website

The [app's website](https://ricardo-duarte-av.github.io/wallhaven-m3/) has no cookies or analytics of its own. GitHub hosts it and may log visits, as described in [GitHub's privacy statement](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement).

## Changes

Changes to this policy are published on this page with a new date. [All earlier versions](https://github.com/ricardo-duarte-av/wallhaven-m3/commits/main/PRIVACY.md) stay public.

## Questions

Use the contact address on the app's Google Play page, or [open an issue on GitHub](https://github.com/ricardo-duarte-av/wallhaven-m3/issues). Issues are public, so leave personal details out.
