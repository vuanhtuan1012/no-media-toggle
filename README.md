# NoMedia Toggle  <!-- omit in toc -->

A mini Android app that hides or shows the media in a folder.

This app is a product of **vibe coding with [Claude](https://claude.ai)**.

<p align="center">
  <img src="docs/screenshot-visible.png" alt="Illustration with all media visible" width="240">
  <img src="docs/screenshot.png" alt="Illustration of the NoMedia Toggle main screen" width="240">
  <img src="docs/screenshot-show-all.png" alt="Illustration of the Show all confirmation" width="240">
</p>

- [Highlights](#highlights)
- [Install](#install)
- [Usage](#usage)
- [Limitations](#limitations)


## Highlights

- **No permissions requested.** The app can only access the folders you pick with the system folder picker.
- **No background activity.** It has no services or scheduled jobs and works only while you use it.
- **Simple.** One screen, one switch per folder.
- **Hide all / Show all** in one tap, with a confirmation before showing.
- **Check for updates** opens the latest release in your browser.

## Install

Download the latest APK from the [Releases](../../releases) page and open it on your device. Android may ask you to allow installs from this source. Requires Android 8.0 or later.

## Usage

1. Tap **+ Add folder**, choose a folder and allow access.
2. Turn the switch on to hide its media, or off to show it again.
3. Use **Hide all** or **Show all** to change every folder at once.
4. Tap the download icon in the header to check for a new version.
5. Tap **×** to remove a folder from the list. This does not change any files.

## Limitations

- On Android 11 and later, the storage root, the `Download` root and `Android/data` cannot be selected.
- Media in some system folders, such as `DCIM` and `Pictures`, may remain visible.
- Gallery apps may take a while to reflect changes.
