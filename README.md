# DECCAN CITY — Android

Android 43 brings the original Jubilee Release 41 web game into the offline
Android app. The application ID remains `in.theveter.deccancity`.
The previous v37 standalone HTML and its control patch are retained for reference.

## Install

Get the APK from the repository's [Releases](https://github.com/harshith934764-dev/deccan-city-android/releases).
The CI build is debug-signed; a prior independently debug-signed APK may have to
be uninstalled to install it. Uninstalling clears local saves. Back up progress
before uninstalling. Physical device performance has not been measured.

## This build

- Independent lightweight map mode with six locations, walking/driving, and separate
  local saves. Use this option first on a phone that crashes during 3D loading.
- 30-second engine startup watchdog, five additional map locations, regional stamps,
  15 personal story itineraries, offline best-five Orbit Road results and new paints.
- 113 automated checks passed locally; physical phone launch and FPS remain untested.


- Six new playable adults: Dev, Sana, Nikhil, Priya, Imran and Leela.
- Distinct portrait textures, outfits and pedestrian identities, mobile
  roster selector, and unchanged original save IDs. All 15 characters
  can be backed up and restored.

- Driving school: three untimed driving checkpoints and a ₹350 in-game reward.
- Landmark passport: six collectible destinations and a completion bonus.
- Portable, validated save backups available on the title screen. Copy saves
  before reinstalling; import on compatible browser or Android editions.

- Native lightweight launcher with Compatibility 3D, Standard 3D, and Safe 2D.
  The WebView starts only after a mode is selected; 3D initializes only
  after the game lobby is tapped.
- WebView renderer crash recovery returns to the launcher instead of killing
  the game, with preserved save storage. Local JavaScript MIME types are explicit.
- 105 automated game checks passed locally. Browser preview verified the full
  15-character roster, new models, selection and checkpoint save. The prior Android emulator run
  timed out provisioning the SDK before installation. The separate emulator
  smoke job is available on manual workflow runs when virtualization is available.
  The original phone crash is not confirmed fixed until device testing.

- Three adaptive resident detail levels keep full detail near the camera and
  in character preview. The medium tier reduces resident mesh triangles by
  approximately 28–31% in the sampled models.
- Improved original face proportions, animated skin illumination, refined
  turning and idle poses, adaptive weather/reflections, and a corrected camera
  when restoring saved checkpoints. Previous release checks also passed.

- Original Hyderabad-inspired city, 15 characters, 18 vehicle choices, existing
  careers, metro, garages, stories, gardens, weather and save slots.
- Adjustable thumb sensitivity and control size, independent simultaneous touch
  inputs, faster 360-degree movement, improved camera after entering/exiting
  and resetting vehicles, camera recentering and adaptive graphics.
- Neighborhood Explorer mission and checkpoint recovery.
- Local bundled game files, fullscreen Android WebView with a secure local
  asset origin, no external network permission. A best-effort migration copies
  compatible checkpoint data from the old file origin on in-place upgrades.
  Debug signature changes or uninstalling prevent that migration.
- 60 FPS is a graphics target, not a guarantee. Select Automatic or Low if
  necessary. Test gameplay on a physical phone before distributing widely.

## Build

`.github/workflows/android.yml` verifies the committed source archive checksum,
runs the full Node test suite, builds the original Vite project, packages assets
into the app, verifies the APK signature and byte-compares every bundled asset.
The ZIP contains editable source, original assets, tests, and documentation.

Browser edition: https://deccan-city-jubilee.glacialthistle256.chatgpt.site/
