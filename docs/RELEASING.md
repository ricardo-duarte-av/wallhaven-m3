# Releasing

## What runs when

| Event | Result |
|---|---|
| Push to any branch | Tests, lint, then a `build-N` pre-release with debug and release APKs. The 10 newest are kept. |
| Push a tag such as `v0.1.0` | A GitHub release with both APKs and a zip of screenshots. Also goes to internal testing on Google Play. |
| Run "Screenshots" by hand | New screenshots without a release |

Both ways of making screenshots also commit them to `screenshots/`, and the README shows whatever is there. Each push to `main` also updates the README's download link. CI commits these changes itself, so **pull before you push**.

The version name comes from the tag. The version code is the run number of `ci.yml`, so **don't rename or recreate that workflow**: the number would restart and Play would reject the upload.

## 1. Release signing (done)

CI signs release APKs and bundles with the key `fram3`. The key and its password are in the git-ignored `secrets/` folder on the development machine, as `fram3-upload.jks` and `fram3-upload-password.txt`. **Keep a backup of both somewhere else**: GitHub secrets can't be read back, and without the key, installed copies can't be updated.

To set the secrets again:

```sh
base64 -w0 secrets/fram3-upload.jks | gh secret set KEYSTORE_BASE64
gh secret set KEYSTORE_PASSWORD < secrets/fram3-upload-password.txt
gh secret set KEY_PASSWORD < secrets/fram3-upload-password.txt
printf fram3 | gh secret set KEY_ALIAS
```

## 2. Play Store (done)

The texts, pictures and answers for its forms are in [PLAY.md](PLAY.md).

1. In Play Console, create the app. Its package name has to be exactly `pt.aguiarvieira.fram3`: capitals count, and it is permanent.
2. Upload the first bundle by hand: Google doesn't accept the first one through its API. Use `app-release.aab` from the `play-bundle` artifact of a **signed** run.
3. In Google Cloud, enable the Google Play Android Developer API, create a service account and download its JSON key.
4. In Play Console, under Users and permissions, invite the service account and let it release to testing tracks.
5. In the repository:

```sh
gh secret set PLAY_SERVICE_ACCOUNT_JSON < secrets/play-service-account.json
gh variable set PLAY_PUBLISHING --body true
gh variable set PLAY_STATUS --body completed
```

Tags then release to the `internal` track, where testers get the update without anything to press in Play Console. `PLAY_STATUS=draft` leaves that last step to you, and `PLAY_TRACK` changes the track. To stop publishing, set `PLAY_PUBLISHING` to `false`. The job uses the `play-store` environment, where you can require approval before each upload.

## 3. More languages through Google Play

Play Console can translate the app itself with Gemini, for free, and does so again for every new bundle. Nothing has to change in the app: it reads the English texts from the bundle.

1. Upload a bundle to a draft release.
2. Open **Grow users > Translations > App strings**, then **Get started**, and add languages.
3. **Don't add Portuguese (Portugal).** Google replaces the translations that come with the app for each language selected there. Portuguese (Brazil) is fine to add.
4. Untick **Translate** for `app_name`, `purity_sfw` and `purity_nsfw`. The same goes for anything else that should stay in English.
5. Look at the languages in the built-in preview, correct what is wrong, and turn on automatic translations. Corrections are kept for later releases.

These translations only reach people who install from Play. The APKs on GitHub have the languages in this repository. To add one here, copy `values/strings.xml` to `values-<language>/strings.xml` without the lines marked `translatable="false"`; lint fails while a text is missing.

The app offers the languages listed in `res/xml/locales_config.xml`, and so do Android's settings. Add a line there for each new one, those from Google Play included: without it a translation is still used on phones in that language, but can't be chosen.

Arabic, Hebrew and other languages written from right to left are covered by the `right-to-left` images in the `screen-checks` artifact of the Screenshots workflow. Look at those before adding one.

[Google's instructions](https://support.google.com/googleplay/android-developer/answer/9844778)

## Making a release

```sh
git tag v0.1.0
git push origin v0.1.0
```
