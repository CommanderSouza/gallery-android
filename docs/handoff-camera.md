# Handoff: Gallery's camera button opens Escale's camera

Branch `duet/gallery-camera`, on top of `duet/gallery-look` (7542685), which has to be merged first. Its other half is the new app
`camera-android`, branch `duet/camera`. No version was raised. Delete this file when the branch is merged.

## What changed

- `launchCamera()` in `extensions/Activity.kt` opens `local.camera.android` (or its `.debug` build) when it is installed, and the phone's
  own choice of camera otherwise, as before. The manifest names both, so that Android lets Gallery see them.
- The button shows in the folder `DCIM/Camera` too, not only in the folders and in "show all".

The way back needed nothing here: the picture beside the camera's shutter opens Gallery through `local.gallery.action.OPEN` with a `path`,
as Escale does.

Nothing has to be released at the same time: each app works without the other.

## Checked

`gradle :app:assembleDebug` builds (2026-12-30). The tests were not run on this branch: Maven Central limited Robolectric's Android from here.
They don't touch these lines, but run `gradle :app:testDebugUnitTest` once. No build of this branch ever ran
on a phone, so the button was never pressed. The other half, the photo opening from Camera, is in Camera and needs nothing of this branch.

## Phone tests

1. With Camera installed: Gallery's camera button opens it, and going back returns to Gallery with the new photo in it.
2. In Camera, touch the picture beside the shutter: that photo opens in Gallery, and back returns to the camera.
3. The folder Camera has the button, in its menu, and other folders don't.
4. With Camera disabled: the button opens the phone's own camera.
