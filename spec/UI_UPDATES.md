# UI Updates & Component Enhancements

Reference: Specification for cross-cutting UI components, main Horoscope screen enhancements, chart tooltips, and window management in Astrosoft.

---

## 1. Main Window Placement & Startup Geometry (`WindowPlacement.java`)

Manages top-level desktop window geometry across single- and multi-monitor setups.

### 1.1 Placement & Sizing Policy
- **First Launch or Topology Change**: Opens near the upper-left of the primary monitor's usable area (offset by 20px margin), sized proportionally to the display rather than centered or auto-maximized.
- **Subsequent Launches**: Restores the last normal outer bounds and maximized state, provided the monitor topology is identical and the saved rectangle fits within the current display's usable area.

### 1.2 Coordinate & Dimension Formulas
Let $W$ and $H$ represent the width and height of the startup monitor's usable rectangle (derived by subtracting OS taskbar and menu bar insets from screen bounds).
All calculations are in logical pixels:

$$\text{width} = \min(\max(1, \text{round}(0.9 \times W)), 1400, W)$$
$$\text{height} = \min(\max(1, \text{round}(0.9 \times H)), 900, H)$$
$$x = \text{usable.x} + \min(20, W - \text{width})$$
$$y = \text{usable.y} + \min(20, H - \text{height})$$

This produces a bounded layout (maximum $1400 \times 900$) that never clips on smaller screens or laptop displays.

### 1.3 Display Signature & Topology Detection
- **Signature**: A composite string encoding monitor device IDs, origins, usable dimensions, affine scale transforms, and the primary screen identifier.
- **Topology Invalidation**: Disconnecting monitors, changing resolutions, or moving between displays invalidates the signature and safely resets the window to defaults.

### 1.4 Persistence (`Preferences`)
- Stored under `AstrosoftPref.class.node("MainWindow")`.
- Resizing and movement events are debounced with a 500 ms swing timer to eliminate unnecessary disk I/O.
- Coordinates are also explicitly flushed during application shutdown.

---

## 2. Main Screen (Horoscope View) Modern Dashboard & Floating Dialogs (`HoroscopeDashboard.java`)

Modernized primary horoscope dashboard providing on-demand floating tool windows for comprehensive astrological analysis while preserving an uncluttered main workspace.

```
+-----------------------------------+---------------------------------------------------------+
|  Left Column (Collapsible)        |  Right Container (Scrollable)                           |
|  [<< Toggle]                      |  +---------------------------+-----------------------+  |
|  [Birth Info (InfoView)]          |  | Rasi Chart (360x320)      | Navamsa Chart(360x320)|  |
|  -------------------------------  |  +---------------------------+-----------------------+  |
|  [ ] Planet Details  [ ] AshtaVarga  [ ] House Details  [ ] Vimshottari Dasa                   |
+-----------------------------------+---------------------------------------------------------+
       |                                      |                                    |
       v                                      v                                    v
+-------------------------------+ +-----------------------+ +---------------------------------+
| PlanetDetailsDialog (Floating)| | AshtavargaDialog      | | HouseDetailsDialog (Floating)   |
| [Overview] [Shadbala]         | | (Floating, 8-Chart)   | | [House 1..12 Selector]          |
| - Longitude, Nakshatra, Karaka| | - SAV + 7 Planets     | | - Significations & Lordships    |
| - Kendra & Trikona Lords      | | - Delineators & Guide | | - Occupants & Aspecting Planets |
| - Functional Benefic/Malefic  | | - Responsive scaling  | | - Classical Analysis Summary    |
+-------------------------------+ +-----------------------+ +---------------------------------+
```

### 2.1 Dashboard Controls Strip & Left Column Collapse
Situated immediately below the birth info block (`InfoView`):
- **Chevron Toggle Button (`<<` / `>>`)**:
  - Toggles the left column to give Notes or wide charts additional breathing room without clipping.
  - When collapsed, the controls row shifts smoothly into the right container header.
- **"Planet Details" Checkbox**:
  - Launches/toggles the floating, modeless, resizable `PlanetDetailsDialog`.
  - **Overview Tab**: Displays planetary longitudes, retrogrades, combustions, dignities, Nakshatra, Pada, Star Lord, and Jaimini Chara Karakas. Beneath a horizontal separator, a two-column section with a vertical divider renders:
    - *Left Column*: Kendra (1, 4, 7, 10) lords, Trikona (1, 5, 9) lords, and Yogakaraka.
    - *Right Column*: Functional Benefics, Functional Neutrals, and Functional Malefics (B.V. Raman baseline).
  - **Shadbala Tab**: Renders horizontal color-coded strength bars with a 100% minimum requirement threshold guideline and detailed component breakdown tooltips.
- **"AshtaVarga" Checkbox**:
  - Launches/toggles the floating, modeless, resizable `AshtavargaDialog`.
  - Hosts the 8-chart grid (SAV + 7 planetary Bhinnashtakavargas) with warm gold-ochre delineators, interactive Ashtavarga guide dialog icon `(i)`, and responsive card geometry that dynamically adapts when the dialog is resized.
- **"House Details" Checkbox**:
  - Launches/toggles the floating, modeless, resizable `HouseDetailsDialog`.
  - Provides PAC (Placement, Aspect, Conjunction) analysis across all 12 houses with house significations, lordships, occupants, aspecting planets, and a plaintext summary ready for LLMs or export.
- **"Vimshottari Dasa" Checkbox**:
  - Launches/toggles the floating, modeless `DasaTimelineDialog` (Shadbala is hosted in `PlanetDetailsDialog`'s `Shadbala` tab; `shadbalaCheck` is retained as a field on `HoroscopeDashboard` for compatibility but not mounted in `controlsPanel`).

### 2.2 Floating Dialog Lifecycle & Memory Hygiene
- **Single-Instance Enforcement**: Each dialog type (`PlanetDetailsDialog`, `HouseDetailsDialog`, `AshtavargaDialog`, `DasaTimelineDialog`) maintains a static reference to the currently active instance. Opening a new instance or switching charts safely disposes of any prior window.
- **Bidirectional Sync**: Closing a dialog via its OS window close button notifies the dashboard via callback to uncheck the corresponding toolbar checkbox.
- **Automated Teardown**: `AstroSoft.cleanupChartFloatingDialogs()` is invoked on new chart creation or file open, preventing ghost windows across chart sessions.

---

## 3. Planetary Combustion / Astangata Evaluation (`PlanetaryInfo.java`, `RelativePlanetView.java`)

Calculates planetary combustion (Astangata) based on angular proximity to the Sun, using the classical orbs specified by Dr. B.V. Raman (*Muhurtha / Astrological Magazine*).

### 3.1 Combustion Orbs Matrix
A planet is classified as combust (*Astangata*) if its angular distance $|\lambda_{\text{planet}} - \lambda_{\text{Sun}}| \pmod{360} \le \theta_{\text{combust}}$:

| Planet | Direct Motion Orb ($\theta$) | Retrograde Motion Orb ($\theta$) |
| :--- | :---: | :---: |
| **Moon** | $12^\circ$ | — |
| **Mars** | $17^\circ$ | $17^\circ$ |
| **Mercury** | $14^\circ$ | $12^\circ$ |
| **Jupiter** | $11^\circ$ | $11^\circ$ |
| **Venus** | $10^\circ$ | $8^\circ$ |
| **Saturn** | $15^\circ$ | $15^\circ$ |
| **Rahu / Ketu** | Non-combust | Non-combust |

### 3.2 UI Presentation
- In `RelativePlanetView`, combust planets are annotated with combustion tags/indicators alongside house offsets, enabling immediate visual detection of Astangata dosha.

---

## 4. Chart Planetary Longitude & Hover Tooltips (`ChartTooltips.java`)

Enhances all astrological charts across the application (natal charts, divisional Varga charts, and My Muhurta transit charts) with detailed hover metadata via `ChartTooltips`.

### 4.1 Display Format
When hovering over an occupied planet glyph cell in any chart:
$$\text{MM:SS (sign-relative) } (\text{DDD:MM}), \langle\text{Nakshatra}\rangle$$
Example output:
- `03:45 (123:45), Magam` (plus `, Combust (Asta)` when combust, and functional role tags for D1 charts)

### 4.2 Formatting & Normalization Rules
- **Absolute Longitude**: Always displays original absolute sidereal longitude $[0^\circ, 360^\circ)$, never sign-relative degrees ($[0^\circ, 30^\circ)$) or divisional chart remapping.
- **Normalization**:
  $$L_{\text{norm}} = ((L \pmod{360}) + 360) \pmod{360}$$
  $$\text{totalMinutes} = \lfloor 60 \times L_{\text{norm}} \rfloor$$
  $$\text{Degrees} = \lfloor \text{totalMinutes} / 60 \rfloor \quad (\%03d), \quad \text{Minutes} = \text{totalMinutes} \pmod{60} \quad (\%02d)$$
- **Seconds Truncation**: Seconds are truncated without rounding to prevent artificial minute carryover (e.g. $12.999^\circ \to \text{012:59}$, not $013:00$).
- **Context Preservation**: Hovering over empty spaces within a house cell displays the house tooltip (e.g., `<b>Mesha</b> (0° - 30°) <br>House: 1`), keeping house boundary information accessible.

---

## 5. Cross-Platform Keyboard Shortcuts & Accelerators (`Command.java` / `KeyMaskHelper`)

To ensure smooth operation across operating systems without colliding with platform conventions or text field operations:
- **Menu Accelerators**: Resolves `Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()`. On macOS, maps to Command (`Meta`); on Windows and Linux, maps to `Ctrl`.
- **Shortcut Collision Prevention**:
  - `Command.NOTES` assigned to `Cmd+T` / `Ctrl+T` to prevent collisions with standard text field commands (`Cmd+N`, `Cmd+O`).
  - Native clipboard operations (`Cmd+C`, `Cmd+V`, `Cmd+X`, `Cmd+A`) remain exclusively handled by text editor components.
- **Escape Key Dialog Dismissal**: Base dialogs (`AstrosoftDialog`) bind `KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0)` to trigger dialog closure/cancel without requiring manual button clicks.

---

## 6. High-DPI Cross-Platform Vector Graphics

To resolve platform-specific font rendering issues (notably missing Unicode glyph square boxes `□` on Windows systems lacking full symbol fallback fonts):
- **Vector Star Rendering (`BalamCalendarPanel.BalamStarRenderer.drawStar`)**: Custom Java2D vector rendering for 5-pointed stars with anti-aliasing (`RenderingHints.KEY_ANTIALIASING`). Renders crisp green, amber, and red stars for Balam rankings in any resolution.
- **Direction & Transition Arrows**: Standardized on ASCII transitions (`->`) or vector components rather than unsupported multi-byte Unicode arrows.

---

## 7. About AstroSoft Dialog Modernization (`AboutDialog.java`)

- Features an authentic Vedic Astrology banner and updated subtitle.
- Dynamically reflects build version from `version.properties` and the active Java runtime environment (Java 21 LTS).

---

## 8. Verification & Test Suite

| Test Class | Component Verified |
| :--- | :--- |
| `WindowPlacementTest` | 9 geometry checks: multi-monitor scaling, external screen cap ($1400 \times 900$), laptop usable bounds ($1296 \times 752$), topology changes, and negative origins. |
| `ChartLongitudeTooltipTest` | Absolute degree preservation (`123.75` $\to$ `123:45`), 360 wrap (`000:00`), negative wrap (`-0.001` $\to$ `359:59`), seconds truncation, and non-finite handling (`NaN` $\to$ `null`). |
| `ChartPlanetDetailsTooltipTest` | Integration test verifying JTable cell hover tooltip assembly with longitude, orb, and Nakshatra. |
| `FloatingDialogsLifecycleTest` | Verifies single-active-instance enforcement and lifecycle teardown across `PlanetDetailsDialog`, `HouseDetailsDialog`, and `AshtavargaDialog`. |
| `HousePACViewTest` | Verifies House PAC card generation, house switching, and the two-column Kendra/Trikona and Functional Nature layout in `RelativePlanetView`. |
| `RelativePlanetViewTooltipTest` | Verifies rich hover tooltips for Nakshatras, dignities, and Jaimini Chara Karakas. |
| `DocumentDirtyAndPromptIntegrationTest` | 23 integration tests verifying 225 pairwise view transitions, dirty prompt lifecycle, notes binding, and dynamic window titles. |
| `MarriageMatchCompatibilityXmlTest` | 11 tests verifying dual-read compatibility (`<Compatibility>` & `<Compactibility>`), distinct print exporter types, PDF XML structure, and standard XSL-FO clearance. |
