# Bibliotica UI enhancement notes

This enhancement keeps the existing Kotlin + Jetpack Compose + Material 3 app structure and its current navigation, screens, data models, callbacks, Firebase repositories, and role model.

## Implemented in this pass

- Added 16 original, high-resolution fantasy marketplace illustrations as Android drawable assets.
- Added a reusable `StoreProductArtwork` composable with product-specific art, rarity-tinted glow, subtle floating motion, and reduced-motion support.
- Updated Market product cards to show illustrated product art, clearer rarity/ownership hierarchy, and existing prices, stock, and purchase callbacks.
- Updated Vault inventory cards and the mystery chest header to use the same product artwork while retaining the existing use/open callbacks.
- Enhanced creature idle motion with breathing, gentle sway, and reaction-aware scale feedback.
- Added subtle idle motion and aura breathing to dungeon boss illustrations.
- Preserved existing dark theme and reduced-motion preference plumbing.

## Verification limitation

A local `./gradlew assembleDebug` attempt could not start because the Gradle wrapper distribution was not cached and this environment could not reach `services.gradle.org` (`UnknownHostException`). Therefore this ZIP is source-modified but **not build-verified** here. Run the repository's GitHub Actions workflow or `./gradlew assembleDebug` in an environment with Gradle network access before installing or publishing.

## Style direction

The motion direction is inspired by the readable, bouncy feedback and energetic battle presentation of mobile strategy/creature-collection games. All generated item artwork and creature designs are original Bibliotica assets; no game-owned characters, UI artwork, or sprites are copied.
