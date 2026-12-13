# Changelog

All notable changes are listed here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow [Semantic Versioning](https://semver.org/).

## [0.4.0] - 2026-11-11

### Added

- Pinch the picture on a pin's screen to zoom it in place. It goes back when you let go.
- In the full-screen viewer, tap the picture to hide the buttons and swipe down to close it.

### Changed

- The full-screen viewer zooms further: up to five times the size that fits the screen, and more on large pictures. Double tap zooms to 2.5× around the spot you tapped, and back out again.

### Fixed

- The Profile tab keeps its header when pins can't be loaded, so Settings stays within reach without a connection.

## [0.3.0] - 2026-10-15

### Added

- Download a pin's picture from its screen or the full-screen viewer. It goes to Pictures/Pinry; on Android 8 and 9 a "Save as" picker opens instead.
- Share sends the picture instead of the pin's link. To send the link as well, turn it on in Settings > Sharing.
- Long-press a pin in any grid to save it to a board, download it or share it without opening it.
- A Search tab finds tags and boards by name.
- Swipe sideways in the full-screen viewer to move through the feed the pin came from.

### Fixed

- The pin screen no longer crashes when its buttons don't fit on one row, which could happen on your own pins. Buttons that don't fit now go into a ⋮ menu.

## [0.2.0] - 2026-10-09

### Added

- "More like this" under a pin lists other pins that share any of its tags, in random order, and keeps loading as you scroll.
- The tab toolbar shows on a pin's screen too, so Home is one tap away however deep you've gone.

### Changed

- Avatars from Gravatar are off by default. Turn them on in Settings > Privacy.
- The store listing is now called "Pinry client".

## [0.1.1] - 2026-10-01

### Fixed

- Servers on the local network work on Android 17: the app asks for the "Nearby devices" permission when the server is local.
- The back gesture fades between screens instead of leaving a shrunken copy of the screen over the grid.

### Changed

- Release APKs leave out Google's encrypted dependency metadata, as F-Droid requires.

## [0.1.0] - 2026-09-30

First release.

- Log in to a Pinry server, public or private (`PUBLIC = False`), over https or plain http on a LAN; browse public servers read-only without an account.
- Masonry feed with infinite scroll and pull to refresh; feeds per tag, user and board.
- Pin detail with a full-screen zoom viewer; source link and sharing.
- Create pins from the gallery, from a URL (page links use their preview image) or from Android's share sheet. A new pin can be private and go straight into an existing or new board. HEIC and rotated phone photos are converted before upload.
- Edit and delete your pins; tag autocomplete.
- Boards: create, rename, make private, delete; save pins to and remove them from boards.
- Material 3 Expressive design: colors from the wallpaper, a swatch or any hue, nine palette styles, light / dark / pure black, three grid densities; screens re-themed from each pin's image; shared-element transitions with predictive back.
- Baseline Profile for faster startup and smoother scrolling.

[0.4.0]: https://github.com/rbprsp/pinry-android/releases/tag/v0.4.0
[0.3.0]: https://github.com/rbprsp/pinry-android/releases/tag/v0.3.0
[0.2.0]: https://github.com/rbprsp/pinry-android/releases/tag/v0.2.0
[0.1.1]: https://github.com/rbprsp/pinry-android/releases/tag/v0.1.1
[0.1.0]: https://github.com/rbprsp/pinry-android/releases/tag/v0.1.0
