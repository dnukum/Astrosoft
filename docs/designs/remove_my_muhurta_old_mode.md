# Remove Old UI Mode from MyMuhurtaView

*   **Author:** dnukum
*   **Status:** Approved
*   **Date:** 2026-12-05

--------------------------------------------------------------------------------

## Overview

Remove the transitional `Old` UI mode from `MyMuhurtaView` (`My Muhurta Mode: [New] [Old]` switcher, legacy left-column table card, and `LegacyBalamCalendarPanel`), making `New` mode (`summaryInspectorPanel` + `BalamCalendarPanel` Atomic Subha Hora Workbench) the sole UI for `View.MY_MUHURTA_VIEW`.

## The Problem

`MyMuhurtaView` carries a dual-mode `My Muhurta Mode: [New] [Old]` toggle strip, a `CardLayout` switching between `summaryInspectorPanel` and a legacy `AstrosoftTable`, and a separate `LegacyBalamCalendarPanel` class. Maintaining both modes duplicates UI state, retains transitional `Old`-mode surface (`oldLeftCardCreated`, `legacyTable`, `legacyBalamFlyout`), and keeps `LegacyBalamCalendarPanel` alive solely for the `Old` toggle.

## Goals

*   Remove the `My Muhurta Mode: [New] [Old]` mode switcher bar (`createModeStrip`, `UiMode`, `uiNewBtn`, `uiOldBtn`, `setUiMode`) from `MyMuhurtaView`.
*   Remove the `Old` left-column table card (`leftCardLayout`, `leftCardPanel`, `ensureOldLeftCardCreated`, `legacyTableModel`, `legacyTable`, `applyLegacyRowHeights`) and `legacyBalamFlyout` wiring from `MyMuhurtaView`.
*   Delete `src/app/astrosoft/ui/comp/LegacyBalamCalendarPanel.java` after verifying zero remaining references across `src/` and `tests/`.
*   Update `MuhurtaDocumentTest` and align [spec/MY_MUHURTA_SCREEN.md](../../spec/MY_MUHURTA_SCREEN.md) §1.1 with `summaryInspectorPanel` so all tests (`ant test`, `run_ui_smoke.sh`, `run_legacy_regression.sh`) pass.

## Non-Goals

*   Do **not** modify or deprecate the separate legacy `MuhurthaPanel` screen (`View.MUHURTHA_VIEW`, `Compute -> Muhurtha`), which remains protected under [spec/UI_ARCHITECTURE.md](../../spec/UI_ARCHITECTURE.md) §6 (13 Legacy Screens Preservation Invariant, enforced by `LegacyScreensRegressionTest`).
*   Do **not** change `Options -> UI Scale` layout/clipping behavior in `MyMuhurtaView` or `BalamCalendarPanel` (deferred to a separate task).
*   Do **not** remove `BalamCalendarPanel.buildDetailsHtml(...)` (still invoked via reflection by `BalamWindowDetailsTest` and `MuhurtaWindowsCalculatorTest`).

## Critical User Journeys (CUJs)

### CUJ 1: Opening My Muhurta View

*   **Given**: The user opens `Compute -> My Muhurta` (or loads a `.muh` document).
*   **When**: `MyMuhurtaView` initializes its left Panchanga summary card and right chart/flyout area.
*   **Then**: No `My Muhurta Mode: [New] [Old]` strip is rendered; `createTablePanel()` returns `leftColumn` (`summaryInspectorPanel` + `createBottomPanel()`/`actionRow`) directly in the left column, and `Show Balam Calendar` opens `BalamCalendarPanel`.

### CUJ 2: Event Rule Persistence & Document Switching

*   **Given**: A `.muh` document with a selected `BalamFilterMode` event rule is loaded in `MyMuhurtaView`.
*   **When**: The user toggles `Show Balam Calendar` / `Hide Balam Calendar`, switches dates, or loads another `.muh` file.
*   **Then**: `BalamCalendarPanel` preserves `selectedEventRule`, updates `MuhurtaDocument.isModified()` on changes, and no legacy `AstrosoftTable` or `LegacyBalamCalendarPanel` instances are created.

## Technical Plan (Architecture)

1. **Simplify `MyMuhurtaView` Left Column & Top Strip:**
   *   Remove `createModeStrip()` from `MyMuhurtaView` construction.
   *   In `createTablePanel()`, return `leftColumn` (`summaryInspectorPanel` + `createBottomPanel()`/`actionRow`) directly instead of wrapping it in `leftCardPanel` (`CardLayout`), preserving `New` mode's existing non-scrolling layout.
   *   Remove `UiMode` enum, `uiMode`, `uiNewBtn`, `uiOldBtn`, `setUiMode(...)`, `ensureOldLeftCardCreated()`, `oldLeftCardCreated`, `legacyTableModel`, `legacyTable`, `applyLegacyRowHeights()`, and unused imports (e.g., `java.awt.CardLayout`).

2. **Simplify Balam Flyout Wiring in `MyMuhurtaView`:**
   *   Remove `legacyBalamFlyout` and the `if (uiMode == UiMode.Old)` branch in `showBalamFlyout()`, `hideBalamFlyout()`, `isBalamOpen()`, and `updateView(boolean refreshCalendar)` so `balamFlyout` (`BalamCalendarPanel`) is the sole flyout component.

3. **Verify References & Delete `LegacyBalamCalendarPanel.java`:**
   *   Run a repo-wide grep for `LegacyBalamCalendarPanel`, `UiMode`, `uiOldBtn`, `createModeStrip`, and `legacyTable` across `src/` and `tests/`, then delete `src/app/astrosoft/ui/comp/LegacyBalamCalendarPanel.java`.

4. **Update Tests & Spec:**
   *   Update `MuhurtaDocumentTest` to verify `New`-only mode (asserting `"Old"`/`"New"` buttons are absent) and `BalamFilterMode` persistence across flyout toggles.
   *   Align [spec/MY_MUHURTA_SCREEN.md](../../spec/MY_MUHURTA_SCREEN.md) §1.1 with `summaryInspectorPanel` (replacing the `Old`-mode `AstrosoftTableColumn` / `multiLineRenderer` description).

```text
Before:
  MyMuhurtaView
   ├── NORTH: createModeStrip() [New | Old]
   ├── WEST:  leftCardPanel (CardLayout: New -> summaryInspectorPanel | Old -> legacyTable)
   └── CENTER/SOUTH: flyoutHost (New -> BalamCalendarPanel | Old -> LegacyBalamCalendarPanel)

After:
  MyMuhurtaView
   ├── WEST:  leftColumn (summaryInspectorPanel + createBottomPanel/actionRow)
   └── CENTER/SOUTH: flyoutHost (BalamCalendarPanel only)
```

## Alternatives Considered

### Alternative A: Hide `Old` Mode Behind a Feature Flag or Preference

*   **Pros:** Allows instant fallback if a user misses the legacy `AstrosoftTable` view inside `MyMuhurtaView`.
*   **Cons:** Retains transitional `Old`-mode branches (`UiMode`, `leftCardLayout`, `legacyTableModel`, `legacyBalamFlyout`, and `LegacyBalamCalendarPanel.java`) in compilation and test maintenance.
*   **Reason for Rejection:** `New` mode (`summaryInspectorPanel` + `BalamCalendarPanel`) has already superseded `Old` mode, and `LegacyBalamCalendarPanel` was isolated specifically so it could be deleted.

### Alternative B: Deprecate `MuhurthaPanel` (`View.MUHURTHA_VIEW`) in the Same Change

*   **Pros:** Consolidates all Muhurta-related UI removals into one pass.
*   **Cons:** Mixes [spec/UI_ARCHITECTURE.md](../../spec/UI_ARCHITECTURE.md) §6 evolution (`AstrosoftMenuBar`, `LegacyScreensRegressionTest`) into a bounded `MyMuhurtaView` cleanup.
*   **Reason for Rejection:** Deal with legacy `View.MUHURTHA_VIEW` deprecation in a separate change.

--------------------------------------------------------------------------------

## Future Improvements

*   **Legacy `Compute -> Muhurtha` (`View.MUHURTHA_VIEW`) Deprecation:** Hide `Command.MUHURTHA_VIEW` behind an opt-in flag and evolve [spec/UI_ARCHITECTURE.md](../../spec/UI_ARCHITECTURE.md) §6 in a follow-up change.

--------------------------------------------------------------------------------

## Detailed Implementation Plan

### Target Files to Create/Modify

#### 1. `src/app/astrosoft/ui/view/MyMuhurtaView.java` (Modify)
*   **Type / Scope:** Swing View (`ui.view`)
*   **Proposed Changes:**
    *   Remove `UiMode` enum, `uiMode`, `uiNewBtn`, `uiOldBtn`, `oldLeftCardCreated`, `legacyTableModel`, `legacyTable`, `leftCardLayout`, `leftCardPanel`, and `legacyBalamFlyout` fields, plus newly unused imports (e.g., `java.awt.CardLayout`).
    *   Remove `this.add(createModeStrip(), BorderLayout.NORTH)` from constructor.
    *   Remove `createModeStrip()`, `setUiMode(UiMode)`, `ensureOldLeftCardCreated()`, and `applyLegacyRowHeights()`.
    *   In `createTablePanel()`, return `leftColumn` (`summaryInspectorPanel` + `createBottomPanel()`/`actionRow`) directly instead of wrapping it in `leftCardPanel` (`CardLayout`).
    *   In `isBalamOpen()`, `showBalamFlyout()`, `hideBalamFlyout()`, and `updateView(boolean refreshCalendar)`, remove `legacyBalamFlyout` and `oldLeftCardCreated`/`legacyTableModel` branches so `BalamCalendarPanel` (`balamFlyout`) is used unconditionally.

#### 2. `src/app/astrosoft/ui/comp/LegacyBalamCalendarPanel.java` (Delete)
*   **Type / Scope:** Swing Component (`ui.comp`)
*   **Proposed Changes:** Confirm zero remaining references via repo-wide grep (`LegacyBalamCalendarPanel`, `UiMode`, `uiOldBtn`, `createModeStrip`, `legacyTable`), then delete file.

#### 3. `src/app/astrosoft/core/test/MuhurtaDocumentTest.java` (Modify)
*   **Type / Scope:** JUnit Test (`core.test`)
*   **Proposed Changes:**
    *   Replace `testNewAndOldModeTogglePreservesEventRuleAndSwapsFlyout()` with `testBalamFlyoutPreservesEventRuleAcrossToggle()`: assert `"Old"` and `"New"` mode buttons are absent, click `"Show Balam Calendar"`, verify `BalamCalendarPanel` opens with `BalamFilterMode.BUSINESS_DECISIONS`, hide and reopen the flyout, and verify `BalamFilterMode` remains preserved.

#### 4. `spec/MY_MUHURTA_SCREEN.md` (Modify)
*   **Type / Scope:** Engineering Spec
*   **Proposed Changes:**
    *   Align §1.1 with `summaryInspectorPanel` (replacing the `Old`-mode `AstrosoftTableColumn` / `multiLineRenderer` table description).

### Verification Plan

*   **Compilation/Build:** `ant compile` (`BUILD SUCCESSFUL`).
*   **Unit & Integration Tests:**
    *   `ant test -Dtestcase=app.astrosoft.core.test.MuhurtaDocumentTest`
    *   `ant test -Dtestcase=app.astrosoft.core.test.BalamCalendarFilterTest`
    *   `ant test -Dtestcase=app.astrosoft.core.test.MuhurtaSummaryTest`
*   **UI Regression & Smoke Gates:**
    *   `./.agents/skills/astrosoft-regression-guardian/scripts/run_legacy_regression.sh` (`OK (13 tests)`)
    *   `./.agents/skills/astrosoft-regression-guardian/scripts/run_ui_smoke.sh` (all 8 smoke suites pass)
    *   `ant test -Dtestcase=app.astrosoft.ui.test.LocalizationAuditTest` (confirms no orphaned/broken localization or HTML font bindings in `MyMuhurtaView`)

--------------------------------------------------------------------------------

*Drafted with EGM*
