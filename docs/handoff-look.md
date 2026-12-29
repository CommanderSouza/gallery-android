# Handoff: Gallery's folder grid, viewer and editor in Escale's look

Branch `duet/gallery-look`, from `main` 0.2.1 (a0898edf5). It is item 1 of "next" in Escale's `docs/handoff.md`, by the
rules of its `docs/look.md`. No version was raised, nothing was released, `main` was not touched. Delete this file
when the branch is merged, and take Gallery out of item 1 there: the other apps it names are still to do.

## Merge

1. Only this repository. Nothing in `escale-commons` changed, but the submodule moves from 12acf83c2 to 2c2888eda,
   which is `main` of `escale-commons` and what Phone already uses. Without it the cards, rows and buttons that this
   branch builds on do not exist.
2. `git merge --no-ff duet/gallery-look`, then `git submodule update --init`.
3. `rm -rf app/build/kspCaches` between two Gradle runs, as always in the Fossify forks.

## What changed

- **Folders** are Escale's grouped cards: photo, name and count on `surfaceBright`, `secondaryContainer` when
  selected. As a list they are rows. With horizontal scrolling each folder is a card of its own. The "square" folder
  style, whose name lies on the photo, stays a grid of photos.
- **Photos** have `small` corners and 4 dp between them, as Escale's own photo widget draws them. Length, GIF,
  favorite and name are badges on `surfaceContainer`. A selected photo has a frame and a check in `primary`.
- **Viewer**: the toolbar, the actions and the video controls are cards that float over the photo, in the colours and
  corners of the theme, no longer white icons on a dark shade. Details, brightness and speed use the same card.
- **Editor**: tools are Escale's connected button groups with a word each, tonal buttons and one card for the brush.
  The dark shade under them is gone. The wallpaper screen has the same buttons, below the photo and not on it.
- **Around them**: a symbol for every menu item, also in the menu of a selection; excluded, included and hidden
  folders as rows; the playback speed sheet from commons, with its handle and corners; the widget screen; the
  slideshow and thumbnail dialogs lined up.

| New | What it does |
|---|---|
| `helpers/GridSpacing.kt` | Switches one list between cards and tiles with gaps; replaces `GridSpacingItemDecoration` and `Medium.gridPosition` |
| `helpers/ButtonGroup.kt` | Draws a row of buttons as one group, and fills the chosen one |
| `extensions/ActionMode.kt` | Icons in the menu of a selection |
| `ViewerBar`, `ViewerAction`, `Editor…`, `Picture…` in `values/styles.xml` | The parts of the three screens |

## Choices to look at

- **"Thumbnail spacing" counts dp now**, not pixels, and is drawn between the photos only. The saved number stays, so
  the gap of someone who changed it grows with the density of the screen. The default is still 4.
- **"Rounded corners" off** also takes the photos to the edges of the screen, as before.
- The corners of photos follow Escale's roundness. The two sizes that upstream had, small and big, are one.
- The playback speed button shows only "1.25x". Its walking or running symbol did not fit with large text.
- The editor's symbols disappear when the words beside them would be cut short.
- The clock and battery stay light in the viewer, as they lie on a dark shade over the photo. In the light theme they
  were dark there, and hard to see.
- The controls of a video before it plays are only its bar; the buttons join when it starts, as upstream has it.
- The menu icons of a selection could move to `MyRecyclerViewAdapter` in `escale-commons`, for Contacts, Phone and
  Messages. That would need the submodule moved in each app, so it is not done.

## Read these with the most care

1. `helpers/GridSpacing.kt`, with `setupGridLayoutManager` in `MainActivity`, `MediaActivity` and `SearchActivity`:
   changing the view type, column count or grouping without leaving the screen.
2. `MediaAdapter.setupThumbnail` and `DirectoryAdapter.setupView`: every state of a tile.
3. `VideoPlayerActivity` and `VideoFragment`: which controls show when, and full screen, which now fades the whole
   card.
4. `EditActivity`: `updatePrimaryActionButtons`, `updateAspectRatioButtons` and what sharing or cropping for another
   app hides.
5. `BaseViewerActivity.setupViewerToolbar` and `onResume`.

What Escale reads was not touched: the content provider, `local.gallery.action.OPEN` and the folder locks. No
setting, permission or feature was removed.

## Checked

All on 2026-12-29, on Linux with JDK and Gradle as `mise.toml` has them:

| Check | Command | Result |
|---|---|---|
| Tests and pictures | `gradle :app:testDebugUnitTest`, or `:app:recordRoborazziDebug` to redraw | 118 pass, about 5 minutes |
| Debug build | `gradle :app:assembleDebug` | builds |
| Release build, minified | `gradle :app:assembleRelease` | builds, unsigned; never started |
| `gradle :app:detekt` | | fails on `main` already; this branch adds only long lines and numbers in its tests |
| `gradle :app:lintDebug` | | one error, on the exported provider in the manifest, which this branch did not touch |

`app/src/test/screenshots` has 47 screens and dialogs. The main ones are drawn in light and dark, each with
roundness 0 and 24, the rest in light with 24 and dark with 0. Three are drawn as on a small phone in Portuguese
with large text. All were looked at in light with 24 and in dark with 0.

The test pictures use made-up photos (`SamplePhotos`) and stand-ins for four native libraries (`Shadows`), so the
filters in them are not quite those of a phone.

## Not checked

- **Nothing here ever ran on a phone or an emulator.** Everything was seen only as pictures drawn on a computer.
- No video ever played. The picture of a playing one has its buttons switched on by the test.
- Panoramas, RAW, JPEG XL and AVIF, the secure folder locks, a real home screen widget and the recycle bin were not
  opened.
- Tablets, landscape and right-to-left languages were kept in mind in the code, and not drawn.

Seen and left alone: the text about excluded folders still calls the app "Fossify Gallery", and "portrait" on the
wallpaper screen starts with a wide frame, as upstream has it.

## Traps

- In a screenshot test photos fade in from the first time they are drawn: `Screens.draw` draws once before the
  picture. Without it every photo is a grey box.
- `GridSpacing` takes the first item decoration of the list to be the cards of `app:escaleCards`. Add others after it.
- Corners and colours are swapped while the app runs, also through references. A new drawable has to use
  `escale_corner_*` and `escale_*`, never numbers.
- `ActionMenuView.menu` is only the menu of the selection after the bar is set up, hence the `post` in
  `showSelectionMenuIcons`.

## Phone tests, most important first

1. Open a folder, a photo, swipe to a video and play it. Tap once to hide the bars and once more to bring them back.
2. While it plays: pause, next and previous, mute, speed, and drag the bar.
3. Select three photos, then all, then none. Share, copy and delete from the bar and its menu.
4. Edit a photo: a filter, crop to 4:3, rotate, draw, undo, and save as a new file.
5. In the folders, switch grid and list, column count by pinching, and horizontal scrolling, without leaving.
6. Group the photos by day, show the file names, scroll quickly.
7. Set Escale's roundness to 0 and then to the most, light and dark, with Gallery open in the background.
8. Lock and pin a folder: badges in the grid and in the list. The locked one stays out of Escale's search.
9. Search in Escale and tap a photo; tap one in Escale's recent photos widget.
10. Pick a photo from another app, one and several.
11. Set a wallpaper, and crop one as another app asks for it, such as a contact's photo.
12. Largest text of the phone: the editor's words and the video controls.
