# VOID ADB BLACK
Build Android APK via GitHub Actions. Original interface and implementation.
Features: RAM/storage/battery/temperature dashboard, safe Android settings shortcuts, Shizuku permission check and reversible animation-scale profiles. No module channel, no forced CPU/GPU clocks, no indiscriminate process killing.

Build note: AndroidX is enabled in `gradle.properties` for the Shizuku API dependency.

Build configuration updated for Shizuku API minSdk 24.


Build update: Shizuku commands now execute through a dedicated UserService.
