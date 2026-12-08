# Design Rules — Apex Launcher

> **Agents and contributors: read this file before any UI/UX work in this repo.**
> Generated via `ui-android` skill. Updated: 2026-12-08

## Stack

- Jetpack Compose (BOM `2026.11.01`) + Material 3 Expressive (`material3:1.5.0`)
- Kotlin `2.4.21`, AGP `9.3.0`
- `minSdk = 26`, `targetSdk = 34`, `compileSdk = 37` (with API-guarded `DynamicColor` on `31+` and `PredictiveBackHandler` on `34+`)
- Mode: `bootstrap` (Apex Launcher Phase 1 tokens layered over Zalith 2 base)

## Aesthetic Anchors

- **Primary:** Material You (Android Expressive) — Gray & Dark Red (Crimson) brand palette (`ColorThemeType.APEX_CRIMSON`)
- **Brand Seed Colors:** Light Crimson `#9E1B32` / Dark Crimson Container `#8E0E24` + Charcoal Gray Surfaces `#121214`..`#36343A`

## Active Ban Patterns

1. **Generic gradient slop** — no decorative multi-stop brushes (purple→pink, indigo→purple, etc.)
2. **Lorem ipsum & filler copy** — no placeholder text, no generic CTAs (`"Get Started"`, `"Learn More"`, `"Click Here"`, `"Submit"`), sentence case on button labels
3. **Arbitrary values** — no raw `\d+\.dp`, `\d+\.sp`, or `Color(0x...)` outside `ui/theme/**` in Apex UI files
4. **Card-in-card nesting** — max 1 card level; do not mix `ElevatedCard` and `OutlinedCard` on one surface
5. **Decorative motion** — no `rememberInfiniteTransition` decoration loops; use `MotionTokens` and respect reduced motion

## Tokens — single source of truth

| Token | File |
|---|---|
| ColorScheme (light + dark) | `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/theme/Color.kt` |
| Theme wrapper | `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/theme/Theme.kt` |
| Typography | `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/theme/Type.kt` |
| Shapes | `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/theme/Shape.kt` |
| Spacing (`MaterialTheme.spacing`) | `ZalithLauncher/src/main/java/com/movtery/zalithlauncher/ui/theme/Spacing.kt` |
| Motion | `androidx.compose.material3.tokens.MotionTokens` / `MotionScheme.expressive()` |

## Project-wide Choices

- **Card variant:** `ElevatedCard`
- **Press feedback:** Material 3 built-in `ripple`
- **Density mode:** `balanced`
- **Dark theme:** `required` (Light & Dark parity; `DarkMode.FollowSystem` default)
- **Dynamic color:** `optional` (`APEX_CRIMSON` default brand preset; `DYNAMIC` selectable on Android 12+)
- **Icon family:** Material Symbols (`Outlined` unselected, `Filled` selected)

## Verification Command

```bash
./gradlew :ZalithLauncher:detektDesign :ZalithLauncher:lintDebug
```
