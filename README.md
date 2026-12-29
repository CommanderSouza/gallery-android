# Gallery

Gallery shows and edits the photos and videos on an Android phone. It is a fork of
[Fossify Gallery](https://github.com/FossifyOrg/Gallery), made to look and work as one with
[Escale](https://github.com/CommanderSouza/escale), a launcher. It does not use the network.

<img src="docs/screenshot.png" alt="Gallery: folders and a photo in light, photos and the editor in dark" width="800">

## Features

- **Folders or one long list**, sorted, grouped and filtered as you like, with favorites, pinned folders and
  covers you choose.
- **Many formats**: JPEG, JPEG XL, PNG, GIF, WebP, AVIF, SVG, RAW, panoramas and video.
- **Editor**: crop, rotate, resize, flip, draw and filters.
- **Recycle bin**, hidden and excluded folders, and a PIN, pattern or fingerprint for the app, one folder or
  deleting.
- **Colours and corners** from Escale when it is the launcher, else the phone's dynamic colours. They change at
  once, in the home screen widget too.
- **In Escale**: photos and folders in the search, and a widget with the newest photos. Folders that are hidden,
  excluded or locked are never shared, and nothing is while the whole app has a lock.

What differs from Fossify Gallery: the look above, Material Symbols icons, a new icon and name, and no colour
settings, donation pages or rating prompts. The rest follows its releases.

## Build

```sh
git clone --recurse-submodules https://github.com/CommanderSouza/gallery-android.git
cd gallery-android
mise exec -- gradle assembleDebug
```

`commons/` is [escale-commons](https://github.com/CommanderSouza/escale-commons), a fork of Fossify's shared
library, built together with the app. `fish tools/release.fish` publishes the version in `gradle.properties`,
signed with the key in `~/.secrets/`.

## License

GPL-3.0-or-later. See [LICENSE](LICENSE).

## Credits

- [Fossify Gallery and Commons](https://github.com/FossifyOrg) (GPL-3.0) by Naveen Singh and everyone who
  helps: nearly all of this app.
- [Simple Gallery](https://github.com/SimpleMobileTools/Simple-Gallery) (GPL-3.0) by Tibor Kaputa: where
  Fossify's began.
- [Material Symbols](https://github.com/google/material-design-icons) (Apache-2.0): the icons.
- The libraries both use are listed in the app, under About, Third-party licences.
