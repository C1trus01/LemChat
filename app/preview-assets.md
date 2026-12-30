# Twitch preview images

The chat and modifier previews use the original PNGs in `src/main/res/drawable-nodpi/preview_twitch_*.png` so they work offline. These third-party images come from Twitch's CDN and are separate from the project's MIT-licensed code.

- [Kappa](https://static-cdn.jtvnw.net/emoticons/v2/25/static/dark/3.0)
- [LUL](https://static-cdn.jtvnw.net/emoticons/v2/425618/static/dark/3.0)
- [Moderator](https://static-cdn.jtvnw.net/badges/v1/3267646d-33f0-4b17-b3df-f923a41db1d0/3)
- [VIP](https://static-cdn.jtvnw.net/badges/v1/b817aba4-fad8-49e2-b88a-7cc744dfa6ec/3)
- [Subscriber](https://static-cdn.jtvnw.net/badges/v1/5d9f2208-5dd8-11e7-8513-2ff4adfae661/3)

When replacing Kappa, check its aspect ratio in `AppearancePreview.kt`. The current source measures 75 × 84 pixels.
