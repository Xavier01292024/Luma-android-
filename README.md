# Luma Buddy for Android

Luma Buddy 0.6.47 is the ARM64 build for the Galaxy A17. The app has a local chat and coding workspace. Its Termux tools connect to the separate Termux app through Android's RUN_COMMAND integration.

## Install and connect Termux

Install the signed APK from the GitHub release or use the APK included in the release bundle.

1. In Luma, open **Settings → Advanced → App permissions & access → Connect to Termux → Android App info**.
2. In Android's **Permissions** screen, allow **Run commands in Termux**. Some Android builds list it under **Additional permissions**.
3. In Termux, set `allow-external-apps=true` in `~/.termux/termux.properties` and run `termux-reload-settings`.

[Official Termux integration guide](https://github.com/termux/termux-app/wiki/RUN_COMMAND-Intent)

## Build from this snapshot

The source snapshot includes the editable Java changes, surviving legacy bytecode in Smali, Android resources, and packaging scripts. `Luma-Runtime-Payload.zip` supplies the ARM64 inference libraries, the compiler dex and Java API stubs, and MicroPython assets from the earlier Luma package. The original native runtime source is unavailable in this workspace.

Use Linux with Java 21, Python 3.11+, and `zip`. Set up a directory containing Android AAPT2, the Android 34 API JAR named `api34.jar`, Eclipse ECJ 3.37.0 named `ecj.jar`, and R8 8.6.17 named `r8.jar`. Put Smali/Baksmali 2.5.2, apksig, and their library dependencies in its `usr/share/java` subdirectory. Use absolute paths for the tools, runtime archive, and optional build directory.

```sh
export LUMA_TOOLS=/absolute/path/to/tools
export LUMA_RUNTIME=/absolute/path/to/Luma-Runtime-Payload.zip
./build/build.sh
```

The unsigned APK is written to `.build/unsigned.apk`. For installation, sign it with your Android release key using `apksigner`. An in-place update requires the same signing certificate as the app currently installed.
