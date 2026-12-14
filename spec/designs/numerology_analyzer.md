# Numerology Analyzer (Pandit Sethuraman Chaldean Numerology)

*   **Author:** dnukum
*   **Status:** Draft
*   **Date:** 2026-12-13

--------------------------------------------------------------------------------

## Overview

Astrosoft2 currently includes two legacy numerology entry points under the **Numerology** menu:
1. **Find Name** (`View.FIND_NAME_VIEW` → [FindNameView.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/ui/view/FindNameView.java)): Searches and manages names stored in the local Derby/JPA `NUMERO_NAME` table.
2. **Compute Number** (`Command.COMPUTE_NUMBER` → [ComputeNumberDialog.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/ui/dlg/ComputeNumberDialog.java)): A `400×200` modal dialog that sums ASCII letters/digits via `AstroUtil.computeNumeroVal(text)` and displays two bare integers (`Numerological Value` and `Numerological Number`) in red text fields.

This design introduces a new **Numerology → Numerology Analyzer** (`எண் கணித ஆய்வு`) menu item and full workspace view (`View.NUMEROLOGY_ANALYZER_VIEW` → `NumerologyAnalyzerView`), leaving both legacy `FindNameView` and `ComputeNumberDialog` completely untouched. **Numerology Analyzer** implements Pandit Sethuraman's classical Chaldean numerology system (*Athirsta Vignanam* / அதிர்ஷ்ட விஞ்ஞானம், 1954 Kovai Sakthi edition) with live letter-by-letter and word-by-word breakdown, Planetary Ruler mapping (`1=Sun` through `9=Mars`), structured Date of Birth (DOB) analysis, out-of-range (`1–2` and `> 108`) rules, and a verified bilingual (English & Tamil) reading corpus bundled as a static classpath XML resource (`resources/NumerologyReadings.xml`).

## The Problem

1. **Missing Astrological & Compound Significations in Astrosoft2:**
   * In Pandit Sethuraman's Chaldean system, a name's power is governed by the interplay of its **Root Number (`1–9`) and Planetary Ruler** (Sun, Moon, Jupiter, Rahu, Mercury, Venus, Ketu, Saturn, Mars), its **Overall Compound Sum (`3–108`)** ($12 \text{ Rasis} \times 9 \text{ Planets} = 108$), and its **Sub-Word / Initial Sums** (for example, `W.V. PANNATH` on p. 56 of *Athirsta Vignanam*, where `W.V. = 12` and `PANNATH = 29` each carry distinct readings alongside the total `41`).
   * Astrosoft2 currently computes only the raw sum and modulo-9 root without showing the Planetary Ruler, the letter-by-letter or word-by-word breakdown, or the classical compound number reading.
2. **Corrupted OCR & Distorted Machine Translations in Existing Reference Extracts:**
   * Existing reference extracts (`Numerology_System.pdf` / `NUMO.xls`) suffer from corrupted Tamil OCR ligatures (`ய ோகத்தில்`, `ெோமோன் ர்`, `மூலோதோரம்`) and literal machine translations that invert polarity or distort Vedic/Sanskrit and 1954 classical Tamil terms:
     * Compound `#96` flips *"கல்வியும் செல்வமும் ஒருங்கே தாராது"* / positive attributes or misrenders clauses.
     * Compound `#28` translates *"எக்காரியத்தில் ஈடுபடினும்"* ("whatever undertaking one engages in") as *"monogamy"*.
     * Compound `#37`, `#45`, `#64` translate `வாக்கு` (*Vāk* — eloquence / persuasive power of speech) as *"vote"*.
     * Compound `#30`, `#70`, `#84` translate `தீவிரவாதி` (used in 1954 Tamil for an ardent, fiercely independent, uncompromising person) as *"terrorist"*.
3. **Ambiguous DOB vs. Name Math & Non-ASCII Input Crash:**
   * Per *Athirsta Vignanam* p. 49, a Date of Birth (`17-10-1931`) produces two distinct single-digit indicators—**Birth Day Number** (`17 → 8`, governing physical/inherent traits) and **Destiny/Compound Number** (`1+7+1+0+1+9+3+1 = 23 → 5`, governing life trajectory)—rather than a single flat string sum.
   * Furthermore, [Alphabet.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/consts/Alphabet.java#L27-L29) calls `Enum.valueOf(Alphabet.class, ...)` whenever `Character.isLetter(c)` is true in [AstroUtil.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/util/AstroUtil.java#L515), causing an uncaught `IllegalArgumentException` if a non-ASCII letter is typed or pasted.

## Goals

*   **G1 — New `Numerology → Numerology Analyzer` Screen (Zero Legacy Impact):** Add `Command.NUMEROLOGY_ANALYZER_VIEW` (`Numerology Analyzer` / `எண் கணித ஆய்வு`) under the `Numerology` menu, mounting `NumerologyAnalyzerView` in the main workspace (`ViewManager`) while preserving `FindNameView` and `ComputeNumberDialog` without modification.
*   **G2 — English-Only Live Input with Auto-Detected Mode (`NAME`, `DOB`, `NUMBER`):** Enforce English ASCII input (`A–Z`, `a–z`, `0–9`, space, `.`, `-`, `/`) in Version 1 via a `DocumentFilter` and safe ASCII lookup, automatically classifying the input into:
    *   `NAME` mode (contains Latin letters `A–Z`, optionally with digits like `DML 4965 = 35` per p. 56).
    *   `DOB` mode (matches `DD/MM/YYYY`, `DD-MM-YYYY`, `DD.MM.YYYY`, or `YYYY-MM-DD` with valid calendar bounds).
    *   `NUMBER` mode (digits only, e.g., vehicle/house number or direct compound number lookup).
*   **G3 — Letter-by-Letter & Word-by-Word Breakdown (`W.V. PANNATH` Initials Rule):** Display each letter's Chaldean value (`1–8`) and each word's sub-sum, formatting single-letter initials with a trailing dot (`S.`) and coalescing any run of 2 or more consecutive single-letter tokens (`W.V.` or `W. V.`) into a single Initials sub-part (`W.V. = 12`), allowing the user to focus and inspect the compound reading for the overall total or any sub-word.
*   **G4 — Canonical Out-of-Range (`1–2` and `> 108`) & DOB Rules:**
    *   For sums `1` and `2` (where Chapters 1 & 2 start compound entries at `10` and `11`), display the **Root Number (`1` or `2`) + Planetary Ruler (`Sun` / `Moon`) general nature**.
    *   For sums `> 108`, display **both**:
        1.  **Primary Assessment:** Overall Compound Sum, Root Number (`1–9`), Planetary Ruler general nature, and individual word sub-sums (`3–108`); AND
        2.  **Secondary Wrapped Compound Reference:** `wrapped = ((sum - 1) % 108) + 1`, badged as the cyclic $12 \times 9 = 108$ reference.
    *   For `DOB` inputs, display both the **Birth Day Number** (`DD` reduced to `1–9`, plus compound `DD` reading if `10–31`) and the **Destiny / Compound Number** (`DD + MM + YYYY` sum and root `1–9`, plus compound reading if `3–108`).
*   **G5 — Verified Bilingual (`EN` & `TA`) Corpus from Original Book:** Run an offline extraction and Vedic-contextualized translation pipeline (`tools/numerology/`) over the 300-DPI page images of *Athirsta Vignanam* to generate:
    1.  A human-reviewable side-by-side audit table (`spec/designs/numerology_translation_audit.md`).
    2.  A static classpath resource (`resources/NumerologyReadings.xml`) containing clean Unicode Tamil and Vedic-accurate English readings for all 9 Planetary Rulers (`1–9`) and all 106 Compound Numbers (`3–108`), switching dynamically with Astrosoft2's active language (`Language.ENGLISH` / `Language.TAMIL`).
*   **G6 — Active Horoscope Quick-Fill & UI Scale Compliance:** Provide one-click chips to load the active `Horoscope`'s Name or Birth Date when a chart is open, and ensure full compliance with `100%`/`125%` UI scaling (`UIUtil`) and Tamil font rendering (`LocalizationAuditTest`, `TamilFontSupportTest`).

## Non-Goals

*   **NG1:** Modifying `FindNameView` (Legacy Screen #12), `ComputeNumberDialog`, `ComputeNumberPanel`, `NumeroNamePanel`, `NameSearchPanel`, `NameAddPanel`, or the Derby/JPA `NUMERO_NAME` database schema.
*   **NG2:** Accepting Tamil or non-Latin script in the input field in Version 1 (Chaldean numerology in *Athirsta Vignanam* pp. 52–54 is defined strictly over the 26 English letters `A–Z`).
*   **NG3:** Making runtime LLM API calls or reading external PDF/XLS files outside the classpath at build or runtime.
*   **NG4:** Implementing narrative gemstone/mantra prescriptions or marriage-date tables from the appendices of *Athirsta Vignanam*.

## Open Questions

*   None. All scope, domain, input, and UI routing questions were resolved during `/egm-brainstorm`.

## Critical User Journeys (CUJs)

### CUJ 1: Multi-Word Name & Initials Breakdown (`NAME` Mode)

*   **Given**: The user opens **Numerology → Numerology Analyzer** (with Language set to either English or Tamil).
*   **When**: The user types `W.V. PANNATH` (or `TechDrishti Strategies LLC`) into the input bar.
*   **Then**:
    1.  The Mode Pill displays `Name Mode`.
    2.  The Hero Summary Strip displays:
        *   **Compound Number (கூட்டு எண்):** `41` with its verdict badge (`AUSPICIOUS / சுபம்`).
        *   **Root Number (மூல எண்):** `5`.
        *   **Planetary Ruler (ஆதிக்க கிரகம்):** `Mercury` (`புதன்`).
    3.  The Breakdown Strip displays the letter-by-letter Chaldean values and interactive word chips:
        *   `[Overall: 41 (Root 5 • Mercury)]`
        *   `[W.V. = 12 (W:6 + V:6 • Root 3 • Jupiter)]`
        *   `[PANNATH = 29 (P:8 + A:1 + N:5 + N:5 + A:1 + T:4 + H:5 • Root 2 • Moon)]`
    4.  The Reading Area uses the **Focused Chip View** model:
        *   By default (`[★ Overall: 41]` selected), it displays the full bilingual compound reading for `41` along with the general Planetary Ruler summary for `5 (Mercury)`, and the letter-by-letter strip shows all words (`W(6)+V(6)=12 + P(8)+...=29`).
        *   When the user clicks a sub-word chip (`[W.V. = 12]` or `[PANNATH = 29]`), the letter-by-letter strip filters to that sub-word's letters and the Reading Area focuses on that sub-word's compound reading (`12` or `29`) and ruling planet nature.

### CUJ 2: Long Name Exceeding 108 (`> 108` Dual Reading)

*   **Given**: The user is in **Numerology Analyzer**.
*   **When**: The user enters a long business name whose letters sum to `116` (Root `8`, Saturn).
*   **Then**:
    1.  The Hero Summary Strip shows **Compound Number:** `116`, **Root Number:** `8`, **Planetary Ruler:** `Saturn` (`சனி`), and **Wrapped Reference (`108` Cycle):** `8` (`((116 - 1) % 108) + 1 = 8`).
    2.  The Reading Area shows:
        *   **Primary Reading (Root 8 • Saturn):** The general nature and signification of Root Number `8` (`Saturn / சனி`).
        *   **Secondary Wrapped Reference (`#8` in `1–108` Cycle):** The compound reading for `#8` clearly labeled as the modulo-108 cyclic reference.
        *   **Sub-Word Readings:** Each individual word's compound reading (`3–108`).

### CUJ 3: Date of Birth Evaluation (`DOB` Mode)

*   **Given**: The user is in **Numerology Analyzer** (or clicks **Load Active Horoscope DOB** when a chart is loaded).
*   **When**: The user enters `17-10-1931` (or `17/10/1931`).
*   **Then**:
    1.  The Mode Pill switches to `DOB Mode (DD-MM-YYYY)`.
    2.  The Hero Summary Strip displays both indicators prescribed on p. 49 of *Athirsta Vignanam*:
        *   **Birth Day Number (பிறந்த தேதி எண்):** Day `17` → Root `8` (`Saturn / சனி`).
        *   **Destiny / Compound Number (கூட்டு எண்):** `1+7+1+0+1+9+3+1 = 23` → Root `5` (`Mercury / புதன்`).
    3.  The Reading Area displays the general nature of Birth Day Number `8 (Saturn)`, the Destiny Root `5 (Mercury)`, and the compound reading for `23` (and `17`).

### CUJ 4: Language Switching (`English` ↔ `Tamil`)

*   **Given**: The user has entered `W.V. PANNATH` in **Numerology Analyzer** in English mode and focused the `[PANNATH = 29]` sub-word chip.
*   **When**: The user switches **Options → Language → Tamil**.
*   **Then**:
    1.  All section headers, planetary ruler names (`புதன்`, `குரு`, `சந்திரன்`), verdict badges (`சுபம்`, `மத்திமம்`, `அசுபம்`), and compound readings (`41`, `12`, `29`) immediately re-render in clean Unicode Tamil using `UIUtil.getFont(...)` while preserving both the typed input string and the focused sub-word chip (`[PANNATH = 29]`).

--------------------------------------------------------------------------------

## Technical Plan (Architecture)

### 1. Architectural Overview & 3-Layer Separation

Following [spec/ARCHITECTURE.md](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/spec/ARCHITECTURE.md) and [spec/UI_ARCHITECTURE.md](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/spec/UI_ARCHITECTURE.md), the feature is partitioned across Astrosoft2's three layers plus an offline build-time extraction tool:

```mermaid
flowchart TB
    subgraph Offline["Offline Extraction & Audit Tooling (tools/numerology/)"]
        BookPDF["Athirsta Vignanam PDF (Kovai Sakthi Edition)"]
        GS["Ghostscript 300-DPI Page Renderer"]
        Gemini["Multimodal Gemini 4 Argon + Vedic/Tamil Glossary"]
        LegacyRef["Numerology_System.pdf / NUMO.xls"]
        AuditMD["spec/designs/numerology_translation_audit.md"]
        BookPDF --> GS --> Gemini
        LegacyRef --> Gemini
        Gemini --> AuditMD
    end

    subgraph Resources["Static Classpath Resources (resources/)"]
        XML["resources/NumerologyReadings.xml (9 Rulers + 106 Compounds, EN & TA)"]
        Bundles["AstrosoftBundle_en.properties & AstrosoftBundle_ta.properties"]
        Gemini --> XML
    end

    subgraph CoreLayer["Core & Beans Layer (app.astrosoft.consts / beans / core)"]
        Consts["Alphabet (ASCII safe) • Planet.ofNumeroNumber(1..9) • NumerologyVerdict"]
        Beans["NumerologyAnalysis • WordBreakdown • LetterValue • NumerologyReading"]
        Repo["NumerologyReadingsRepository (DOM Loader & Cache)"]
        Engine["NumerologyEngine (Mode Classifier, Initials Tokenizer, Mod-108 & DOB Math)"]
        XML --> Repo
        Consts --> Engine
        Repo --> Engine
        Engine --> Beans
    end

    subgraph UILayer["Presentation Layer (app.astrosoft.ui.view)"]
        Menu["Numerology -> Numerology Analyzer (Command.NUMEROLOGY_ANALYZER_VIEW)"]
        View["NumerologyAnalyzerView (Workspace View in ViewManager)"]
        Menu --> View
        Beans --> View
        Bundles --> View
    end
```

### 2. Domain Model & Calculation Rules (`consts`, `beans`, `core`)

#### 2.1 Chaldean Letter Mapping & Safe ASCII Guard (`Alphabet.java` & `AstroUtil.java`)
*   Chaldean letter values (`1–8`, with `9` unassigned to any letter) remain:
    *   `1`: `A, I, J, Q, Y`
    *   `2`: `B, K, R`
    *   `3`: `C, G, L, S`
    *   `4`: `D, M, T`
    *   `5`: `E, H, N, X`
    *   `6`: `U, V, W`
    *   `7`: `O, Z`
    *   `8`: `F, P`
*   Add `Alphabet.isChaldeanLetter(char c)` (`(c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')`) and `Alphabet.numeroValOfOrZero(char c)` so non-ASCII letters never trigger `Enum.valueOf` `IllegalArgumentException`. Update `AstroUtil.computeNumeroVal(String)` to use `Alphabet.isChaldeanLetter(c)`.

#### 2.2 Planetary Ruler Mapping (`Planet.java`)
*   Add `public static Planet ofNumeroNumber(int rootNumber)` to [Planet.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/consts/Planet.java):
    *   `1 → Planet.Sun` (`Sun` / `சூரியன்`)
    *   `2 → Planet.Moon` (`Moon` / `சந்திரன்`)
    *   `3 → Planet.Jupiter` (`Jupiter` / `குரு`)
    *   `4 → Planet.Rahu` (`Rahu` / `ராகு`)
    *   `5 → Planet.Mercury` (`Mercury` / `புதன்`)
    *   `6 → Planet.Venus` (`Venus` / `சுக்கிரன்`)
    *   `7 → Planet.Ketu` (`Ketu` / `கேது`)
    *   `8 → Planet.Saturn` (`Saturn` / `சனி`)
    *   `9 → Planet.Mars` (`Mars` / `செவ்வாய்`)
    *   Returns `null` if `rootNumber < 1 || rootNumber > 9`.

#### 2.3 Verdict Classification (`NumerologyVerdict.java`)
*   New enum `app.astrosoft.consts.NumerologyVerdict`:
    *   `AUSPICIOUS` (`Auspicious` / `சுபம்` — green accent badge)
    *   `MIXED` (`Mixed` / `மத்திமம்` — amber/gold accent badge)
    *   `INAUSPICIOUS` (`Challenging` / `அசுபம்` — terracotta/red accent badge)

#### 2.4 Input Mode Classification & Tokenization (`NumerologyEngine.java`)
`NumerologyEngine.analyze(String rawInput)` classifies trimmed input into one of four modes:
1.  **`EMPTY`**: Input contains no ASCII letters or digits, or its computed sum is `<= 0` (e.g., `"0"` or `"000"`). Returns `compoundSum = 0`, `rootNumber = 0`, `planetaryRuler = null` (never calling `AstroUtil.toNumeroNum(0)`, which would return `9`).
2.  **`DOB`**: Input matches `^(\d{1,2})[/\-.](\d{1,2})[/\-.](\d{4})$` (as `DD/MM/YYYY`) or `^(\d{4})[/\-.](\d{1,2})[/\-.](\d{1,2})$` (as `YYYY-MM-DD`) where `month ∈ 1..12` and `day ∈ 1..lengthOfMonth(year, month)` (`LocalDate.of(year, month, day)` validation).
    *   **Birth Day Number (`birthDayNumber`, `birthDayRoot`, `birthDayRuler`):** `day` (`1..31`), reduced via `AstroUtil.toNumeroNum(day)` (`1..9`), ruled by `Planet.ofNumeroNumber(birthDayRoot)`, plus compound reading for `day` if `day >= 10` (`10..31`; for single-digit days `1..9`, only the Birth Day Planetary Ruler reading applies).
    *   **Destiny / Compound Number (`compoundSum`, `rootNumber`, `planetaryRuler`):** Sum of all digits in `DD`, `MM`, and `YYYY` (e.g., `17-10-1931` → `1+7+1+0+1+9+3+1 = 23`, root `5`, `Planet.Mercury`), plus compound reading for `compoundSum`.
    *   **DOB Breakdown Chips:** Populates `wordBreakdowns` with two selectable sub-parts: (1) Destiny / Full Date (`17-10-1931 = 23`, Root `5 • Mercury`) and (2) Birth Day (`Day 17 = 17`, Root `8 • Saturn`) so the Focused Chip View works uniformly across `NAME` and `DOB` modes.
3.  **`NUMBER`**: Input contains digits (and optional spaces/hyphens/dots/slashes not matching a calendar date), with zero ASCII letters (e.g., `41` or `4965`).
    *   If the trimmed input matches `^[1-9]\d{0,2}$` with integer value `n ∈ 1..108` (a single contiguous number in `1..108` without separators or leading zeros, e.g., `41`), `compoundSum = n` (direct lookup: `1..2` uses Planetary Ruler reading, `3..108` uses compound reading), `rootNumber = AstroUtil.toNumeroNum(n)`, and `wordBreakdowns` contains a single entry for `n`.
    *   Otherwise (value `> 108` like `4965`, leading zeros like `007`, or separated digit groups like `49-65`), `compoundSum` is the sum of all ASCII digits `0–9` in the input (`4+9+6+5 = 24`, `rootNumber = 6`, `Planet.Venus`), and `wordBreakdowns` contains the digit-by-digit `LetterValue` breakdown. If the digit sum is `0`, returns `EMPTY`.
4.  **`NAME`**: Input contains at least one ASCII letter `A–Z`.
    *   **Raw Token Splitting & Digit Values:** Split on whitespace, periods `.`, hyphens `-`, and slashes `/`, keeping non-empty alphanumeric tokens. Inside each token, ASCII letters `A–Z` take their Chaldean value (`1–8`) and ASCII digits `0–9` take their numeric face value (`0–9`, e.g., `DML 4965` → `DML = 11`, `4965 = 24`, total `= 35` per p. 56). Tokens with `compoundSum == 0` (e.g. `"0"`) have `rootNumber = 0`, `ruler = null`, `reading = null`.
    *   **Initials Coalescing Rule (*Athirsta Vignanam* p. 56):** Scan the token list left-to-right; whenever a run of **2 or more consecutive single-letter alphabetical tokens** occurs anywhere in the name (e.g., `["W", "V", "PANNATH"]` from `"W.V. PANNATH"`, `"W. V. PANNATH"`, or `"W V PANNATH"`), coalesce that run into a single `WordBreakdown` with display label `"W.V."`, letters `[W(6), V(6)]`, `compoundSum = 12`, `rootNumber = 3`, `ruler = Planet.Jupiter`. A standalone single-letter alphabetical token is formatted with a trailing period (`"S."`). Multi-letter tokens (`"PANNATH"`) form their own `WordBreakdown` (`compoundSum = 29`, `rootNumber = 2`, `ruler = Planet.Moon`).
    *   **Out-of-Range Resolution (`1–2` and `> 108` for Overall & Sub-Words):**
        *   `sum ∈ 1..2`: `primaryReading` = Planetary Ruler `1 (Sun)` or `2 (Moon)` general reading (`compoundReading = null`).
        *   `sum ∈ 3..108`: `primaryReading` = Compound reading for `sum` (for sums `3..9`, Chapters 3–9 provide dedicated compound readings; for `10..108`, Chapters 1–9 provide dedicated compound readings), accompanied by the Planetary Ruler general summary.
        *   `sum > 108`:
            *   `primaryReading` = Planetary Ruler (`rootNumber 1..9`) general reading + per-word `WordBreakdown` readings (`3..108`).
            *   `wrappedCompoundNumber = ((sum - 1) % 108) + 1`, with `wrappedReading` resolved from the `1..108` table.

### 3. Static Bilingual Resource Schema (`resources/NumerologyReadings.xml`)

Loaded once and cached in memory by `NumerologyReadingsRepository` using `XMLHelper.parseXML(InputStream)`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<NumerologyReadings source="Athirsta Vignanam (Pandit Sethuraman)">
    <PlanetaryRulers>
        <Ruler number="1" planet="Sun">
            <Summary lang="en">...</Summary>
            <Summary lang="ta">...</Summary>
        </Ruler>
        <!-- Rulers 2 through 9 -->
    </PlanetaryRulers>
    <CompoundNumbers>
        <Compound number="3" root="3" planet="Jupiter" verdict="AUSPICIOUS">
            <Summary lang="en">...</Summary>
            <Summary lang="ta">...</Summary>
        </Compound>
        <!-- Compounds 3 through 108 (106 total entries: 3..9 and 10..108) -->
    </CompoundNumbers>
</NumerologyReadings>
```

### 4. Presentation Layer & UI Design (`NumerologyAnalyzerView.java`)

`NumerologyAnalyzerView` is mounted in `AstroSoft`'s main `home` container via `ViewManager` (`View.NUMEROLOGY_ANALYZER_VIEW`), matching the modern card-dashboard architecture of `PanchangView` and `MyMuhurtaView`:

```text
┌──────────────────────────────────────────────────────────────────────────────────────────┐
│  NUMEROLOGY ANALYZER (எண் கணித ஆய்வு)                          [Use Chart Name] [Use DOB] │
├──────────────────────────────────────────────────────────────────────────────────────────┤
│  Input (English Name / DOB / Number):                                                    │
│  ┌──────────────────────────────────────────────────────────┐  ┌──────────────────────┐  │
│  │ W.V. PANNATH                                         [×] │  │ Mode: NAME           │  │
│  └──────────────────────────────────────────────────────────┘  └──────────────────────┘  │
├──────────────────────────────────────────────────────────────────────────────────────────┤
│  ┌─────────────────────────┐  ┌─────────────────────────┐  ┌──────────────────────────┐  │
│  │ COMPOUND NUMBER         │  │ ROOT NUMBER             │  │ PLANETARY RULER          │  │
│  │       41   [Auspicious] │  │           5             │  │    Mercury (புதன்)       │  │
│  └─────────────────────────┘  └─────────────────────────┘  └──────────────────────────┘  │
├──────────────────────────────────────────────────────────────────────────────────────────┤
│  LETTER & WORD BREAKDOWN (Click any part to focus its reading)                           │
│  ┌──────────────────────┐  ┌───────────────────────────┐  ┌───────────────────────────┐  │
│  │ ★ Overall: 41        │  │ W.V. = 12 (Root 3 • Jup)  │  │ PANNATH = 29 (Root 2•Mon) │  │
│  │   12 + 29 = 41       │  │ W(6) + V(6)               │  │ P(8) A(1) N(5) N(5) A(1)  │  │
│  │   [Auspicious]       │  │ [Auspicious]              │  │ T(4) H(5)  [Challenging]  │  │
│  └──────────────────────┘  └───────────────────────────┘  └───────────────────────────┘  │
├──────────────────────────────────────────────────────────────────────────────────────────┤
│  SIGNIFICATION                                           [Showing: ★ Overall Total (#41)]│
│  ┌────────────────────────────────────────────────────────────────────────────────────┐  │
│  │ ★ Overall Total: #41 (Root 5 — Mercury / புதன்)                       [Auspicious] │  │
│  │   [Full verified English or Tamil reading paragraph via UIUtil.createWrapping...]  │  │
│  ├────────────────────────────────────────────────────────────────────────────────────┤  │
│  │ • Ruling Planet General Nature: Number 5 — Mercury (புதன்)                         │  │
│  │   [Concise planetary ruler signification for Root Number 5]                        │  │
│  └────────────────────────────────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────────────────────────────────┘
```

*   **Focused Chip View Interaction:**
    *   Clicking `★ Overall Total` (default on input change) displays all words' letter-by-letter boxes and the overall compound signification (`#41`) + ruling planet nature.
    *   Clicking any sub-word chip (`W.V. = 12` or `PANNATH = 29`) filters the letter-by-letter boxes to that sub-word and swaps the Signification card to display that sub-word's compound reading (`#12` or `#29`) and its ruling planet nature.
*   **ChartTheme Integration (`UIConsts.ChartTheme`):**
    *   Cards use `UIConsts.getChartTheme()` (`getBackground()`, `getBorderColor()`, `getPrimaryAccentColor()`, `getPlanetForeground()`, `getLabelColor()`, `getNatalHighlightColor()`), matching `PanchangView` across all 5 themes (`Pale Gold Mist`, `Warm Ivory`, `Soft Alabaster`, `Calm Sage`, `Classic`).

*   **Scrollable & Scale-Aware Layout:**
    *   Uses `UIUtil.createViewportTrackingPanel` inside a borderless `JScrollPane` (`VERTICAL_SCROLLBAR_AS_NEEDED`, `HORIZONTAL_SCROLLBAR_AS_NEEDED`) so reading cards wrap cleanly to the viewport width and scroll vertically without clipping at `100%` or `125%` UI scale.
    *   All multi-line reading paragraphs use `UIUtil.createWrappingTextArea(font, fg)` with `UIUtil.getFont(...)`, strictly complying with [spec/UI_ARCHITECTURE.md](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/spec/UI_ARCHITECTURE.md) §5.4 (zero raw `<html>` without font binding, zero `SansSerif` fallback on Tamil).
*   **Session Persistence & Theme/Resize Integration in `AstroSoft.java`:**
    *   Add `NumerologyAnalyzerView` to `AstroSoft.isModernScreen(Component)` so `layoutHomeChild()` sizes it to the full `home` viewport without double-wrapping in an outer `JScrollPane` at `> 100%` scale.
    *   In `AstroSoft.refreshActiveView()` (invoked by `optionLangChanged` and `optionThemeChanged`) and `AstroSoft.optionThemeChanged(...)`, handle `currentView == View.NUMEROLOGY_ANALYZER_VIEW` by snapshotting `inputText` and `selectedWordIndex` before `viewManager.showView(currentView)` and restoring them via `restoreSessionState(inputText, selectedWordIndex)`.

### 5. Offline Extraction & Vedic Translation Pipeline (`tools/numerology/`)

1.  **Page Rendering (`tools/numerology/build_numerology_xml.py --render-pages`):**
    *   Uses Ghostscript (`gs -dNOPAUSE -dBATCH -sDEVICE=png16m -r300`) to render the 9 chapter *எழுத்து* (Name Number) sections of `Athirsta-Vignanam` (passed as a local CLI path argument to the offline tool):
        *   Chapter 1 (Sun `1`, compounds `10..100`): PDF pages `128–134` (book pp. `122–128`)
        *   Chapter 2 (Moon `2`, compounds `11..101`): PDF pages `160–163` (book pp. `154–157`)
        *   Chapter 3 (Jupiter `3`, compounds `3..102`): PDF pages `184–187` (book pp. `178–181`)
        *   Chapter 4 (Rahu `4`, compounds `4..103`): PDF pages `208–211` (book pp. `202–205`)
        *   Chapter 5 (Mercury `5`, compounds `5..104`): PDF pages `235–239` (book pp. `229–233`)
        *   Chapter 6 (Venus `6`, compounds `6..105`): PDF pages `259–262` (book pp. `253–256`)
        *   Chapter 7 (Ketu `7`, compounds `7..106`): PDF pages `282–285` (book pp. `276–279`)
        *   Chapter 8 (Saturn `8`, compounds `8..107`): PDF pages `309–313` (book pp. `303–307`)
        *   Chapter 9 (Mars `9`, compounds `9..108`): PDF pages `339–342` (book pp. `333–336`)
2.  **Multimodal Extraction & Vedic Translation:**
    *   Reads the rendered book page images directly, transcribes clean Unicode Tamil (fixing all split vowel glyphs and Grantha characters `ஸ`, `ஷ`, `ஜ`, `ஹ`, `க்ஷ`, `ஸ்ரீ`), translates into English using the locked Vedic/Jyotish and 1954 Tamil glossary (`Sakata Yoga`, `Muladhara–Sahasrara`, `Vāk`, `Trilokavasyam`, `Janavasyam`, `Mohini Siddhi`, `Karya Siddhi`, `Lakshmi Kataksham`, `Jala Stambham`, `Khechari`, `தீவிரவாதி` = *ardent/uncompromising*), and assigns `verdict` (`AUSPICIOUS`, `MIXED`, `INAUSPICIOUS`).
3.  **Audit & XML Generation (`tools/numerology/build_numerology_xml.py`):**
    *   Validates that all 9 Rulers (`1..9`) and all 106 Compounds (`3..108`) are present with non-empty `en` and `ta` texts, writes `resources/NumerologyReadings.xml`, and outputs `spec/designs/numerology_translation_audit.md` comparing the book Tamil, new Vedic English, and legacy `Numerology_System.pdf` English.

--------------------------------------------------------------------------------

## Alternatives Considered

### Alternative A: Modify `ComputeNumberDialog` (`400×200` Modal) In-Place

*   **Pros**: Reuses an existing menu item (`Numerology → Compute Number`).
*   **Cons**: Alters a legacy dialog tested by existing regression suites, and constrains a multi-card breakdown and bilingual reading experience inside a modal dialog originally designed for two text fields.
*   **Reason for Rejection**: Rejected by author: Adding a dedicated **Numerology → Numerology Analyzer** menu item and workspace view leaves both legacy `FindNameView` and `ComputeNumberDialog` 100% untouched and allows a spacious, unconstrained layout.

### Alternative B: Use `Numerology_System.pdf` Text Directly Without Book Re-Extraction

*   **Pros**: Requires no image rendering or re-translation step.
*   **Cons**: Propagates corrupted Tamil OCR ligatures (`ய ோகத்தில்`, `ெோமோன் ர்`) and severe English machine-translation errors (`வாக்கு` → *"vote"*, `தீவிரவாதி` → *"terrorist"*, `எக்காரியத்தில் ஈடுபடினும்` → *"monogamy"*, and inverted negatives in `#96`).
*   **Reason for Rejection**: Rejected by author: The original Tamil book (*Athirsta Vignanam*, Kovai Sakthi edition) must be used as the source of truth to produce clean Tamil text and Vedic-accurate English translations.

### Alternative C: Traditional Python OCR (`tesseract`) + Generic Machine Translation (`googletrans`)

*   **Pros**: Fully automated via standard Python packages.
*   **Cons**: Standard Tamil OCR corrupts 1950s/2000s typeset Grantha characters (`ஸ`, `ஷ`, `ஜ`, `ஹ`, `க்ஷ`), and generic MT lacks Vedic planetary karakatva and 1954 classical Tamil idiom context.
*   **Reason for Rejection**: Rejected by author: Multimodal vision transcription and glossary-constrained Vedic translation via Gemini 4 Argon avoids both OCR ligature corruption and literal MT mistranslations.

### Alternative D: Store 106 Bilingual Readings in `AstrosoftBundle_*.properties`

*   **Pros**: Uses Java's built-in `ResourceBundle`.
*   **Cons**: Pollutes UI label property files with 212+ multi-sentence paragraphs and separates each compound number's text from its structural metadata (`root`, `planet`, `verdict`).
*   **Reason for Rejection**: Rejected by author: A dedicated UTF-8 XML resource (`resources/NumerologyReadings.xml`, analogous to `resources/YogaCombinations.xml`) keeps readings and metadata cohesive and is automatically packaged into `bin/AstroSoft.jar` by `build.xml`.

--------------------------------------------------------------------------------

## Non-Functional Requirements

*   **Offline Runtime Independence**: `ant compile`, `ant test`, and `bin/AstroSoft.jar` must have zero runtime dependency on Python, Ghostscript, network access, or files outside the repository/classpath.
*   **Performance & Memory Footprint**: `NumerologyReadings.xml` (~120 KB UTF-8) is parsed once lazily and cached in `NumerologyReadingsRepository`; live keystroke analysis in `NumerologyEngine` executes in `< 1 ms` on the Swing EDT with zero database queries.
*   **UI Scale & Localization Compliance**: Must pass `LocalizationAuditTest` (`0` `HTML_FONT_BINDING_MISSING`, `0` `RAW_SANS_SERIF_ON_TAMIL`, `0` `GLYPH_OMISSION_TAMIL`), `TamilFontSupportTest`, and `AllRemainingScreensUiScaleTest` at `100%` and `125%` scales.

--------------------------------------------------------------------------------

## Additional Resources

*   [spec/ARCHITECTURE.md](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/spec/ARCHITECTURE.md)
*   [spec/UI_ARCHITECTURE.md](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/spec/UI_ARCHITECTURE.md)
*   [spec/DOMAIN_BASELINE.md](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/spec/DOMAIN_BASELINE.md)
*   [spec/designs/concepts_brief.md](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/spec/designs/concepts_brief.md)
*   [spec/designs/numerology_analyzer_prototype.html](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/spec/designs/numerology_analyzer_prototype.html)

## Future Improvements

*   **Phonetic / Tamil Script Transliteration**: Future versions could optionally support phonetic or Tamil-to-Chaldean mapping rules if desired, while keeping English `A–Z` as the canonical Pandit Sethuraman baseline.
*   **Save Analyzed Name to Database**: A one-click action in `NumerologyAnalyzerView` to persist a favorable name directly into `NumeroNameService` (`NUMERO_NAME` table) for `FindNameView`.

--------------------------------------------------------------------------------

## Detailed Implementation Plan

### Target Files to Create/Modify

#### 1. `tools/numerology/build_numerology_xml.py` (Create)

*   **Type / Scope**: Offline Python extraction, validation, and XML/audit generator script.
*   **Proposed Changes**:
    *   Maintains the locked Vedic/Jyotish and 1954 classical Tamil glossary (`numerology_glossary`) and validates the extracted 9 Planetary Ruler summaries (`1–9`) and 106 Compound Number entries (`3–108`) transcribed and translated from the 300-DPI book pages of *Athirsta Vignanam*.
    *   Verifies completeness (`1..9` rulers, `3..108` compounds), checks Tamil strings for split vowel OCR artifacts, compares against `Numerology_System.pdf` to flag corrected mistranslations/polarity inversions, and writes:
        1.  `resources/NumerologyReadings.xml`
        2.  `spec/designs/numerology_translation_audit.md`

#### 2. `resources/NumerologyReadings.xml` (Create)

*   **Type / Scope**: Static UTF-8 XML classpath resource bundled into `deploy/resources/` and `bin/AstroSoft.jar`.
*   **Proposed Changes**:
    *   Contains `<PlanetaryRulers>` (`1..9`) and `<CompoundNumbers>` (`3..108`) with `number`, `root`, `planet`, `verdict` (`AUSPICIOUS`, `MIXED`, `INAUSPICIOUS`), and bilingual `<Summary lang="en">` / `<Summary lang="ta">` elements.

#### 3. `spec/designs/numerology_translation_audit.md` (Create)

*   **Type / Scope**: Human-reviewable translation verification artifact.
*   **Proposed Changes**:
    *   Documents the side-by-side comparison of the original Tamil from *Athirsta Vignanam*, the new Vedic-accurate English translation, Verdict Polarity, and specific corrections made relative to `Numerology_System.pdf`.

#### 4. [Alphabet.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/consts/Alphabet.java) (Modify)

*   **Type / Scope**: Domain enum in `app.astrosoft.consts`.
*   **Proposed Changes**:
    *   Add `public static boolean isChaldeanLetter(char c)` returning `(c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')`.
    *   Add `public static int numeroValOfOrZero(char c)` returning `isChaldeanLetter(c) ? ofChar(c).numeroVal : 0` so non-ASCII characters never throw `IllegalArgumentException`.

#### 5. [Planet.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/consts/Planet.java) (Modify)

*   **Type / Scope**: Domain enum in `app.astrosoft.consts`.
*   **Proposed Changes**:
    *   Add `public static Planet ofNumeroNumber(int rootNumber)` mapping `1→Sun`, `2→Moon`, `3→Jupiter`, `4→Rahu`, `5→Mercury`, `6→Venus`, `7→Ketu`, `8→Saturn`, `9→Mars` (and returning `null` otherwise).

#### 6. `src/app/astrosoft/consts/NumerologyVerdict.java` (Create)

*   **Type / Scope**: Domain enum in `app.astrosoft.consts`.
*   **Proposed Changes**:
    *   Define `AUSPICIOUS`, `MIXED`, `INAUSPICIOUS` with localized display helpers (`toString(Language)`).

#### 7. [AstroUtil.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/util/AstroUtil.java) (Modify)

*   **Type / Scope**: Utility class in `app.astrosoft.util`.
*   **Proposed Changes**:
    *   Update `computeNumeroVal(String text)` (lines 508–523) to guard `if ( text == null ) return 0;` and replace `Character.isLetter(c)` with `Alphabet.isChaldeanLetter(c)` so non-ASCII letters do not throw `IllegalArgumentException`.

#### 8. `src/app/astrosoft/beans/NumerologyReading.java` (Create)

*   **Type / Scope**: Immutable Java 21 `record` in `app.astrosoft.beans`.
*   **Proposed Changes**:
    *   Define `public record NumerologyReading(int number, int rootNumber, Planet planet, NumerologyVerdict verdict, String summaryEn, String summaryTa)` with `public String getSummary(Language lang)` (for `<Ruler>` entries, `rootNumber = number` and `verdict = null`).

#### 9. `src/app/astrosoft/beans/NumerologyAnalysis.java` (Create)

*   **Type / Scope**: Immutable Java 21 `record` hierarchy in `app.astrosoft.beans`.
*   **Proposed Changes**:
    *   Defines `InputMode` (`EMPTY`, `NAME`, `DOB`, `NUMBER`), nested records `LetterValue(char character, int value)` and `WordBreakdown(String token, List<LetterValue> letters, int compoundSum, int rootNumber, Planet ruler, NumerologyReading compoundReading, NumerologyReading rulerReading, Integer wrappedCompoundNumber, NumerologyReading wrappedCompoundReading)`, and the top-level `NumerologyAnalysis` record containing:
        *   `InputMode mode`, `String rawInput`
        *   `int compoundSum`, `int rootNumber`, `Planet planetaryRuler`
        *   `Integer wrappedCompoundNumber` (non-null when `compoundSum > 108`, equal to `((compoundSum - 1) % 108) + 1`)
        *   `Integer birthDayNumber`, `Integer birthDayRoot`, `Planet birthDayRuler`, `NumerologyReading birthDayCompoundReading`, `NumerologyReading birthDayRulerReading` (populated in `DOB` mode)
        *   `NumerologyReading primaryCompoundReading`, `NumerologyReading wrappedCompoundReading`, `NumerologyReading rulerReading`
        *   `List<WordBreakdown> wordBreakdowns`

#### 10. [XMLHelper.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/export/XMLHelper.java) (Modify) & `src/app/astrosoft/core/NumerologyReadingsRepository.java` (Create)

*   **Type / Scope**: XML parser overload in `app.astrosoft.export` and classpath XML cache in `app.astrosoft.core`.
*   **Proposed Changes**:
    *   Add `public static Document parseXML(InputStream is)` in `XMLHelper.java` to support parsing classpath streams via the existing `DocumentBuilderFactory` logic.
    *   `NumerologyReadingsRepository` parses `/resources/NumerologyReadings.xml` once via `XMLHelper.parseXML(InputStream)` and exposes `getRulerReading(int rootNumber)` (`1..9`) and `getCompoundReading(int compoundNumber)` (`3..108`).

#### 11. `src/app/astrosoft/core/NumerologyEngine.java` (Create)

*   **Type / Scope**: Stateless domain calculator in `app.astrosoft.core`.
*   **Proposed Changes**:
    *   Implements `public static NumerologyAnalysis analyze(String input)`:
        *   Classifies `EMPTY` (including when sum `<= 0`), `DOB`, `NUMBER`, or `NAME` per the deterministic rules in §2.4.
        *   Formats single-letter alphabetical tokens with a trailing dot (`"S."`) and coalesces any run of $\ge 2$ consecutive single-letter alphabetical tokens anywhere in the name into an Initials `WordBreakdown` (`"W.V." = 12`).
        *   Computes letter breakdowns (including ASCII digits `0–9` inside `NAME` tokens), word breakdowns, overall compound sum, root number (`1..9`), planetary ruler (`Planet.ofNumeroNumber`), out-of-range `1..2` fallback to ruler reading, and `> 108` dual reading (primary Root/Ruler + secondary modulo-108 wrapped compound reading).

#### 12. [DisplayStrings.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/consts/DisplayStrings.java), [AstrosoftBundle_en.properties](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/resources/AstrosoftBundle_en.properties), & [AstrosoftBundle_ta.properties](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/resources/AstrosoftBundle_ta.properties) (Modify)

*   **Type / Scope**: Localization constants and resource bundles.
*   **Proposed Changes**:
    *   Add `NUMEROLOGY_ANALYZER_STR` (`Numerology Analyzer` / `எண் கணித ஆய்வு`) and UI labels for the analyzer cards (`COMPOUND_NUMBER_STR`, `ROOT_NUMBER_STR`, `PLANETARY_RULER_STR`, `BIRTH_DAY_NUMBER_STR`, `DESTINY_NUMBER_STR`, `WORD_BREAKDOWN_STR`, `WRAPPED_CYCLE_REF_STR`, `VERDICT_AUSPICIOUS_STR`, `VERDICT_MIXED_STR`, `VERDICT_INAUSPICIOUS_STR`).

#### 13. [Command.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/consts/Command.java) & [ViewManager.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/ui/view/ViewManager.java) (Modify)

*   **Type / Scope**: Menu command and view routing enums.
*   **Proposed Changes**:
    *   In `ViewManager.View`, add `NUMEROLOGY_ANALYZER_VIEW(DisplayStrings.NUMEROLOGY_ANALYZER_STR.toString(Language.ENGLISH))`.
    *   In `Command`, add `NUMEROLOGY_ANALYZER_VIEW(View.NUMEROLOGY_ANALYZER_VIEW.displayVal())` inside the `numeroMenuItems()` range so `Numerology → Numerology Analyzer` appears in the `Numerology` menu alongside `Find Name` and `Compute Number`.

#### 14. [UIUtil.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/ui/util/UIUtil.java), [PanchangView.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/ui/view/PanchangView.java) (Modify), & `src/app/astrosoft/ui/view/NumerologyAnalyzerView.java` (Create)

*   **Type / Scope**: Shared card UI helpers in `UIUtil` and new Swing workspace view in `app.astrosoft.ui.view`.
*   **Proposed Changes**:
    *   In `UIUtil.java`, promote shared rounded-card and theme-header helpers (`createRoundedPanel`, `createCardHeaderLabel`, `applySecondaryButtonTheme`) so `NumerologyAnalyzerView` and `PanchangView` share them without duplicating card-painting code.
    *   `NumerologyAnalyzerView` extends `AstrosoftView` (`viewSize = new Dimension(990, 600)`), providing:
        *   English-only `JTextField` with ASCII `DocumentFilter` (`A–Z`, `a–z`, `0–9`, space, `.`, `-`, `/`), `DocumentListener` for live calculation, Clear button, auto-detected Mode Pill, and quick-fill buttons (`Use Active Chart Name` populated via `h.getPersonName()`, and `Use Active Chart DOB` formatted numerically from `BirthData bd = h.getBirthData()` as `String.format(Locale.US, "%02d-%02d-%04d", bd.date(), bd.month(), bd.year())`, where `Horoscope h = (AstroSoft.getInstance() != null) ? AstroSoft.getInstance().getHoroscope() : null;` and both buttons call `setEnabled(h != null)`).
        *   Hero Summary Cards (Compound Number + Verdict Badge, Root Number, Planetary Ruler; or Birth Day Number + Destiny Number in `DOB` mode; plus Secondary Wrapped `108`-Cycle badge when `> 108`).
        *   Interactive Letter & Word Breakdown Strip (`Focused Chip View`) showing selectable chips (`[★ Overall Total]`, `[W.V. = 12]`, `[PANNATH = 29]`) and the letter-by-letter Chaldean value cells for the selected chip.
        *   Scrollable Signification section using `UIUtil.createWrappingTextArea` and `UIUtil.getFont(...)` to render the selected chip's compound reading, wrapped reference (if `> 108`), and Planetary Ruler general nature in English or Tamil.
        *   Exposes `getInputText()`, `setInputText(String)`, `getSelectedWordIndex()`, `setSelectedWordIndex(int)`, and `restoreSessionState(String inputText, int selectedWordIndex)` for state preservation across language/theme switches and headless testing.

#### 15. [AstroSoft.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/ui/AstroSoft.java) (Modify)

*   **Type / Scope**: Main application orchestrator.
*   **Proposed Changes**:
    *   In `viewChanged(View)`, handle `case NUMEROLOGY_ANALYZER_VIEW:` (`onSwitchToUtilityView()`, `viewManager.showView(view)`).
    *   In `AstrosoftViewContainer.createView(View)`, handle `case NUMEROLOGY_ANALYZER_VIEW: return new NumerologyAnalyzerView();`.
    *   In `isModernScreen(java.awt.Component view)` (lines 2130–2138), add `|| name.contains("NumerologyAnalyzerView")` so `layoutHomeChild()` sizes it to the full viewport and avoids double-wrapping in an outer `JScrollPane`.
    *   In `optionThemeChanged(UIConsts.ChartTheme theme)` (lines 2049–2057), include `|| currentView == View.NUMEROLOGY_ANALYZER_VIEW` so theme changes rebuild `NumerologyAnalyzerView`.
    *   In `refreshActiveView()` (around line 1600), snapshot `inputText` and `selectedWordIndex` from the active `NumerologyAnalyzerView` before `viewManager.showView(currentView)` and restore them via `restoreSessionState(inputText, selectedWordIndex)`.

#### 16. `src/app/astrosoft/core/test/NumerologyEngineTest.java` & `src/app/astrosoft/ui/test/NumerologyAnalyzerViewTest.java` (Create), plus [LocalizationAuditTest.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/ui/test/LocalizationAuditTest.java) & [AllRemainingScreensUiScaleTest.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/ui/test/AllRemainingScreensUiScaleTest.java) (Modify)

*   **Type / Scope**: Unit, localization, and UI scale regression tests.
*   **Proposed Changes**:
    *   `NumerologyEngineTest`: Verifies all 9 Planetary Rulers (`1..9`), all 106 Compound Readings (`3..108`) in both English and Tamil, `W.V. PANNATH` initials coalescing (`12 + 29 = 41`), XLS company names (`TechDristi LLC = 41`, `TechDrishti Strategies LLC = 77`), out-of-range `1–2` and `> 108` wrapping (`((sum - 1) % 108) + 1`), DOB parsing (`17-10-1931` → Birth Day `17/8`, Destiny `23/5`), and non-ASCII safety.
    *   `NumerologyAnalyzerViewTest`: Verifies live `DocumentListener` updates, English-only `DocumentFilter`, sub-word breakdown cards, DOB mode rendering, and Tamil language rendering.
    *   Include `NumerologyAnalyzerView` in `LocalizationAuditTest` and `AllRemainingScreensUiScaleTest`.

#### 17. Package & Architecture Documentation ([src/app/astrosoft/consts/README.md](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/consts/README.md), [src/app/astrosoft/beans/README.md](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/beans/README.md), [src/app/astrosoft/core/README.md](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/core/README.md), [src/app/astrosoft/ui/README.md](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/ui/README.md), [spec/ARCHITECTURE.md](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/spec/ARCHITECTURE.md), [spec/UI_ARCHITECTURE.md](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/spec/UI_ARCHITECTURE.md)) (Modify)

*   **Type / Scope**: Architecture and package READMEs.
*   **Proposed Changes**:
    *   Document `NumerologyVerdict`, `Planet.ofNumeroNumber`, `NumerologyAnalysis`, `NumerologyReading`, `NumerologyEngine`, `NumerologyReadingsRepository`, and `NumerologyAnalyzerView`.

### Verification Plan

*   **Compilation/Build**: `ant compile`
*   **Unit & Regression Tests**: `ant test -Dtestcase=app.astrosoft.core.test.NumerologyEngineTest`, `ant test -Dtestcase=app.astrosoft.ui.test.NumerologyAnalyzerViewTest`, and full `ant test`
*   **Localization & Tamil Font Audit**: `ant test -Dtestcase=app.astrosoft.ui.test.LocalizationAuditTest` and `ant test -Dtestcase=app.astrosoft.ui.test.TamilFontSupportTest`
*   **UI Regression & Smoke Gates**: `./.agents/skills/astrosoft-regression-guardian/scripts/run_legacy_regression.sh` and `./.agents/skills/astrosoft-regression-guardian/scripts/run_ui_smoke.sh`

--------------------------------------------------------------------------------

*Drafted with EGM*
