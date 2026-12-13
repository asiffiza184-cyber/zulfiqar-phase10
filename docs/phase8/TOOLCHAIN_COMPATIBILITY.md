# Phase 8 — Android toolchain compatibility

The prior project used AGP 9.5.3, Gradle 9.8.2, and Kotlin Gradle Plugin / Compose compiler plugin 2.4.20. Official compatibility tables did not show that combination inside Kotlin 2.4.20's fully supported range: Kotlin 2.4.20 is fully supported through Gradle 9.7.0 and AGP 9.3.1.

The project is now pinned to:

| Component | Version | Reason |
|---|---:|---|
| JDK | 17 | Required baseline for the selected AGP/KSP setup |
| Android Gradle Plugin | 9.3.1 | Supports API level 37; AGP 9.3 requires Gradle 9.5.0+ |
| Gradle wrapper | 9.7.0 | Meets AGP 9.3 minimum and remains inside Kotlin 2.4.20's fully supported Gradle range |
| Kotlin / Compose compiler plugin | 2.4.20 | Selected Kotlin compiler line |
| KSP | 2.3.12 | Supports KGP 2.3.20–2.4.x, AGP 8.13+, and Gradle 8.13+ |
| Room | 2.8.5 | Room runtime/compiler version is aligned |
| Compile SDK | 37 | Supported by AGP 9.3 |

Official references (checked 9 December 2026):

- Android Gradle Plugin compatibility and API-level support: https://developer.android.com/build/releases/about-agp
- AGP 9.3 release notes: https://developer.android.com/build/releases/agp-9-3-0-release-notes
- Kotlin 2.4.20 Gradle compatibility: https://kotlinlang.org/docs/whatsnew2420.html
- Kotlin Gradle Plugin compatibility table: https://kotlinlang.org/docs/gradle-configure-project.html
- KSP compatibility requirements: https://kotlinlang.org/docs/ksp-overview.html
- Room release notes: https://developer.android.com/jetpack/androidx/releases/room

This is a compatibility-based configuration choice, not a claim that the project compiled in this preparation environment. A real Gradle/KSP build is still required and is automated in `.github/workflows/android-ci.yml`.
