# No Media Toggle  <!-- omit in toc -->

A small Android app that hides or shows the media in a folder by adding or removing its `.nomedia` file.

- [Features](#features)
- [Requirements](#requirements)
- [Build](#build)
  - [GitHub Actions](#github-actions)
  - [Android Studio](#android-studio)
- [Usage](#usage)
- [Limitations](#limitations)


## Features

- Pick folders with the system folder picker.
- Switch **Active**: creates `.nomedia` in the folder.
- Switch **Inactive**: deletes `.nomedia` if it exists.
- Remembers the selected folders between launches.
- Uses the Storage Access Framework, so no all-files access permission is needed.

## Requirements

- Android 8.0 (API 26) or later.

## Build

### GitHub Actions

Every push runs the **Build APK** workflow. It can also be started manually from the **Actions** tab. Download `NoMediaToggle-apk` from the run's **Artifacts** section and install `app-debug.apk` on your device.

### Android Studio

Open the project, wait for Gradle sync, then run the `app` configuration.

## Usage

1. Tap **Choose folder** and grant access.
2. Turn the switch on to hide media, or off to show it again.
3. Tap **Remove** to drop a folder from the list. This does not change any files.

## Limitations

- On Android 11 and later, the storage root, the `Download` root and `Android/data` cannot be selected.
- Some system folders, such as `DCIM` and `Pictures`, may reject or ignore `.nomedia`.
- Gallery apps may take a while to reflect changes. Restarting the gallery app or the device can help.