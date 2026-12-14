# Numerology Analyzer (Pandit Sethuraman Chaldean Numerology)

* **Author:** dnukum
* **Date:** 2026-12-13

## Overview

Currently, Astrosoft2's **Numerology** menu provides [FindNameView.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/ui/view/FindNameView.java) (`Numerology -> Find Name`) and [ComputeNumberDialog.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/ui/dlg/ComputeNumberDialog.java) (`Numerology -> Compute Number`), which only compute a flat character/digit sum (`AstroUtil.computeNumeroVal`) and single-digit root (`AstroUtil.toNumeroNum`), displaying two bare red numbers in `JTextField`s.

This concept introduces a new **Numerology -> Numerology Analyzer** (`எண் கணித ஆய்வு`) menu item and screen—leaving both legacy `FindNameView` and legacy `ComputeNumberDialog` / `ComputeNumberPanel` 100% untouched. As the user types an English Name, Date of Birth (DOB), or Number into **Numerology Analyzer**, it computes and displays:
1. **Overall Compound Sum** (`Numero Value`), **Root Number** (`1–9`), and **Planetary Ruler** (`1=Sun/Surya`, `2=Moon/Chandra`, `3=Jupiter/Guru`, `4=Rahu`, `5=Mercury/Budha`, `6=Venus/Sukra`, `7=Ketu`, `8=Saturn/Sani`, `9=Mars/Sevvai`).
2. **Letter-by-Letter & Word-by-Word Breakdown** per *Athirsta Vignanam* p. 56 (e.g., `W.V. PANNATH` -> sub-part `W.V. = 12`, sub-part `PANNATH = 29`, overall `Total = 41`), with each sub-word's compound reading accessible alongside the overall reading.
3. **Out-of-Range & DOB Handling** per *Athirsta Vignanam* pp. 49–59:
   * Sums `1` or `2` (which have no dedicated compound name entry since Chapters 1 & 2 start compound numbers at `10` and `11` while Chapters 3–9 start at `3–9`) display the **Root Number (`1` or `2`) + Planetary Ruler (`Sun` / `Moon`) general nature**.
   * Sums `> 108` display **both** (a) the primary Root Number (`1–9`) + Planetary Ruler general nature + individual word sub-sums (`3–108`), and (b) a secondary wrapped compound reference `((sum - 1) % 108) + 1` reflecting the `12 Rasis × 9 Planets = 108` cycle.
   * Structured **DOB inputs** (`DD/MM/YYYY`, `DD-MM-YYYY`, etc.) display both the **Birth Day Number** (`DD` reduced to `1–9` + compound `DD` if `10–31`) and the **Destiny / Compound Number** (`DD + MM + YYYY` sum and root `1–9`) per p. 49.
4. **Offline High-Fidelity Tamil Extraction & Vedic English Translation Pipeline**: An offline Python + Ghostscript + multimodal Gemini 4 Argon pipeline extracts the ~32 Name Number (`எழுத்து`) pages from Pandit Sethuraman's *Athirsta Vignanam* (Kovai Sakthi edition) at 300 DPI, applies a locked Vedic/Jyotish and 1954 classical Tamil glossary, conditions on planetary karakatvas, verifies verdict polarity (`AUSPICIOUS`, `MIXED`, `INAUSPICIOUS`) against `Numerology_System.pdf` / `NUMO.xls`, and bundles the verified bilingual corpus as a static classpath XML resource (`resources/NumerologyReadings.xml`) with zero runtime external dependencies.

## Analysis

### 1. Domain & Input Disambiguation (`egm-design` & `egm-comprehension`)
* **Single Input Field vs. Three Distinct Input Modes (Name / DOB / Raw Number):**
  * Per *Athirsta Vignanam* p. 49, a Date of Birth (`17-10-1931`) yields two distinct numbers: **Birth Day Number** (`17 -> 8`) and **Destiny/Compound Number** (`1+7+1+0+1+9+3+1 = 23 -> 5`), whereas a Name yields letter/word Chaldean sums (`3–108`).
  * **Resolution:** Provide a zero-friction live input field backed by deterministic input mode detection in `NumerologyEngine` and an auto-detected **Mode Badge** (`Name`, `DOB`, or `Number`):
    * **DOB Mode:** Triggered when trimmed input matches `DD/MM/YYYY`, `DD-MM-YYYY`, `DD.MM.YYYY`, or `YYYY-MM-DD` with valid calendar bounds (`day 1..31`, `month 1..12`). Computes Birth Day Number (`DD -> root 1..9` + compound `DD` reading if `10..31`) and Full DOB Compound Sum (`DD+MM+YYYY -> sum & root 1..9`).
    * **Number Mode:** Triggered when input consists solely of digits (e.g., vehicle/phone/house number `4965` or direct compound lookup `41`). Computes digit sum (`4+9+6+5 = 24 -> 6`) and also shows the direct compound reading if the integer itself is in `3..108`.
    * **Name Mode:** Triggered when input contains Latin letters (`A–Z`, optionally mixed with digits like `DML 4965 = 35` per p. 56).
* **Initials & Sub-Word Tokenization (`W.V. PANNATH` Rule, p. 56):**
  * Users may type initials as `W.V. PANNATH`, `W. V. PANNATH`, or `W V PANNATH`. If tokenized naively on spaces/dots, `W` (`6`) and `V` (`6`) become separate 1-letter tokens instead of the `W.V. = 12` initial cluster shown on p. 56 of the book.
  * **Resolution:** Coalesce consecutive single-letter tokens (separated by periods and/or spaces, e.g., `^(?:[A-Za-z]\.?\s+)+` when each token is 1 letter) into a single **Initials Sub-Part** (`W.V. = 12`) while still showing each individual letter's value (`W(6) + V(6) = 12`) in the letter breakdown. Multi-letter words tokenize as individual word sub-parts (`PANNATH = 29`).
* **English-Only Input Restriction (`Alphabet.ofChar` Crash Fix & DocumentFilter):**
  * [Alphabet.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/consts/Alphabet.java#L27-L29) calls `Enum.valueOf(Alphabet.class, ...)`, and [AstroUtil.java](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/src/app/astrosoft/util/AstroUtil.java#L515) checks `Character.isLetter(c)`. Typing a Tamil character (`அ`) or accented character throws an uncaught `IllegalArgumentException` on the Swing EDT!
  * **Resolution:** For Version 1, only English (`A–Z`, `a–z`), digits (`0–9`), and standard name/date separators (space, `.`, `-`, `/`) are accepted. Enforce this both at the UI input level (via a `DocumentFilter` on the text field that strips/ignores non-ASCII characters and keeps the input font in Latin/English even when Astrosoft2's UI language is set to Tamil) and in `Alphabet.numeroValOfOrZero(char c)` / `AstroUtil.computeNumeroVal`.

### 2. Codebase, Architecture & Legacy Contracts (`egm-codebase-details` & `egm-structural`)
* **Zero Modification to Legacy Screens (`FindNameView` & `ComputeNumberDialog`):**
  * By adding **Numerology -> Numerology Analyzer** (`Command.NUMEROLOGY_ANALYZER` / `DisplayStrings.NUMEROLOGY_ANALYZER_STR` -> `Numerology Analyzer` in English, `எண் கணித ஆய்வு` in Tamil) as a brand-new menu item and screen (following the same pattern as `Compute -> My Muhurta` alongside legacy `Compute -> Muhurtha`), `FindNameView`, `ComputeNumberDialog`, `ComputeNumberPanel`, `NumeroNamePanel`, `NameSearchPanel`, and `NameAddPanel` remain completely untouched.
* **Planetary Ruler Mapping (`1–9` -> `Planet`):**
  * `Planet` enum order in Astrosoft2 is `{Sun, Moon, Mars, Mercury, Jupiter, Venus, Saturn, Rahu, Ketu}`. Adding `Planet.ofNumeroNumber(int rootNum)` (`1->Sun, 2->Moon, 3->Jupiter, 4->Rahu, 5->Mercury, 6->Venus, 7->Ketu, 8->Saturn, 9->Mars`) reuses Astrosoft2's existing localized `Planet.toString()` (`Sun`..`Mars` in English, `சூரியன்`..`செவ்வாய்` in Tamil).
* **3-Layer Separation ([spec/ARCHITECTURE.md](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/spec/ARCHITECTURE.md)):**
  * `app.astrosoft.consts`: `Command.NUMEROLOGY_ANALYZER`, `DisplayStrings.NUMEROLOGY_ANALYZER_STR`, `Alphabet` safe ASCII lookup, `Planet.ofNumeroNumber(int)`, `NumerologyVerdict` (`AUSPICIOUS`, `MIXED`, `INAUSPICIOUS`).
  * `app.astrosoft.beans`: Immutable records/beans (`NumerologyAnalysis`, `WordBreakdown`, `LetterValue`, `NumerologyReading`).
  * `app.astrosoft.core`: `NumerologyEngine` (stateless calculation, tokenization, DOB/Name/Number mode detection, modulo-108 wrapping) and `NumerologyReadingsRepository` (loads `/resources/NumerologyReadings.xml` once via `XMLHelper`).
  * `app.astrosoft.ui`: New `NumerologyAnalyzerView` / dialog/panel wired via `AstrosoftMenuBar`, `AstrosoftAction`, and `AstroSoft`.

### 3. UI Ergonomics, Scaling & Tamil Rendering (`egm-zoom-out` & `egm-inventive-catalyst`)
* **Unconstrained Green-Field UI Form Factor & Layout Design (To Be Finalized in `/egm-draft`):**
  * Because **Numerology Analyzer** is a brand-new menu item and screen, it has zero legacy geometry or component-hierarchy constraints.
  * During `/egm-draft`, we will explore and select the ideal UI form factor and layout (e.g., a full workspace view like `MyMuhurtaView` / `PanchangView` vs. a floating workbench window, hero summary cards, interactive letter/word breakdown visualization, and side-by-side vs. stacked/tabbed sub-word readings).
* **Resolving Multi-Word Breakdown Presentation:**
  * A multi-word name (e.g., `TechDrishti Strategies LLC`) has 1 overall reading plus 3 sub-word readings alongside letter-by-letter Chaldean values. During `/egm-draft`, the UI design will evaluate clean visual patterns (such as interactive word breakdown chips/cards or master-detail reading panes) so both the overall reading and sub-word readings are easy to scan without clutter.
* **Swing HTML & Tamil Font Compliance ([spec/UI_ARCHITECTURE.md](file:///Users/mukunds100/Dev/astrosoft-exp-oystro/spec/UI_ARCHITECTURE.md) §5.4):**
  * Whatever UI layout is chosen, multi-line reading text will use `UIUtil.createWrappingTextArea(font, fg)` or `UIUtil.createHtmlPane(html, font)` (which binds `JEditorPane.HONOR_DISPLAY_PROPERTIES` and `UIUtil.getHtmlFontFamily()`), ensuring zero `HTML_FONT_BINDING_MISSING`, `RAW_SANS_SERIF_ON_TAMIL`, or `GLYPH_OMISSION_TAMIL` violations in `LocalizationAuditTest`, and full compatibility with `100%`/`125%` UI scaling.

### 4. Offline Extraction & Vedic Translation Pipeline (`egm-implementation-readiness`)
* **Strict Offline Build Separation:**
  * `ant compile` and `ant test` never invoke Python, Ghostscript, or LLMs and never read `/Users/mukunds100/MyDocs/...` or `.user_uploaded/`.
  * Offline script `tools/numerology/extract_athirsta_vignanam.py` renders the ~32 *எழுத்து* pages from the Kovai Sakthi edition PDF at 300 DPI, feeds them to Gemini 4 Argon in 9 chapter batches with the locked Vedic/Tamil glossary (`Sakata Yoga`, `Muladhara–Sahasrara`, `Vāk`, `Trilokavasyam`, `Janavasyam`, `Mohini Siddhi`, `Karya Siddhi`, `Lakshmi Kataksham`, `Jala Stambham`, `Khechari`, and 1954 classical Tamil idioms like `தீவிரவாதி` = *ardent/uncompromising*), checks verdict polarity against `Numerology_System.pdf`, and writes:
    1. A human-reviewable side-by-side audit table (`spec/designs/numerology_translation_audit.md`).
    2. The static runtime XML resource `resources/NumerologyReadings.xml` (automatically packaged into `bin/AstroSoft.jar` by `build.xml`'s `copy-resources` target).

```mermaid
flowchart LR
    subgraph Offline["1. Offline Extraction & Audit (tools/numerology/)"]
        PDF["Athirsta Vignanam Tamil PDF (~32 Name Pages)"]
        GS["Ghostscript 300 DPI PNGs"]
        LLM["Gemini 4 Argon + Vedic/Tamil Glossary + Planet Context"]
        REF["Legacy Numerology_System.pdf / NUMO.xls"]
        AUDIT["Polarity & Diff Audit Table"]
        PDF --> GS --> LLM
        REF --> AUDIT
        LLM --> AUDIT
    end

    subgraph StaticRes["2. Static Classpath Resource"]
        XML["resources/NumerologyReadings.xml (Rulers 1-9 & Compounds 3-108, EN + TA)"]
        AUDIT --> XML
    end

    subgraph Runtime["3. Astrosoft2 Java 21 Runtime"]
        Repo["NumerologyReadingsRepository"]
        Engine["NumerologyEngine (Name / DOB / Number + Sub-Words + Mod 108)"]
        UI["Numerology Analyzer Screen (EN/TA + UIUtil Scale)"]
        XML --> Repo --> Engine --> UI
    end
```

## Goals vs. Non-Goals

* **In-Scope Goals:**
  * New **Numerology -> Numerology Analyzer** (`எண் கணித ஆய்வு`) menu item and screen, leaving legacy `Find Name` and `Compute Number` completely untouched.
  * Live Chaldean calculation showing Overall Compound Sum (`Numero Value`), Root Number (`1–9`), and Planetary Ruler (`Sun` through `Mars`).
  * Letter-by-letter and word-by-word (sub-part) breakdown per *Athirsta Vignanam* p. 56 (including coalescing single-letter initials like `W.V. = 12`).
  * Out-of-range handling: sums `1`–`2` show Root Number + Planetary Ruler general nature; sums `> 108` show both (a) primary Root Number + Planetary Ruler general nature + individual word sub-sums, and (b) secondary wrapped compound reference `((sum - 1) % 108) + 1`.
  * Structured DOB input support (`DD/MM/YYYY`, `DD-MM-YYYY`, etc.) showing Birth Day Number (`DD`) and Destiny/Compound Number (`DD+MM+YYYY`) per *Athirsta Vignanam* p. 49.
  * Bilingual English and Tamil support switching automatically with Astrosoft2's language setting, backed by `resources/NumerologyReadings.xml` generated and verified from the original Tamil book.
  * English-only input enforcement for Version 1 (via `DocumentFilter` + safe ASCII `A–Z` lookup in `Alphabet` / `AstroUtil`) and `100%`/`125%` UI scaling support.
* **Out-of-Scope Non-Goals:**
  * Modifying `FindNameView` (Legacy Screen #12), `ComputeNumberDialog`, `ComputeNumberPanel`, `NumeroNamePanel`, `NameSearchPanel`, `NameAddPanel`, or the Derby/JPA `NUMERO_NAME` database schema.
  * Accepting Tamil or non-English script in the Name/DOB input field in Version 1 (Chaldean numerology in *Athirsta Vignanam* p. 52–54 is defined strictly over English letters `A–Z`).
  * Runtime LLM calls or runtime reading of external PDF/XLS files outside the classpath.
  * Full horoscope chart synthesis or gemstone prescription rules from the narrative appendices of *Athirsta Vignanam*.

## Alternatives Weighed

* **Replacing `ComputeNumberDialog` in place:** Superseded by author's decision to add a new **Numerology -> Numerology Analyzer** menu item and screen, preserving the legacy `ComputeNumberDialog` and `FindNameView` untouched and freeing the new screen from any legacy modal or layout constraints.
* **Using the English and Tamil text directly from `Numerology_System.pdf` without re-extraction:** Rejected by author and domain audit because `Numerology_System.pdf` contains corrupted Tamil OCR ligatures (`ய ோகத்தில்`, `ெோமோன் ர்`) and severe machine-translation errors that invert polarity (`#96` *"does not give wealth and education together"*) or mistranslate Vedic/Tamil terms (`வாக்கு` -> *"vote"*, `தீவிரவாதி` -> *"terrorist"*, `எக்காரியத்தில் ஈடுபடினும்` -> *"monogamy"*).
* **Using traditional Python OCR (`tesseract`) + Python machine translation (`googletrans` / `deep-translator`):** Rejected because standard OCR corrupts 1954 Tamil typeset Grantha characters (`ஸ`, `ஷ`, `ஜ`, `ஹ`, `க்ஷ`) and generic MT lacks Vedic karakatva and 1954 Tamil idiom context.
* **Showing only the Root Number (`1–9`) or only the modulo-108 wrapped number for sums `> 108`:** Rejected by author in favor of showing **both** the primary Root Number + Planetary Ruler general nature (plus per-word sub-sums) and the secondary wrapped `((sum - 1) % 108) + 1` reference.
* **Storing 106 bilingual multi-paragraph readings in `AstrosoftBundle_*.properties`:** Rejected because Java `.properties` files are flat key-value maps where 212+ multi-sentence entries with metadata (`root`, `planet`, `verdict`) are harder to structure and audit than a dedicated UTF-8 XML resource (`resources/NumerologyReadings.xml`) analogous to `resources/YogaCombinations.xml`.

## Key Decisions & Staging for Next Steps

1. **New Menu Entry & Zero Legacy Impact:** Add **Numerology -> Numerology Analyzer** (`எண் கணித ஆய்வு`), keeping legacy `Find Name` and `Compute Number` untouched.
2. **Input Classification & English-Only Input Contract:** Version 1 accepts only English ASCII input (`A–Z`, `0–9`, space, `.`, `-`, `/`) enforced by a `DocumentFilter` and safe ASCII lookup. `NumerologyEngine` classifies input into `NAME` (contains ASCII letters), `DOB` (matches valid date pattern `DD/MM/YYYY` or `DD-MM-YYYY`), `NUMBER` (digits only), or `EMPTY`.
3. **Initials Coalescing Rule:** Consecutive single-letter tokens (e.g. `W.V.` or `W. V.`) are grouped into an Initials sub-word (`12`) when followed by a multi-letter word (`PANNATH = 29`), while still displaying individual letter values (`W=6, V=6`).
4. **Out-of-Range (`> 108` and `1–2`) Contract:** Sums `1` and `2` display the Root `1`/`2` Planetary Ruler general reading; sums `> 108` display both the primary Root Number + Planetary Ruler general reading (plus individual word sub-sums) and the secondary wrapped `((sum - 1) % 108) + 1` compound reading.
5. **UI Design Exploration in `/egm-draft`:** The new **Numerology Analyzer** screen is completely unconstrained by legacy dialog sizes or `NumeroNamePanel`; `/egm-draft` will explore and define its screen form factor, layout, and breakdown presentation.
6. **Offline Translation & Audit Deliverable:** Before wiring the UI, run the offline extraction and translation pass across the 9 chapters of *Athirsta Vignanam* to produce `resources/NumerologyReadings.xml` and a reviewable diff table against `Numerology_System.pdf`.
