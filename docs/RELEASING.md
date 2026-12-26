# Releasing

## What runs when

| Event | Result |
|---|---|
| Push to any branch | Tests, lint, then a `build-N` pre-release with debug and release APKs. The 10 newest are kept. |
| Push a tag such as `v0.1.0` | A GitHub release with both APKs and a zip of screenshots. Also goes to Play once that is turned on. |
| Run "Screenshots" by hand | The same screenshots, as a workflow artifact |

The version name comes from the tag. The version code is the run number of `ci.yml`, so **don't rename or recreate that workflow**: the number would restart and Play would reject the upload.

## 1. Release signing (do this first)

Until this is set up, each release APK is signed with a different throwaway key, so it can't update the previous one.

Create the keystore somewhere outside the repository and **back it up**:

```sh
keytool -genkeypair -v -keystore ~/fram3-upload.jks -alias fram3 \
  -keyalg RSA -keysize 4096 -validity 10000
```

`keytool` asks for the password. Then store it for CI; the last three commands prompt for the value:

```sh
base64 -w0 ~/fram3-upload.jks | gh secret set KEYSTORE_BASE64
gh secret set KEYSTORE_PASSWORD
gh secret set KEY_ALIAS        # fram3
gh secret set KEY_PASSWORD     # same as the keystore password
```

## 2. Play Store (when the app exists)

1. In Play Console, create the app. The ID `pt.aguiarvieira.Fram3` is taken from the first bundle and is permanent.
2. Upload the first bundle by hand: Google doesn't accept the first one through its API. Use `app-release.aab` from the `play-bundle` artifact of a **signed** run.
3. In Google Cloud, enable the Google Play Android Developer API, create a service account and download its JSON key.
4. In Play Console, under Users and permissions, invite the service account and let it release to testing tracks.
5. In the repository:

```sh
gh secret set PLAY_SERVICE_ACCOUNT_JSON < service-account.json
gh variable set PLAY_PUBLISHING --body true
```

Tags then upload to the `internal` track as a draft. Set the variables `PLAY_TRACK` and `PLAY_STATUS` (`completed`) to change that. The job uses the `play-store` environment, where you can require approval before each upload.

## Making a release

```sh
git tag v0.1.0
git push origin v0.1.0
```
