# Gallery Cleaner — Product & Build Plan

A swipe-to-clean gallery app for Android, in the spirit of "Sponge – Gallery Cleaner" (com.prismtree.sponge), with an original Material 3 UI, rich motion, and extra features.

## 1. What the reference app does (from its Play Store listing)

| Area | Behaviour |
|---|---|
| Core loop | Swipe to remove unwanted photos/videos, one at a time ("gamified") |
| Resume | Remembers where you stopped in each cleaning session |
| Organise by | Month or album, shown as a checklist you tick off |
| Move while swiping | Send a photo/video to a chosen folder instead of deleting |
| Random mode | Surprise/shuffled order |
| Sort | Size, date, name |
| Privacy | On-device only, no uploads, no personal data collected |
| Monetisation | Free with in-app purchases (4.5★, 5L+ installs) |

Your version should match all of this, then differentiate on **UI/motion quality** and **smarter features** (section 4).

## 2. Tech stack

- **Language / UI:** Kotlin + Jetpack Compose, Material 3 (with Material 3 Expressive components/motion where stable), dynamic colour (Material You), light/dark/AMOLED.
- **Architecture:** single-activity, MVVM + unidirectional state (`StateFlow`), Hilt for DI, Navigation Compose (type-safe routes) with predictive back.
- **Media access:** `MediaStore` queries (paged), Android 13+ `READ_MEDIA_IMAGES/VIDEO`, Android 14 partial access (`READ_MEDIA_VISUAL_USER_SELECTED`) handled gracefully.
- **Images / video:** Coil 3 (incl. video frame thumbnails), Media3 ExoPlayer for video cards.
- **Local data:** Room (sessions, decisions, stats, hashes), DataStore (settings).
- **Background work:** WorkManager (indexing, duplicate scan, reminders).
- **On-device ML / analysis:** perceptual hashing (dHash/pHash) for duplicates; blur score via Laplacian variance; optional ML Kit image labelling later. No network needed.
- **Billing:** Play Billing Library (premium unlock, one-time + optional yearly).
- **Min SDK:** 26 (covers ~95%+ devices); target latest. Scoped-storage paths differ for API 26–29, 30+, so abstract behind a `MediaRepository`.
- **Quality:** Baseline Profiles + Macrobenchmark (smooth swiping is the product), Compose previews/screenshot tests, JUnit + Turbine for ViewModels.

## 3. Critical technical decisions

1. **Deletion model — never delete on swipe.** Swipe moves an item into an in-app *"Review pile"*. Items are only removed when the user confirms a batch.
   - API 30+: `MediaStore.createTrashRequest` (recoverable for ~30 days, safest) or `createDeleteRequest` (permanent); one system dialog per batch, not per photo.
   - API 26–29: `RecoverableSecurityException` flow / direct delete with legacy permission.
   - Gives free **Undo** and makes swipes instant and safe.
2. **Move to folder:** `createWriteRequest` + update `RELATIVE_PATH` (API 30+); copy+delete fallback on older versions. Batch these too.
3. **Resume state:** persist `(scope, sortOrder, lastItemId, decisions)` in Room, keyed by month/album/mode. Re-resolve by MediaStore ID so it survives new photos being added.
4. **Performance budget:** card stack renders max 3 items; pre-decode next 2 bitmaps at screen size (never full-res); 60/120 fps swipe with no allocation in gesture path. Measure with Macrobenchmark.
5. **Privacy:** no `INTERNET` permission in the free flavour if possible (a strong, verifiable selling point); ads/analytics are the thing to avoid. Billing needs network, so keep it in a separate `premium` flavour or accept the permission and document it clearly.

## 4. Feature set

### MVP (v1.0)
- **Onboarding** with animated intro + permission request (rationale screen, handles partial-access).
- **Home dashboard:** storage reclaimed, items cleaned, streak, quick-start cards (Continue / Random / By month / By album).
- **Swipe cleaner:**
  - Swipe left = delete (to review pile), right = keep, up = move to folder, down/tap = skip / details.
  - Buttons for accessibility + one-handed use; haptics; undo (snackbar + button).
  - Photo zoom (pinch/double-tap), video play inline, show size/date/album.
- **Month & album checklists** with progress rings; completed ones get checked off.
- **Modes:** Chronological, Random, Largest-first, Oldest-first, by name.
- **Review pile** screen: grid, tap to rescue items, "Delete N items · free X MB" confirm button.
- **Move-to-folder** picker with recent folders + create new folder.
- **Resume** everywhere.
- **Settings:** theme, haptics, swipe-direction mapping, trash vs. permanent delete, reminders.
- **Free/premium split** (see section 7).

### v1.x (differentiators)
- **Smart suggestions:** screenshots, duplicates & near-duplicates, blurry shots, big videos, WhatsApp/Telegram media — each as a one-tap "clean this category" flow (reuses the same swipe UI or a bulk grid).
- **Duplicate/similar groups:** pick best of group (auto-highlight sharpest/largest).
- **Stats & achievements:** MB freed over time chart, streaks, badges, weekly summary.
- **Home-screen widget** (Glance): "Clean 10 photos" + storage freed.
- **Reminders:** gentle weekly nudge via WorkManager.
- **Favourites / Vault-lite:** "Keep forever" marking excluded from future sessions.
- **Share-sheet / quick actions:** share, edit-in-place from the card.
- **Tablet / foldable layouts** (window size classes) and Wear/quick-settings tile only if time permits.

## 5. UI & motion design (Material 3, "very interactive")

**Design language:** Material 3 + Material You dynamic colour, large rounded shapes (28dp cards), expressive type scale, tonal surfaces, edge-to-edge with proper insets, predictive back.

**Signature interactions**
| Interaction | Motion spec |
|---|---|
| Card swipe | Follows finger with rotation proportional to drag (±12°), spring-back on cancel (`spring(dampingRatio=0.7, stiffness=Medium)`), fling-out on velocity threshold |
| Intent feedback | Edge glow + icon (trash / heart / folder) scales and fades in as drag crosses threshold; haptic tick at threshold, stronger on commit |
| Stack | Cards behind scale 0.95/0.90 and translate up; promote with spring as top card leaves |
| Undo | Card flies back from where it left with reverse spring |
| Category → session | Shared-element transition from the month/album tile into the swipe screen (Compose shared transitions) |
| Progress | Animated progress ring / linear indicator, number counters that roll (`AnimatedContent` with slide) |
| Completion | Confetti/sparkle burst + "X MB freed" count-up, checklist tile morphs to a checked state |
| Review pile confirm | Items shrink-and-fly into a "trash" FAB, bar animates storage freed |
| Lists | `animateItemPlacement`, staggered enter animations, skeleton shimmer while MediaStore loads |
| Navigation | Bottom `NavigationBar` (Home · Library · Stats · Settings) with animated indicator; container transforms for detail views |

**Rules:** respect "Remove animations" system setting, keep every animation interruptible (use `Animatable`/springs, not fixed tweens), and keep all gestures also available as tap targets.

**Screens:** Splash → Onboarding → Home → Library (Months / Albums / Smart) → Swipe session → Review pile → Move-to-folder sheet → Stats → Settings → Paywall.

> Tip: sketch Home, Swipe session and Review pile in Figma first (a Figma connector is available in this environment but needs sign-in) — or go straight to Compose previews; the swipe screen is the one to prototype in code early.

## 6. Roadmap

| Phase | Weeks | Outcome |
|---|---|---|
| 0. Setup | 0.5 | Android Studio project, module layout, theme (M3 + dynamic colour), CI, lint/detekt |
| 1. Media layer | 1 | Permissions flow, `MediaRepository` (paged query, buckets, months), Room schema, scoped-storage delete/move spikes on API 29, 30, 33, 34 |
| 2. Swipe prototype | 1.5 | Card stack, gestures, springs, haptics, undo, image+video — hit 60 fps on a mid-range device **before** building more |
| 3. Sessions & library | 1.5 | Month/album checklists, sort modes, random mode, resume, move-to-folder |
| 4. Review pile & safe delete | 1 | Batch trash/delete, rescue, storage-freed counter, edge cases (items deleted externally, permission revoked) |
| 5. Home, stats, polish | 1.5 | Dashboard, shared-element transitions, completion celebrations, onboarding, settings, dark/AMOLED, accessibility pass |
| 6. Smart cleaning | 2 | Screenshots/big files first, then duplicates (hashing in WorkManager), blur detection |
| 7. Monetisation & release prep | 1 | Play Billing, paywall, widget/reminders, baseline profiles, Play listing assets, privacy policy + Data Safety form |
| 8. Beta → launch | 2 | Closed test (≥12 testers for 14 days is required for new personal dev accounts), crash/ANR fixes, staged rollout |

Roughly **10–12 weeks solo part-time-to-full-time**; MVP usable after phase 4 (~5.5 weeks).

## 7. Monetisation (suggestion)

- **Free:** full swipe cleaning, albums/months, undo, review pile — enough to be genuinely useful and earn ratings.
- **Premium (one-time or yearly):** smart suggestions (duplicates/blurry), stats history, widget, custom themes/swipe packs, bulk operations.
- No ads, no tracking — the privacy story is your best differentiator against competitors that upload or show ads.

## 8. Risks & mitigations

| Risk | Mitigation |
|---|---|
| Scoped-storage differences across OS versions | Isolate in `MediaRepository`, test matrix API 26/29/30/33/34/35 on emulators + 1 real device |
| Janky swipe on low-end phones | Downsampled bitmaps, 3-card cap, Baseline Profiles, benchmark early |
| Accidental data loss | Review pile + system trash (not permanent) by default, undo, confirm dialog with count/size |
| Play policy: photo/video permission | Use only `READ_MEDIA_*` with clear rationale; avoid `MANAGE_EXTERNAL_STORAGE`; Data Safety = "no data collected" |
| Copying the reference app | Original name, icon, copy, art, UI and feature naming; reproduce only the *idea* (swipe-to-clean), not assets or wording |
| Duplicate scan is slow/battery heavy | Incremental hashing in WorkManager on charge + idle, cache hashes by MediaStore ID + date_modified |

## 9. Suggested project structure

```
app/                      # Application, navigation, DI wiring
core/designsystem/        # Theme, colour, typography, shared components, motion specs
core/media/               # MediaRepository, MediaStore queries, delete/move
core/data/                # Room, DataStore, repositories
feature/home/
feature/library/          # months, albums, smart categories
feature/swipe/            # card stack, gestures, session logic
feature/review/           # review pile + batch actions
feature/stats/
feature/settings/
feature/premium/          # billing + paywall
```

## 10. Next steps

1. Decide name + package ID (e.g. `com.yourname.<appname>`) and pick the app's visual identity (colour seed, icon concept).
2. Scaffold the Compose project (phase 0) and build the **swipe-card prototype** (phase 2) first — it determines whether the app feels great.
3. Then proceed in roadmap order.
