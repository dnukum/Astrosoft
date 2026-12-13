# Live Open File Dialog Filter (`File Name:` Integration)

* **Author:** dnukum
* **Status:** Approved
* **Date:** 2026-12-13

--------------------------------------------------------------------------------

## Overview

`FileOps.openFileDialog(...)` ([FileOps.java](file:///Users/mukunds100/Dev/Astrosoft2/src/app/astrosoft/util/FileOps.java)) provides the single modal file-picker entry point across Astrosoft for opening and saving horoscope (`.ash`), muhurta (`.asm`), compatibility (`.asc`), and exported documents (`.pdf`, etc.). This design removes the `EAST` `Filter:` accessory panel (which squeezed the file list under `MetalFileChooserUI`) and integrates live file-and-folder substring filtering directly into `JFileChooser`'s `File Name:` field in `OPEN` mode, while preserving `SAVE` mode, Tier B modal window z-order over Tier C floating palettes ([UI_ARCHITECTURE.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/UI_ARCHITECTURE.md)), and unattended `ant test` execution.

## The Problem

1. **Separate `EAST` accessory squeezes the file list:** `MetalFileChooserUI` (`TonicLookAndFeel`) docks `JFileChooser.setAccessory(...)` on the right (`BorderLayout.EAST`), narrowing the file list and clipping folder names, while adding a second text box (`Filter:`) next to `File Name:`.
2. **Original `File Name:` filter gaps (`f839d3a`):**
   * `SearchableFileFilter.accept(File f)` unconditionally returned `true` for `f.isDirectory()`, so folders were never filtered.
   * `applyFilterQuery` called `fd.rescanCurrentDirectory()` even when the normalized query had not changed.
   * `getSelectedFile` did not null-guard `fd.getSelectedFile()`, risking a `NullPointerException` when `Open` was pressed with no selection.
   * `FileOps.openFileDialog(...)` lacked an unattended/headless guard.

## Goals

* Remove the `EAST` `Filter:` accessory panel so `JFileChooser` keeps full width for the file list.
* Wire live substring filtering directly to `File Name:` (`findFileNameField` + `installLiveFileNameFilter`) in `OPEN` mode only, focused by default when the dialog opens.
* Filter both files and directories by case-insensitive substring in `SearchableFileFilter.accept(File f)` when a query is active, while still enforcing the delegate `AstrosoftFileFilter` extension rules on files.
* Distinguish user typing in `File Name:` from list-click selection (`fileNameField.isFocusOwner()` only), short-circuit no-op `rescanCurrentDirectory()` calls, clear `fileNameField` and the filter on `DIRECTORY_CHANGED_PROPERTY`, and stop the timer on `windowClosed`.
* Null-guard `fd.getSelectedFile()` in `getSelectedFile` / `showFileOpenDialog` / `showFileSaveDialog` and `parentDir` when saving `astrosoftFilesDir`, guard `FileOps.openFileDialog(...)` for headless/unattended runs, and add `FINE`-level logging.

## Non-Goals

* Adding a separate `Filter:` accessory panel to `JFileChooser`.
* Adding native OS file-picker dependencies (`lwjgl-nfd`, `JNA`) or `java.awt.FileDialog`.
* Enabling live filtering in `SAVE` mode.
* Recursive subfolder searching (filtering applies to the currently open directory).

## Open Questions

None.

## Critical User Journeys (CUJs)

### CUJ 1: Filter Files and Folders by Typing in `File Name:` (`OPEN` Mode)

* **Given**: The user opens `File -> Open` (or any `FileDialogMode.OPEN` picker) in a directory containing subfolders and chart files (`.ash`, `.asm`, `.asc`).
* **When**: The user types a partial query (e.g., `raja` or `family`) into `File Name:` (which is focused on open).
* **Then**: After the 150 ms debounce, the file list updates to show only folders whose names contain the query (case-insensitive) and files whose names contain the query and match the active `Files of Type` filter, using the full dialog width. Standard `JFileChooser` approval semantics apply: users select or double-click a filtered item (or type an exact filename) to open; submitting a partial non-existent name shows `OptionDialog`'s invalid-file prompt.

### CUJ 2: Select a Filtered File or Navigate Into a Folder

* **Given**: A partial query is in `File Name:` and matching items are shown.
* **When**: The user clicks a file in the list (populating `File Name:` while the list has focus) and clicks **Open**, or double-clicks a matching folder (`DIRECTORY_CHANGED_PROPERTY`).
* **Then**: Clicking a file does not clear/re-filter the list (`!fileNameField.isFocusOwner()`), and **Open** opens the selected file. Double-clicking a folder clears the filter query and shows all items in the new folder.

### CUJ 3: Clear `File Name:` or Unattended Test Execution

* **Given**: The user clears `File Name:`, or `ant test` runs with `-Dastrosoft.test.unattended=true` / `-Djava.awt.headless=true`.
* **When**: `File Name:` becomes empty, or `FileOps.openFileDialog(...)` is called in unattended/headless mode.
* **Then**: Clearing `File Name:` restores all folders and type-matching files; unattended/headless `openFileDialog(...)` logs at `FINE` and returns `null` without blocking.

--------------------------------------------------------------------------------

## Technical Plan (Architecture)

### Component Architecture & Data Flow

```text
Caller (AstroSoft, PrintDialog, BirthDataPanel, FileChooserPanel, ...)
  │
  ▼
FileOps.openFileDialog(parent, mode, astrosoftFileFilters...)
  ├─▶ [Headless or astrosoft.test.unattended?] ──yes──▶ log.fine(...) & return null
  │
  ├─▶ [mode == OPEN]
  │     ├─ Wrap each AstrosoftFileFilter in SearchableFileFilter
  │     ├─ Install live filter on File Name: (installLiveFileNameFilter(fd))
  │     ├─ Focus fileNameField on windowOpened (SwingUtilities.invokeLater)
  │     └─ On user typing (isFocusOwner() only) after 150ms Timer
  │            ──▶ applyFilterQuery(fd, q) ──▶ rescan only if query changed
  │        On DIRECTORY_CHANGED_PROPERTY ──▶ clear fileNameField, stop Timer, applyFilterQuery(fd, "")
  │        On windowClosed ──▶ stop Timer
  │
  └─▶ [mode == SAVE]
        ├─ Standard JFileChooser File Name: naming input
        └─ showFileSaveDialog ──▶ normalizeSelectedFile ──▶ sanitizeFilePath ──▶ OptionDialog
```

### Key Design Details

1. **Unattended & Headless Guard (`FileOps.openFileDialog`)**
   * Check `GraphicsEnvironment.isHeadless() || Boolean.getBoolean("astrosoft.test.unattended")` at the start of `openFileDialog(...)`. Log at `FINE` and return `null` when true.

2. **`File Name:` Live Filter (`installLiveFileNameFilter` & `findFileNameField`)**
   * Remove `installLiveFilterAccessory(JFileChooser)` and its `EAST` `JPanel` / `Clear` button so `JFileChooser` retains full list width.
   * Keep `public static JTextField findFileNameField(Container root)` (returning the `File Name:` `JTextField`, skipping `JComboBox` editors) and `public static JTextField installLiveFileNameFilter(JFileChooser fd)`.
   * Inside `installLiveFileNameFilter(fd)`:
     * If `findFileNameField(fd)` returns `null`, log at `FINE` and return `null` without attaching listeners or client properties.
     * Set tooltip `"Type partial file or folder name to filter; click a match to open"`.
     * Create a single-shot `150 ms` `Timer` calling `applyFilterQuery(fd, fileNameField.getText())`.
     * Attach a `DocumentListener` restarting `debounceTimer` **only** when `fileNameField.isFocusOwner()` (preventing `MetalFileChooserUI`'s `setText(...)` -> `AbstractDocument.replace(...)` `removeUpdate` from falsely restarting the timer on list clicks).
     * Attach `DIRECTORY_CHANGED_PROPERTY` listener to call `fileNameField.setText("")`, `debounceTimer.stop()`, and `applyFilterQuery(fd, "")`.
     * Store `fileNameField` and `debounceTimer` as client properties on `fd` (`CLIENT_PROP_FILTER_FIELD`, `CLIENT_PROP_FILTER_TIMER`) so `createDialog(...)` focuses `fileNameField` via `SwingUtilities.invokeLater` in `windowOpened` and stops `debounceTimer` in `windowClosed`.

3. **Directory + File Substring Matching (`SearchableFileFilter`)**
   * `SearchableFileFilter.setQuery(String query)` normalizes `null` to `""` and applies `.trim().toLowerCase(Locale.ROOT)`.
   * `SearchableFileFilter.accept(File f)`:
     * `f == null` → `false`
     * `f.isDirectory()` → `query.isEmpty() || f.getName().toLowerCase(Locale.ROOT).contains(query)`
     * Files → `delegate.accept(f)` must pass, and if `!query.isEmpty()`, `f.getName().toLowerCase(Locale.ROOT).contains(query)` must pass.

4. **No-Op Rescan Short-Circuit & Null-Selection Guard**
   * `public static void applyFilterQuery(JFileChooser fd, String query)` normalizes `query`, updates `SearchableFileFilter`s, and calls `fd.rescanCurrentDirectory()` only if at least one filter's query changed.
   * `getSelectedFile(JFileChooser fd)` returns `null` if `fd.getSelectedFile() == null`; `showFileOpenDialog` and `showFileSaveDialog` continue the loop if `selectedFile == null`. When saving `astrosoftFilesDir`, derive `File parentDir = new File(selectedFile).getParentFile();` and guard `if (parentDir != null)`.

5. **Observability (`FINE` Level Logging)**
   * Log `openFileDialog` invocation/completion, `applyFilterQuery` changes, and unattended skip at `log.fine(...)`.

## Alternatives Considered

### Alternative A: Separate `EAST` `Filter:` Accessory Panel (`JFileChooser.setAccessory`)
* **Pros:** Decouples search text from `File Name:`.
* **Cons:** `MetalFileChooserUI` docks `setAccessory` on the right (`EAST`), narrowing the file list and clipping folder names while adding a second text box.
* **Reason for Rejection:** Degrades file-list readability and adds redundant UI chrome compared to filtering directly in `File Name:`.

### Alternative B: Native OS File Dialogs (`lwjgl-nfd`, `JNA`, `java.awt.FileDialog`)
* **Pros:** Native Explorer/Finder UI.
* **Cons:** `lwjgl-nfd` conflicts with macOS AWT Thread 0; `java.awt.FileDialog` loses `Files of Type` on Windows; `JNA` adds native binaries and delegates filtering to OS Search rather than in-place `File Name:` filtering.
* **Reason for Rejection:** Avoids native binary dependencies and preserves in-place `File Name:` filtering with `Files of Type`.

## Non-Functional Requirements

* **Modality & Z-Order ([UI_ARCHITECTURE.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/UI_ARCHITECTURE.md)):** Preserves `JFileChooser` `JDialog` with `alwaysOnTop = true` above Tier C floating palettes.
* **Rollout & Rollback:** Pure-Java change isolated to `FileOps.java` and `FileOpsFilterTest.java`.

--------------------------------------------------------------------------------

## Detailed Implementation Plan

### Target Files to Create/Modify

#### 1. `src/app/astrosoft/util/FileOps.java` (Modify)

* **Type / Scope:** Utility & File Picker Facade
* **Proposed Changes:**
  * Replace `installLiveFilterAccessory(JFileChooser)` with `public static JTextField installLiveFileNameFilter(JFileChooser fd)` and `public static JTextField findFileNameField(Container root)` (restoring `java.awt.Container` and `javax.swing.JComboBox` imports, and removing unused `BorderLayout`, `Dimension`, `BorderFactory`, `Box`, `JButton`, `JLabel`, `JPanel` imports).
  * Call `installLiveFileNameFilter(fd)` in `openFileDialog(...)` when `mode == FileDialogMode.OPEN`, storing `filterField` and `debounceTimer` in `fd` client properties for `createDialog(...)` (`windowOpened` focus + `windowClosed` timer stop).
  * Retain `GraphicsEnvironment.isHeadless() || Boolean.getBoolean("astrosoft.test.unattended")` guard, `SearchableFileFilter` directory+file filtering, `applyFilterQuery` no-op short-circuit, `getSelectedFile` null guard, and `log.fine(...)` tracing.

#### 2. `src/app/astrosoft/test/FileOpsFilterTest.java` (Modify)

* **Type / Scope:** JUnit 4 Unit Test
* **Proposed Changes:**
  * Replace `testLiveFilterAccessoryLifecycle()` with `testFindFileNameFieldAndLiveFilterLifecycle()` on the EDT: call `FileOps.findFileNameField(chooser)` and `FileOps.installLiveFileNameFilter(chooser)`, verify non-null `File Name:` `JTextField`, verify `chooser.getAccessory()` is `null`, verify `FileOps.applyFilterQuery(chooser, "raja")` updates `SearchableFileFilter.getQuery()`, verify calling `fileNameField.setText("Raja_Baby.ash")` while `!fileNameField.isFocusOwner()` does not start the stored `Timer` and keeps `SearchableFileFilter.getQuery()` at `"raja"`, and verify `chooser.setCurrentDirectory(subDir)` clears `fileNameField.getText()` and resets `SearchableFileFilter.getQuery()` to `""`.
  * Remove the unused `findClearButton(Container)` helper and unused `java.awt.Component`, `java.awt.Container`, and `javax.swing.JButton` imports from `FileOpsFilterTest.java`.
  * Keep `testEmptyQueryDelegatesToUnderlyingFilter`, `testCaseInsensitiveSubstringMatchFiltersFilesAndDirectories`, `testAllFilesAndNormalizeSelectedFileUnwrapping`, and `testOpenFileDialogReturnsNullInUnattendedMode`.

### Verification Plan

* **Compilation/Build:** `ant compile`
* **Unit Tests (Targeted):** `ant test -Dtestcase=app.astrosoft.test.FileOpsFilterTest`
* **Full Test Suite:** `ant test`
* **UI Regression & Smoke Gates:** `./.agents/skills/astrosoft-regression-guardian/scripts/run_legacy_regression.sh` and `./.agents/skills/astrosoft-regression-guardian/scripts/run_ui_smoke.sh`
* **Local Deploy:** `ant deploy`

--------------------------------------------------------------------------------

*Drafted with EGM*
