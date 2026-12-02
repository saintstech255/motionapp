# Motion

Offline-first GPS fitness tracker: Kotlin, Jetpack Compose, Hilt, Room, Foreground Service, Google Maps (dark).

## Run it
1. Open this folder in Android Studio and let Gradle sync (accept the AGP upgrade prompt if offered).
2. Get a Maps SDK for Android key (Google Cloud Console -> enable "Maps SDK for Android").
3. Add to `local.properties` (Android Studio created this file; it is git-ignored):
       MAPS_API_KEY=your_key_here
4. Run on a real phone (GPS + foreground service behave best off the emulator).

## Layout
- `domain/`   models, repository interface, use cases, GhostRacer, BadgeEngine (pure Kotlin)
- `data/`     Room entities (WorkoutSession, GPSPoint), DAO, database, repository impl
- `tracking/` LocationService, AudioCoach, TrackingStateHolder (service -> ViewModel bridge)
- `ui/`       theme, navigation, dashboard, summary + share card

## v2 changes
- Share-card export no longer uses GraphicsLayer.toImageBitmap(); it is drawn with android.graphics (ShareCardRenderer).
- Glass UI + 4 switchable styles (Burgundy Glow default) in ui/theme/Theme.kt and ui/components/.
- Onboarding / ProfileSettingsScreen: male or female avatar, name, style picker (applies instantly).
- Dashboard: health score ring, metric cards, avatar header; live workout mode with map card.
- Delete if present from v1: ui/navigation/PulseNavGraph.kt (replaced by MotionNavGraph.kt).
