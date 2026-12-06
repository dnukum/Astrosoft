# Astrosoft UI Shell (`app.astrosoft.ui`)

## Overview
Top-level Swing application shell, action/command routing, window placement persistence, and coordinator for embedded views and modeless floating palettes. See [spec/UI_ARCHITECTURE.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/UI_ARCHITECTURE.md) for full window-tier and event-propagation contracts.

## Interface
- **Application Frame & Orchestrator:** `AstroSoft` (`extends JFrame implements AstrosoftActionHandler`):
  - Entry & Lifecycle: `[AstroSoft.java:main]`, `[AstroSoft.java:getInstance]`, `[AstroSoft.java:getPreferences]`, `[AstroSoft.java:canExit]`, `[AstroSoft.java:exitApplication]`.
  - Documents & Views: `[AstroSoft.java:computeHoroscope]`, `[AstroSoft.java:openDocument]`, `[AstroSoft.java:openHoroscope]`, `[AstroSoft.java:openMuhurta]`, `[AstroSoft.java:openCompatibility]`, `[AstroSoft.java:viewChanged]`, `[AstroSoft.java:optionChanged]`, `[AstroSoft.java:refreshAllChartsAndCachedViews]`.
  - Notes & Floating Dialogs: `[AstroSoft.java:toggleNotes]`, `[AstroSoft.java:showTransitChart]`, `[AstroSoft.java:hideChartFloatingDialogs]`, `[AstroSoft.java:restoreChartFloatingDialogs]`, `[AstroSoft.java:cleanupChartFloatingDialogs]`.
- **Action Wiring:** `AstrosoftActionHandler`, `AstrosoftAction` (`[AstrosoftAction.java:actionPerformed]`), `AstrosoftActionManager` (`[AstrosoftActionManager.java:enableActions]`), `AstrosoftState`.
- **Window Bounds:** `WindowPlacement` (`[WindowPlacement.java:install]`, `[WindowPlacement.java:saveNow]`, `[WindowPlacement.java:restore]`).
- **Subpackages (not separately bootstrapped):** `cal`, `comp`, `dlg`, `table`, `tree`, `util`, `view`, `window` (and `test` excluded).

## Invariants
- **CLI Headless Fast-Path:** `AstroSoft.main` routes `--batch`, `-h`, and `--help` to `BatchHoroscopeCli` with `java.awt.headless=true` and exits before initializing Swing (`[AstroSoft.java:main]`).
- **Dirty-State Guard:** `canExit`, `newHoroscope`, `openHoroscope`, `openMuhurta`, and `openCompatibility` flush `chartNotesPanel` and invoke `promptSaveIfModified(...)` before replacing or closing an active document (`[AstroSoft.java:canExit]`, `[AstroSoft.java:promptSaveIfModified]`).
- **Unattended Test Safety:** `showDiagnostics` guards `setVisible(true)` against `GraphicsEnvironment.isHeadless()` and `astrosoft.test.unattended` (`[AstroSoft.java:showDiagnostics]`).
- **Floating Dialog Smart Suppression:** `restoreChartFloatingDialogs` hides `AshtavargaDialog` on `View.ASHTAVARGA_VIEW` (`[AstroSoft.java:restoreChartFloatingDialogs]`).
- **Safe Window Bounds:** `WindowPlacement` restores saved bounds only when `displaySignature()` matches and `usable(target).contains(saved)` (`[WindowPlacement.java:restore]`).
- **UI Scale Snapshot, Screen Clamping & Opt-In Chart Clamping:** `UIUtil.getUiScalePercent()` latches `STARTUP_UI_SCALE` once `AstroSoft.getPreferences() != null` (with `UIUtil.withUiScaleOverrideForTest(int)` and `UIUtil.withScreenBoundsOverrideForTest(Rectangle)` for headless multi-scale testing), and exposes `scalePx`, `scaleDim`, `getFontAtScale`, `isTightLogicalWidth`, `createViewportTrackingPanel` / `createViewportTrackingBoxPanel`, `createWrapFlowLayout`, `getUsableScreenBounds`, `clampDialogBounds`, `scaleTableRowHeight`, and `scaleTableHeaderHeight`. Tier B modal dialogs (`AstrosoftDialog` + `setScrollableBodyAndFooter(...)`, modal `JDialog`s, and `OptionDialog`) and Tier C floating palettes clamp bounds within `0.92` width × `0.90` height of usable screen bounds with `AS_NEEDED` `JScrollPane`s and pinned footers. `AstrosoftViewContainer` (`layoutHomeChild` / `unwrapHomeView`) wraps overflowing non-modern views in a borderless `AS_NEEDED` `JScrollPane` when `> 100%`, `ModernButton` enforces `> 100%` text-bounds floors, `PrintDialog`/`ExportDialog` output dimensions remain unscaled, and `Chart.setClampFontToChartBounds(boolean)` + `> 100%` layout gates preserve `100%`-scale legacy geometry unchanged.

## Side Effects
- **JVM & Swing Setup:** `AstroSoft` sets AA/headless system properties, registers custom fonts (`UIUtil.registerCustomFonts()`), configures Look & Feel, and registers `Desktop.setQuitHandler`.
- **Preferences & Disk I/O:** Reads/writes `AstrosoftPref` and `WindowPlacement` (`MainWindow` `Preferences` node with 500ms Swing `Timer`), opens file dialogs via `FileOps`, and reads/writes `.ash`/`.muh`/`.asc`/`.pdf` files.
- **Process Exit:** `exitForm` / `main` CLI path invoke `System.exit(...)` via `exitHandler`.

## Verification
- Run: `ant test` and `./.agents/skills/astrosoft-regression-guardian/scripts/run_legacy_regression.sh`
