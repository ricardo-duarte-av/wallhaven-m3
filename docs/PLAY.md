# Google Play listing and forms

What to enter in Play Console, checked against the app's code and Google's pages on 27 December 2026. Technical setup is in [RELEASING.md](RELEASING.md). The website is built from `site/` and `PRIVACY.md` at every push that changes them. **Renaming the repository would break its addresses**, which Play and the app link to. Change this file and [PRIVACY.md](../PRIVACY.md) together with anything that changes what the app stores or sends.

## Before sending it to review

Google's [user-generated content policy](https://support.google.com/googleplay/android-developer/answer/9876937) also covers "clients to direct users to a UGC platform", which is what Fram3 is.

| Google asks for | In the app |
|---|---|
| A privacy policy link inside the app | Settings > Privacy, **not in 0.6.0**, only in later versions |
| A way to report content and users in the app | "More options" on a wallpaper or an uploader's page, then Report. It writes an email to Wallhaven |
| A way to block users in the app | The same menu, undone in Settings > Blocked and hidden |
| Sexual content hidden by default, behind at least two actions | NSFW: yes, it needs a key and the filter. Sketchy: the filter, then a confirmation the first time |
| Children kept out by an age screen | Asked before the first API key, which NSFW needs. **Not asked for Sketchy**, which Wallhaven shows to everyone |
| Sexual content only incidental, never promoted | A judgment by Google. Lists start with SFW only |

The [sexual content policy](https://support.google.com/googleplay/android-developer/answer/9878810) forbids pornography whatever the age rating, and Wallhaven's NSFW includes full nudity. **Even with all of the above in place, a build that can show NSFW may be rejected.** The decision is to keep NSFW in the Play build, since nobody sees it without their own Wallhaven key.

## Store listing

- **App name** (30 characters at most): `Fram3`
- **Category:** Personalization
- **Contact email:** required and public. The privacy policy refers to it.
- **Privacy policy:** `https://ricardo-duarte-av.github.io/wallhaven-m3/privacy/`
- **Website:** `https://ricardo-duarte-av.github.io/wallhaven-m3/`
- **Support page**, also where a form asks how to delete data: `https://ricardo-duarte-av.github.io/wallhaven-m3/support/` and `https://ricardo-duarte-av.github.io/wallhaven-m3/support/#deleting-your-data`
- **Icon:** `docs/play/icon.png` (512 × 512)
- **Feature graphic:** `docs/play/feature.png` (1024 × 500). `scripts/store_art.py` draws both.
- **Phone screenshots:** `docs/play/screenshots/phone-en-US/` (1080 × 1920), in the order of their numbers
- **7-inch and 10-inch tablet screenshots:** `docs/play/screenshots/tablet-en-US/` (1920 × 1080), the same for both

The Portuguese ones are in `phone-pt-PT` and `tablet-pt-PT`. The Screenshots workflow draws them all from the app's real screens. They leave out the screens with the content filters, whose names don't belong in a store listing.

The artwork in the screenshots is generated, so it raises no copyright questions.

### English

Short description (80 at most):

<!-- short-en -->
```text
Browse, save and set wallpapers from Wallhaven. Unofficial, no ads, no tracking.
```

Full description (4000 at most):

<!-- full-en -->
```text
Fram3 is an unofficial app for browsing the wallpapers on wallhaven.cc. It isn't made by or affiliated with Wallhaven.

FIND
• Hot, Latest, Top and Random feeds
• Search by keyword, tag or uploader, and filter by shape, resolution, file type and color
• Tap one of a wallpaper's colors to find others with it
• Similar wallpapers below each one
• Saved searches that keep their filters

SET
• Move, zoom and rotate a wallpaper to fit your screen, then set it on the home screen, the lock screen or both
• Automatic wallpapers: a new one every hour to every week, from your favorites, a saved search or a collection
• Download or share the original file

FOLLOW
• Subscribe to uploaders, tags, collections and searches, and see their new wallpapers in one list
• A notification when there is something new, if you want one

KEEP
• Favorites on your device, without an account, with export and import
• A viewing history that you can clear or turn off
• Your own Wallhaven collections, if you add your username and API key

YOURS
• Light, dark or pure black, in your phone's colors or the app's own
• Each wallpaper's page takes on the colors of the picture
• Made for phones and tablets
• Works with screen readers and large text
• A data saver for mobile data

PRIVATE
• No ads, no analytics, no tracking
• Your favorites, history and subscriptions stay on your device

The wallpapers are uploaded by Wallhaven's users and belong to their respective owners. NSFW wallpapers are only for adults with a Wallhaven API key.
```

### Portuguese (Portugal)

Short description:

<!-- short-pt -->
```text
Veja, guarde e defina imagens de fundo do Wallhaven. Não oficial e sem anúncios.
```

Full description:

<!-- full-pt -->
```text
O Fram3 é uma aplicação não oficial para ver as imagens de fundo do wallhaven.cc. Não é feita pelo Wallhaven nem está associada a ele.

ENCONTRAR
• Listas de imagens populares, recentes, mais votadas e aleatórias
• Pesquisa por palavra, etiqueta ou utilizador, com filtros de formato, resolução, tipo de ficheiro e cor
• Toque numa das cores de uma imagem para encontrar outras com essa cor
• Imagens semelhantes por baixo de cada uma
• Pesquisas guardadas com os respetivos filtros

DEFINIR
• Mova, amplie e rode a imagem para a ajustar ao ecrã e defina-a no ecrã principal, no ecrã de bloqueio ou em ambos
• Imagens de fundo automáticas: uma nova a cada hora ou até uma por semana, dos seus favoritos, de uma pesquisa guardada ou de uma coleção
• Transfira ou partilhe o ficheiro original

SEGUIR
• Subscreva utilizadores, etiquetas, coleções e pesquisas e veja as novas imagens numa só lista
• Uma notificação quando houver algo de novo, se quiser

GUARDAR
• Favoritos no seu dispositivo, sem conta, com exportação e importação
• Um histórico que pode limpar ou desativar
• As suas coleções do Wallhaven, se adicionar o nome de utilizador e a chave da API

À SUA MEDIDA
• Tema claro, escuro ou preto puro, com as cores do telemóvel ou as da aplicação
• A página de cada imagem fica com as cores dela
• Para telemóveis e tablets
• Funciona com leitores de ecrã e texto grande
• Poupança de dados móveis

PRIVADO
• Sem anúncios, sem estatísticas, sem rastreio
• Os favoritos, o histórico e as subscrições ficam no seu dispositivo

As imagens são enviadas pelos utilizadores do Wallhaven e pertencem aos respetivos proprietários. As imagens NSFW são só para adultos com uma chave da API do Wallhaven.
```

### Release notes for 0.6.0 (500 at most)

<!-- notes-en -->
```text
• Subscribe to uploaders, tags, collections and saved searches, and see their new wallpapers in one list
• Optional notifications when there is something new
• Tap a wallpaper's colors to find others with them
• An endless gallery of similar wallpapers
• Light, dark and pure black themes
• Portuguese, and a language setting
• Better support for screen readers and large text
```

## Data safety

Google counts data as collected when the app sends it off the device, even if only to Wallhaven, and even though the developer never gets it. So the answer to the first question is yes.

| Question | Answer |
|---|---|
| Does the app collect or share any of the required data types? | Yes |
| Is all of it encrypted in transit? | Yes |
| Account creation | The app doesn't let users create an account |
| Login with accounts made outside the app | Yes: a Wallhaven username and API key, optional |
| Can users request deletion? | No. The developer holds nothing, and what is on the device can be deleted there |

| Data type | Collected | Shared | Ephemeral | Required? | Purpose |
|---|---|---|---|---|---|
| Personal info > **User IDs** (username, API key) | Yes | No | No | Optional | App functionality, account management |
| App activity > **In-app search history** (searches sent) | Yes | No | No | Required | App functionality |
| App activity > **App interactions** (wallpapers, tags and uploaders opened) | Yes | No | No | Required | App functionality |

Everything else is no: location, contacts, photos, files, device IDs, diagnostics. Nothing is used for ads or analytics.

Two of these are judgments to confirm while filling in the form:

- **Shared: No** relies on Google's exception for transfers that the user starts and expects. If the form's wording doesn't seem to fit, answer yes, with Wallhaven as the recipient.
- **Ephemeral: No** because how long Wallhaven keeps its logs isn't known.

## Content rating

The questions change with the category chosen, so this lists the facts to answer from. An understated answer can get the app removed.

- The app shows pictures uploaded by users of a website. The developer doesn't choose or check them.
- Nudity and sexual content: **yes**, once the user turns it on. This includes full nudity, photographed and drawn. Wallhaven's rules forbid sex acts, but uploads may break them.
- Violence, blood or frightening pictures: possible.
- Bad language, drugs, alcohol or tobacco in pictures: possible.
- Users can't talk to each other or post anything through the app.
- No sharing of location, no purchases, no gambling.

## Other forms under App content

- **Target audience:** the app isn't limited to adults, so leave **Restrict Minor Access** off. Don't select ages under 13: that brings in Google's Families rules. The content rating is separate and may still come out as 18, because NSFW can be turned on.
- **Ads:** no.
- **App access:** some parts are restricted. NSFW and "Your collections" need a Wallhaven username and API key. Give reviewers those of a **separate Wallhaven account made for them**, not your own: the key opens private collections. Instructions: "Open Settings > Account, enter the username and the API key, then tap Connect. Everything else works without an account."
- **News, health, financial or government app:** no.
- **Advertising ID:** no.

## Personal developer accounts

An account made after 13 November 2023 needs a [closed test](https://support.google.com/googleplay/android-developer/answer/14151465) with at least 12 testers for 14 days in a row before it can publish to everyone.
