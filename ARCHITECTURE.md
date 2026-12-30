# RAN Trainer — System Architecture

## 1. Architectural Overview

RAN Trainer is an offline-first Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, **Clean Architecture**, and **MVVM + Unidirectional Data Flow (UDF)**.

```
+-----------------------------------------------------------------------+
|  presentation/   (Jetpack Compose Screens, Components, ViewModels)    |
|  - Observes StateFlow<UiState>                                        |
|  - Dispatches UiEvent / Intent to ViewModels                          |
|  - Emits one-shot UiEffect via Channel/SharedFlow                     |
+-----------------------------------+-----------------------------------+
                                    | depends on
                                    v
+-----------------------------------------------------------------------+
|  domain/         (Pure Kotlin — Zero Android Framework Dependencies)  |
|  - model/        Immutable domain models & enums                      |
|  - repository/   Persistence & platform port interfaces               |
|  - generator/    MatrixGenerator contract & balanced RAN/RAS engine   |
|  - timer/        TimeProvider & SessionTimer state machine            |
|  - analytics/    SessionMetricsCalculator, StreakCalculator, etc.     |
|  - usecase/      Focused business use cases                           |
+-----------------------------------^-----------------------------------+
                                    | implements
+-----------------------------------+-----------------------------------+
|  data/           (Android & IO Implementations)                       |
|  - local/db/     Room Database, Entities, DAOs, TypeConverters        |
|  - local/prefs/  Jetpack DataStore Preferences                        |
|  - repository/   Repository implementations + built-in presets        |
|  - export/       RFC 4180 CSV exporter & cache file writer            |
|  - audio/        Optional local MediaRecorder implementation          |
|  - timer/        AndroidTimeProvider (SystemClock.elapsedRealtime)    |
+-----------------------------------------------------------------------+
|  di/             Koin Modules wiring domain, data, and ViewModels     |
+-----------------------------------------------------------------------+
```

### Dependency Rule
- `domain` has **zero** Android SDK dependencies (pure Kotlin + `kotlinx.coroutines`).
- `data` implements `domain.repository`, `domain.timer.TimeProvider`, and platform ports.
- `presentation` depends on `domain` (models, use cases, repositories) and never imports Room entities or DataStore directly.
- `di` wires concrete implementations from `data` to `domain` interfaces and registers `presentation` ViewModels.

---

## 2. Exact Package Layout

Root package: `com.example.ran_training`

```text
app/src/main/java/com/example/ran_training/
├── RanTrainerApplication.kt          # Initializes Koin
├── MainActivity.kt                   # Single-Activity Compose host + Navigation
├── di/
│   ├── DomainModule.kt               # MatrixGenerator, SessionTimer factory, Calculators, UseCases
│   ├── DataModule.kt                 # Room DB, DAOs, DataStore, Repositories, TimeProvider, Exporter, Audio
│   └── PresentationModule.kt         # Koin viewModel { ... } definitions
├── domain/
│   ├── model/
│   │   ├── StimulusCategory.kt
│   │   ├── TrainingMode.kt
│   │   ├── StroopInstruction.kt
│   │   ├── StimulusLanguage.kt
│   │   ├── ColorPaletteType.kt
│   │   ├── TimerMode.kt
│   │   ├── StimulusColor.kt
│   │   ├── StimulusObject.kt
│   │   ├── StimulusItem.kt
│   │   ├── CustomStimulusSet.kt
│   │   ├── MatrixConfig.kt
│   │   ├── MatrixCell.kt
│   │   ├── RanMatrix.kt
│   │   ├── SessionRecord.kt
│   │   ├── UserProfile.kt
│   │   ├── UserPreferences.kt
│   │   ├── SessionAnalytics.kt
│   │   ├── StreakInfo.kt
│   │   └── SessionFilter.kt
│   ├── repository/
│   │   ├── SessionRepository.kt
│   │   ├── ProfileRepository.kt
│   │   ├── PreferencesRepository.kt
│   │   ├── StimulusPresetRepository.kt
│   │   ├── CsvExporter.kt
│   │   └── AudioRecorder.kt
│   ├── generator/
│   │   ├── MatrixGenerator.kt
│   │   └── DefaultMatrixGenerator.kt
│   ├── timer/
│   │   ├── TimeProvider.kt
│   │   └── SessionTimer.kt
│   ├── analytics/
│   │   ├── SessionMetricsCalculator.kt
│   │   ├── AnalyticsAggregator.kt
│   │   └── StreakCalculator.kt
│   └── usecase/
│       ├── GenerateMatrixUseCase.kt
│       ├── SaveSessionUseCase.kt
│       ├── GetDashboardSummaryUseCase.kt
│       └── ExportSessionsCsvUseCase.kt
├── data/
│   ├── local/
│   │   ├── db/
│   │   │   ├── RanDatabase.kt
│   │   │   ├── RanTypeConverters.kt
│   │   │   ├── entity/
│   │   │   │   ├── ProfileEntity.kt
│   │   │   │   ├── SessionEntity.kt
│   │   │   │   └── CustomStimulusSetEntity.kt
│   │   │   └── dao/
│   │   │       ├── ProfileDao.kt
│   │   │       ├── SessionDao.kt
│   │   │       └── CustomStimulusSetDao.kt
│   │   └── prefs/
│   │       ├── PreferencesKeys.kt
│   │       └── DataStorePreferencesRepository.kt
│   ├── repository/
│   │   ├── RoomSessionRepository.kt
│   │   ├── RoomProfileRepository.kt
│   │   └── DefaultStimulusPresetRepository.kt
│   ├── export/
│   │   └── AndroidCsvExporter.kt
│   ├── audio/
│   │   └── AndroidAudioRecorder.kt
│   └── timer/
│       └── AndroidTimeProvider.kt
├── presentation/
│   ├── navigation/
│   │   ├── RanDestinations.kt
│   │   └── RanNavGraph.kt
│   ├── components/                   # Reusable Material 3 UI components & stimulus renderers
│   ├── home/                         # HomeScreen + HomeViewModel + HomeUiState
│   ├── setup/                        # SessionSetupScreen + SessionSetupViewModel
│   ├── training/                     # TrainingScreen + TrainingViewModel (fullscreen matrix + timer)
│   ├── summary/                      # SessionSummaryScreen + SessionSummaryViewModel
│   ├── progress/                     # ProgressScreen + ProgressViewModel (charts, history, CSV export)
│   ├── profiles/                     # ProfilesScreen + ProfilesViewModel
│   └── settings/                     # SettingsScreen + SettingsViewModel
└── ui/theme/                         # Material 3 Theme, Color, Typography (CVD-safe & High Contrast support)
```

---

## 3. Room Database Schema

Database class: `RanDatabase` (`version = 1`, `exportSchema = true`, schema exported to `app/schemas/`).

### Table 1: `profiles`
| Column | SQL Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT` | Unique learner profile ID |
| `name` | `TEXT` | `NOT NULL` | Display name |
| `avatar_color_hex` | `INTEGER` | `NOT NULL` | ARGB color long for avatar badge |
| `age_group` | `TEXT` | `NULLABLE` | Optional age band (e.g., "6–8", "Adult") |
| `notes` | `TEXT` | `NOT NULL DEFAULT ''` | Clinician/parent notes |
| `created_at_epoch_ms` | `INTEGER` | `NOT NULL` | Creation timestamp (UTC ms) |
| `is_default` | `INTEGER` | `NOT NULL DEFAULT 0` | Boolean flag for default profile |

**Indices**: `idx_profiles_is_default` on `(is_default)`.

### Table 2: `sessions`
| Column | SQL Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT` | Unique session ID |
| `profile_id` | `INTEGER` | `NOT NULL`, `FOREIGN KEY -> profiles(id) ON DELETE CASCADE` | Owning learner profile |
| `timestamp_epoch_ms` | `INTEGER` | `NOT NULL` | Session completion UTC epoch ms |
| `category` | `TEXT` | `NOT NULL` | `StimulusCategory` enum name |
| `training_mode` | `TEXT` | `NOT NULL` | `TrainingMode` enum name |
| `language` | `TEXT` | `NOT NULL` | `StimulusLanguage` enum name |
| `rows` | `INTEGER` | `NOT NULL` | Matrix row count |
| `columns` | `INTEGER` | `NOT NULL` | Matrix column count |
| `total_items` | `INTEGER` | `NOT NULL` | `rows * columns` |
| `completed_items` | `INTEGER` | `NOT NULL` | Items named before completion/stop |
| `duration_ms` | `INTEGER` | `NOT NULL` | Active naming duration in ms (excludes pauses) |
| `error_count` | `INTEGER` | `NOT NULL` | Recorded naming errors |
| `self_correction_count` | `INTEGER` | `NOT NULL DEFAULT 0` | Self-corrected slips |
| `items_per_second` | `REAL` | `NOT NULL` | `completedItems / (durationMs / 1000.0)` |
| `avg_time_per_item_ms` | `REAL` | `NOT NULL` | `durationMs / completedItems` |
| `accuracy_percent` | `REAL` | `NOT NULL` | `((completedItems - errorCount) / completedItems) * 100` clamped to `[0, 100]` |
| `matrix_seed` | `INTEGER` | `NOT NULL` | Seed used to generate the matrix (for "Repeat Same Matrix") |
| `timer_mode` | `TEXT` | `NOT NULL` | `TimerMode` enum name |
| `stroop_instruction` | `TEXT` | `NULLABLE` | `StroopInstruction` enum name (non-null for Stroop) |
| `notes` | `TEXT` | `NOT NULL DEFAULT ''` | Post-session notes |
| `audio_file_path` | `TEXT` | `NULLABLE` | Optional app-private audio recording path |

**Indices**:
- `idx_sessions_profile_timestamp` on `(profile_id, timestamp_epoch_ms DESC)` — fast history & streak queries.
- `idx_sessions_profile_category_mode` on `(profile_id, category, training_mode, total_items)` — fast personal-best & filtered analytics lookups.

### Table 3: `custom_stimulus_sets`
| Column | SQL Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT` | Unique custom set ID |
| `profile_id` | `INTEGER` | `NULLABLE`, `FOREIGN KEY -> profiles(id) ON DELETE SET NULL` | Optional owning profile (`NULL` = shared across profiles) |
| `name` | `TEXT` | `NOT NULL` | User-defined set name |
| `category` | `TEXT` | `NOT NULL` | `StimulusCategory` enum name |
| `language` | `TEXT` | `NOT NULL` | `StimulusLanguage` enum name |
| `items_serialized` | `TEXT` | `NOT NULL` | Unit-separator (`\u001F`) delimited list of stimulus strings |
| `created_at_epoch_ms` | `INTEGER` | `NOT NULL` | Creation timestamp (UTC ms) |

**Indices**:
- `idx_custom_sets_profile` on `(profile_id)`.

### Migration Strategy
- Schema JSON snapshots are exported via KSP (`room.schemaLocation = "$projectDir/schemas"`).
- All schema changes from `version 1 -> N` MUST use explicit `Migration(from, to)` objects tested with `MigrationTestHelper` (`room-testing`).
- Destructive fallback is **never** enabled in production builds to protect longitudinal clinical/training history.

---

## 4. DataStore Preference Keys

Backed by `preferencesDataStore(name = "ran_trainer_prefs")`:

| Key Name | Type | Default |
| :--- | :--- | :--- |
| `active_profile_id` | `Long` | `1L` |
| `language` | `String` (`StimulusLanguage`) | `"EN"` |
| `color_palette` | `String` (`ColorPaletteType`) | `"STANDARD"` |
| `default_category` | `String` (`StimulusCategory`) | `"LETTERS"` |
| `default_training_mode` | `String` (`TrainingMode`) | `"STANDARD_RAN"` |
| `default_rows` | `Int` | `5` |
| `default_columns` | `Int` | `10` |
| `default_stimulus_set_size` | `Int` | `5` |
| `default_timer_mode` | `String` (`TimerMode`) | `"STOPWATCH"` |
| `default_countdown_sec` | `Int` | `60` |
| `default_stroop_instruction` | `String` (`StroopInstruction`) | `"NAME_INK_COLOR"` |
| `avoid_vertical_adjacency` | `Boolean` | `false` |
| `show_timer_during_session` | `Boolean` | `true` |
| `haptic_feedback_enabled` | `Boolean` | `true` |
| `sound_cues_enabled` | `Boolean` | `false` |
| `keep_screen_on` | `Boolean` | `true` |
| `font_scale_factor` | `Float` | `1.0f` |
| `dark_theme_override` | `String` (`"SYSTEM"`, `"DARK"`, `"LIGHT"`) | `"SYSTEM"` |
| `high_contrast_ui` | `Boolean` | `false` |
| `onboarding_completed` | `Boolean` | `false` |

---

## 5. Matrix Generation Algorithm (RAN / RAS / Stroop / Mix)

Implemented by `DefaultMatrixGenerator : MatrixGenerator`.

### 5.1 Reproducibility & Seeding
- If `config.seed != null`, `val seed = config.seed`; otherwise generate a seed from `kotlin.random.Random.nextLong()`.
- All randomness uses a single `kotlin.random.Random(seed)` instance so "Repeat Same Matrix" reproduces the exact cell layout bit-for-bit.

### 5.2 Exact Uniform Frequency Distribution
Given `N = rows * columns` total cells and a stimulus pool `P` of size `K` (`K >= 2`):
- Base quota per stimulus: `q = N / K`, remainder `r = N % K`.
- Shuffle a copy of `P` with `random` to pick `r` stimuli that receive `q + 1` occurrences; the remaining `K - r` stimuli receive `q` occurrences.
- Guarantee: `max(count) - min(count) <= 1` across the entire matrix.

### 5.3 Mode-Specific Pool Construction
1. **STANDARD_RAN / ROW_BY_ROW / FOCUS_HIGHLIGHT**:
   - Uses `customPool` if supplied; otherwise fetches `config.stimulusSetSize` items from `StimulusPresetRepository` for `config.category` and `config.language`/`config.colorPalette`.
2. **RAS_ALTERNATING (Rapid Alternating Stimulus)**:
   - Draws balanced sub-pools from `config.rasCategories` (default: 2 categories such as Letters + Digits, or 3 categories such as Letters + Digits + Colors).
   - Cell `(row, col)` at linear index `i` is assigned to category `rasCategories[i % rasCategories.size]`, ensuring strict alternating category rhythm while maintaining uniform item distribution within each category and no same-item adjacency.
3. **STROOP**:
   - Fetches `K` `StimulusColor` items (`K >= 3` recommended, minimum 2).
   - Determines number of congruent cells `C = (N * config.stroopCongruencyRatio).roundToInt()`.
   - For incongruent cells, pairs `(wordColor, inkColor)` such that `wordColor.id != inkColor.id`, balancing ink color counts uniformly (`max - min <= 1`).
   - Adjacency constraint prevents consecutive cells from sharing the same `inkColor.id` **or** the same `wordColorId` (prevents priming/repetition artifacts).
4. **MIX**:
   - Combines balanced sub-pools from `config.mixCategories` into a unified pool `P`, then applies uniform distribution and adjacency constraints.

### 5.4 Adjacency Constraints & Backtracking with Deterministic Fallback
For each cell at linear index `i` (`row = i / cols`, `col = i % cols`):
- **Horizontal constraint (always enforced when `K >= 2`)**: `cell[i]` must not conflict with `cell[i - 1]` (within the same row, i.e., `col > 0`; and optionally across row wrap `col == 0` when `K >= 3` to prevent last-of-row repeating at first-of-next-row).
- **Vertical constraint (when `config.avoidVerticalAdjacency == true`)**: `cell[i]` must not conflict with `cell[i - cols]` (`row > 0`).

**Placement Strategy**:
1. **Greedy Most-Constrained-First (MRV) with Backtracking**:
   - Maintain remaining count `remaining[item]` for each pool item.
   - At index `i`, filter candidate items with `remaining[item] > 0` that satisfy horizontal (and vertical, if enabled) constraints.
   - Order candidates by highest `remaining[item]` descending (ties broken randomly using `random`) — this heuristic avoids getting trapped with an unplaceable surplus of one item at the end.
   - Recurse to `i + 1` with a strict node visit cap (`MAX_BACKTRACK_STEPS = 10_000`) to guarantee sub-millisecond worst-case runtime on mobile devices.
2. **Deterministic Fallback (if backtracking cap is hit on extreme edge configs, e.g., `K = 2` with vertical + horizontal constraints on odd columns)**:
   - Relax cross-row wrap first, then vertical constraint if mathematically unsatisfiable, and complete placement via a deterministic greedy pass followed by targeted non-adjacent swap repair so the generator **never hangs or throws**.

---

## 6. High-Precision Timer Design

Implemented by `SessionTimer` in `domain/timer/` using `TimeProvider`.

- **Monotonic Clock**: Uses `SystemClock.elapsedRealtime()` via `AndroidTimeProvider` (never `System.currentTimeMillis()`, preventing drift from NTP syncs, timezone changes, or user clock edits).
- **Pause Accumulation**:
  - State tracks: `accumulatedMs: Long`, `segmentStartMs: Long?`, `status: TimerStatus (IDLE, RUNNING, PAUSED, FINISHED)`.
  - On `start()`: `accumulatedMs = 0`, `segmentStartMs = timeProvider.elapsedRealtimeMs()`, `status = RUNNING`.
  - On `pause()`: `accumulatedMs += (timeProvider.elapsedRealtimeMs() - segmentStartMs)`, `segmentStartMs = null`, `status = PAUSED`.
  - On `resume()`: `segmentStartMs = timeProvider.elapsedRealtimeMs()`, `status = RUNNING`.
  - On `stop()`: flushes active segment into `accumulatedMs`, sets `status = FINISHED`, returns exact `elapsedMs`.
  - Live query `currentElapsedMs()`:
    ```kotlin
    when (status) {
        RUNNING -> accumulatedMs + (timeProvider.elapsedRealtimeMs() - (segmentStartMs ?: 0L))
        else -> accumulatedMs
    }
    ```
- **Countdown Mode**:
  - `remainingMs = (countdownDurationMs - currentElapsedMs()).coerceAtLeast(0L)`.
  - Automatically transitions to `FINISHED` when `remainingMs == 0L`.
- **Lifecycle Safety**:
  - Because `elapsedRealtimeMs()` is monotonic and anchored to `segmentStartMs`, brief UI recomposition stalls or configuration changes (rotation) introduce **zero** cumulative timer drift.
  - Backgrounding the app (`ON_STOP`) automatically triggers `pause()` in `TrainingViewModel` so idle background time never corrupts clinical speed metrics.

---

## 7. Dependency Injection Strategy (Koin)

Koin (`koin-android` + `koin-androidx-compose`) is used instead of Hilt to maintain full compatibility with AGP 9.5+ and Kotlin 2.2+ without legacy Gradle plugin bytecode transforms.

### Modules
1. **`dataModule`**:
   - `single { Room.databaseBuilder(androidContext(), RanDatabase::class.java, "ran_trainer.db").build() }`
   - `single { get<RanDatabase>().profileDao() }`
   - `single { get<RanDatabase>().sessionDao() }`
   - `single { get<RanDatabase>().customStimulusSetDao() }`
   - `single<TimeProvider> { AndroidTimeProvider() }`
   - `single<PreferencesRepository> { DataStorePreferencesRepository(androidContext()) }`
   - `single<ProfileRepository> { RoomProfileRepository(get(), get()) }`
   - `single<SessionRepository> { RoomSessionRepository(get()) }`
   - `single<StimulusPresetRepository> { DefaultStimulusPresetRepository(get()) }`
   - `single<CsvExporter> { AndroidCsvExporter(androidContext()) }`
   - `factory<AudioRecorder> { AndroidAudioRecorder(androidContext()) }`
2. **`domainModule`**:
   - `single<MatrixGenerator> { DefaultMatrixGenerator(get()) }`
   - `single { SessionMetricsCalculator() }`
   - `single { AnalyticsAggregator() }`
   - `single { StreakCalculator(get()) }`
   - `factory { SessionTimer(get()) }`
   - `factory { GenerateMatrixUseCase(get(), get()) }`
   - `factory { SaveSessionUseCase(get(), get()) }`
   - `factory { GetDashboardSummaryUseCase(get(), get(), get()) }`
   - `factory { ExportSessionsCsvUseCase(get(), get(), get()) }`
3. **`presentationModule`**:
   - `viewModel { HomeViewModel(get(), get(), get(), get()) }`
   - `viewModel { SessionSetupViewModel(get(), get()) }`
   - `viewModel { TrainingViewModel(get(), get(), get(), get(), get(), get()) }`
   - `viewModel { SessionSummaryViewModel(get(), get()) }`
   - `viewModel { ProgressViewModel(get(), get(), get(), get(), get()) }`
   - `viewModel { ProfilesViewModel(get(), get()) }`
   - `viewModel { SettingsViewModel(get(), get()) }`
