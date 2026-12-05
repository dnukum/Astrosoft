# Product Feature: Batch Horoscope Generator & Research Suite

## 1. Executive Summary & Vision

**Astrosoft** provides comprehensive Vedic astrology calculations—spanning Rasi and 16 Varga charts, Ashtakavarga, Shadbala, Vimshottari Dasa, Panchang, Muhurta, and Marriage Compatibility—for a single chart or pair of charts at a time. However, practitioners and researchers routinely accumulate collections ranging from **hundreds of personal/client `.ash` files** to **tens or hundreds of thousands of empirical research charts**.

Today, working across a collection of charts is manual and fragmented:
- Generating full horoscope reports (Markdown, PDF, or XML) requires opening and exporting charts one by one.
- Finding charts that share specific planetary combinations, yogas, active dasas, or transit phases (such as Sade Sati) across a folder of `.ash` files is impossible without inspecting each chart individually.
- Testing classical astrological principles (e.g., from **B.V. Raman** or *Brihat Parashara Hora Shastra*) against empirical datasets requires tedious manual compilation.

### Product Vision & Product Boundary
Rather than bloating the Astrosoft Swing desktop application with database servers and AI query dependencies, the vision is delivered as **two cleanly decoupled products** connected by standard exported horoscope files:

1. **Inside Astrosoft — Batch Horoscope Generator (CLI & future UI hook):**
   - Extends Astrosoft to batch-process any collection of `.ash` files into complete, self-contained horoscope reports (`.md`, `.pdf`, `.xml`) in a single unattended run.
2. **Standalone Companion Product — Jyotish Research & Query Platform:**
   - A dedicated local research product that ingests the structured horoscope files produced by Astrosoft into a **standalone local PostgreSQL database** (scaling up to **200,000 charts**), combining **relational querying** with **inverted-index search** and a **Natural Language (Text-to-SQL) research assistant**.

```mermaid
flowchart LR
    subgraph Astrosoft["Astrosoft (Java Desktop & CLI)"]
        A[".ash Chart Collection<br/>(100 to 200,000 Charts)"] --> B["Feature 1:<br/>Batch Horoscope Generator"]
        B --> C["Human & AI Dossiers<br/>(.md / .pdf)"]
        B --> D["Structured Chart Data<br/>(.xml)"]
    end

    subgraph ResearchApp["Standalone Jyotish Research Product"]
        D --> E["Feature 2:<br/>Local PostgreSQL Catalog<br/>(Relational + GIN Inverted Index)"]
        E --> F["Feature 3:<br/>Rich Search & Natural Language Queries"]
        F --> G["Matched Chart Cohorts &<br/>Statistical Research Insights"]
    end
```

### Why Separate the Research Platform as a Standalone Product?
- **Clean Architectural Boundary:** Astrosoft remains focused on what it does best—high-precision Vedic ephemeris calculations and desktop charting—while outputting rich, self-contained `.md`, `.pdf`, and `.xml` files.
- **Best-Fit Technology Stack:** The standalone research platform can leverage the rich Python / modern AI ecosystem for PostgreSQL ingestion, Text-to-SQL (e.g., Vanna.ai, Ollama, LLM APIs), and interactive data exploration without adding heavy third-party dependencies to `AstroSoft.jar`.
- **Independent Release Cycles:** Database schemas, inverted-index tokens, and natural-language query prompts can evolve rapidly without touching or destabilizing Astrosoft's 13 legacy Swing screens.

---

## 2. Target Personas & Core Workflows

### A. The Empirical Jyotish Researcher
* **Goal:** Validate classical dicta, compare Ayanamsas, and discover statistical correlations across thematic chart cohorts (e.g., professions, health outcomes, longevity, timing of marriage).
* **Representative Workflows:**
  * Import 10,000+ categorized charts and tag cohorts (e.g., *Physicians*, *Musicians*, *Engineers*).
  * Query frequency distributions: *"In the Physicians cohort, how often does Mars or Saturn aspect or lord the 10th house in Rasi (D1) and Dasamsa (D10) compared to the baseline dataset?"*
  * Perform sensitivity studies by batch-exporting the same chart collection under **Lahiri** vs. **B.V. Raman** Ayanamsa (or **Mean** vs. **True** Rahu node) to evaluate which parameters better align Dasa transitions and Varga placements with dated life events.
  * Narrow 50,000 charts down to 25 matching cases and export their `.md` or `.pdf` full horoscopes for qualitative case study or AI-assisted notebook synthesis.

### B. The Practising Astrologer & Consultant
* **Goal:** Proactively manage an archive of hundreds or thousands of family and client charts.
* **Representative Workflows:**
  * Query upcoming time windows across all clients: *"Which charts in my client folder are running Sade Sati during 2025?"* or *"Who is entering a new Mahadasa in the next 6 months?"*
  * Recall similar past cases during a consultation: *"Show me charts in my archive with Leo Lagna, Mars in the 3rd house, and Rahu in the 10th house."*
  * Batch-generate clean PDF or Markdown dossiers for an entire client folder with one command.

### C. The AI-Assisted Student & Archivist
* **Goal:** Maintain a portable, future-proof text archive of horoscopes that works seamlessly with modern note-taking tools (Obsidian, Notion) and LLM study assistants.
* **Representative Workflows:**
  * Run the batch exporter over a folder of `.ash` files to generate human-readable Markdown (`.md`) files side-by-side with the `.ash` files.
  * Drop the generated `.md` files into an AI notebook or local knowledge base for qualitative reading, study notes, and cross-referencing.

---

## 3. Feature Pillar 1: Batch Horoscope Generator

### 3.1 Capability Overview
Users can point Astrosoft at a single `.ash` file, a list of `.ash` files, or an entire folder hierarchy and generate complete horoscope reports in **Markdown (`.md`)**, **PDF (`.pdf`)**, and/or **XML (`.xml`)** formats.

> [!IMPORTANT]
> **Deterministic Calculation Baseline:** To guarantee reproducible research outputs regardless of what preferences were last clicked in the desktop UI, the Batch Horoscope Generator uses fixed, explicit calculation defaults unless overridden by the user—and **never** alters the user's saved desktop UI preferences.

### 3.2 Default Behavior & User Controls

| Setting | Default Value | User Override Options |
|---|---|---|
| **Processing Model** | Single-threaded sequential execution | N/A (fast, deterministic, flat memory footprint) |
| **Output Format** | Markdown (`.md`) | Any combination of `md`, `xml`, `pdf`, or `all` |
| **Output Location** | Side-by-side with each source `.ash` file | Custom output directory (`--out <dir>`) |
| **Existing Output Files** | **Skip** if target output file already exists | Explicit overwrite flag (`--overwrite`) |
| **Language** | English | *(Tamil deferred in Phase 1 CLI; see `BATCH_HOROSCOPE_CLI_SPEC.md`)* |
| **Chart Display Style** | South Indian | *(UI-only; deferred in Phase 1 CLI)* |
| **Ayanamsa** | Lahiri | B.V. Raman, Krishnamurthi (KP) |
| **Rahu / Ketu Node** | Mean Node | True Node |

### 3.3 Report Contents Across Formats
Every batch-exported horoscope includes the full depth of Astrosoft’s single-chart calculation engine:
1. **Birth & Horoscope Information:** Name, Date/Time/Place, Latitude/Longitude, Timezone, Sunrise/Sunset, Ayanamsa, Lagna, Rasi, Nakshatra/Pada, Thithi, Yoga, Karana.
2. **Planetary Positions & Status:** Longitude, Rasi, Nakshatra/Pada, House placement (1–12), Retrograde & Combust flags.
3. **Chart Properties & Functional Roles:** Planetary Dignities (Exalted, Moolatrikona, Own, Friend, Neutral, Enemy, Debilitated), Kendra Lords, Trikona Lords, Yogakaraka, Functional Benefics/Neutrals/Malefics, and Planetary Aspects.
4. **Divisional Charts (Vargas):** Full Varga placements (D1 through D60 / Shodasavarga).
5. **Ashtakavarga:** Bhinnashtakavarga (BAV) and Sarvashtakavarga (SAV) bindu tables.
6. **Shadbala & Bhava Bala:** Complete six-fold planetary strength and house strength metrics.
7. **Vimshottari Dasa Timelines:** Mahadasa and Bhukti periods with unambiguous start/end dates.
8. **Classical Yogas *(Deferred from Phase 1)*:** Detected planetary yogas (e.g., Gajakesari, Budhaditya, Pancha Mahapurusha, Raja/Dhana Yogas) — deferred to a separate modern Yoga detector per `BATCH_HOROSCOPE_CLI_SPEC.md`.

### 3.4 Fault Tolerance & Run Summary
- **Per-File Error Isolation:** If one `.ash` file in a batch of 5,000 is corrupted or unreadable, the batch generator logs the error for that file and continues processing the remaining charts.
- **Completion Summary:** At the end of a run, the tool outputs a concise summary (`Total discovered`, `Generated`, `Skipped (already exists)`, `Failed` with filenames and reasons).

### 3.5 Experience Rollout: CLI First, UI Ready
- **v1 (Command-Line Interface — Shipped in Phase 1):** Headless CLI tool (`BatchHoroscopeCli`) suitable for terminal execution, shell scripts, and large research folders.
- **v2 (Astrosoft Desktop UI Hook — Deferred):** A `File -> Batch Export...` dialog in Astrosoft that wraps the exact same batch engine (deferred from Phase 1 per `BATCH_HOROSCOPE_CLI_SPEC.md`).

---

## 4. Feature Pillar 2: Local Chart Library & Research Catalog

### 4.1 Capability Overview
To enable multi-chart research, Astrosoft will support importing batch-generated structured horoscope outputs into a **100% local database** designed to scale smoothly from **< 1,000 personal charts up to 200,000 research charts**.

> [!NOTE]
> **Privacy First:** Birth data is sensitive. The entire chart database lives locally on the user's machine with zero mandatory cloud dependency.

### 4.2 Searchable Astrological Dimensions
Every imported chart is indexed across seven core research dimensions so queries run in milliseconds without recalculating ephemerides at search time:

1. **Identity, Cohorts & Life Events**
   - Chart metadata (Name, Sex, Birth Date/Time, Place, Coordinates, Timezone, Rodden/Data Rating if available).
   - **Research Tags / Cohorts:** User-defined labels (e.g., *Scientist*, *Politician*, *Twin Study*, *Client*).
   - **Dated Life Events:** Optional milestone dates attached to a chart (e.g., *Marriage: 2018-11-24*, *Career Peak: 2022-05-10*) to support Dasa and transit correlation research.
2. **Lagna & Planetary Placements (Rasi + Vargas)**
   - Lagna Rasi, degree, and Nakshatra/Pada.
   - For every planet (Sun through Ketu): Rasi (1–12), House from Lagna (1–12), House from Moon (Chandra Lagna 1–12), Nakshatra (1–27) and Pada (1–4), Degree within sign, Retrograde status, Combust status, and Dignity.
   - Key Divisional (Varga) placements (especially D9 Navamsa, D10 Dasamsa, etc.), including **Vargottama** status.
3. **House Lordships & PAC (Placement, Aspect, Conjunction)**
   - Which planet rules each house (1–12) for the chart's Lagna, which house/sign that lord occupies, which planets it conjoins, and which planets/houses it aspects.
   - Functional classification for the chart (Yogakaraka, Functional Benefic/Malefic/Neutral, Kendra/Trikona lordship, Parivartana / mutual exchange between houses).
4. **Yogas**
   - Indexed list of classical yogas present in the chart (e.g., *Gajakesari Yoga*, *Ruchaka Yoga*, *Vipareeta Raja Yoga*), along with the houses and planets forming each yoga.
5. **Quantitative Strengths (Shadbala & Ashtakavarga)**
   - Shadbala total in Rupas, percentage of required minimum strength, and relative rank (1st to 7th strongest planet).
   - Sarvashtakavarga (SAV) bindus per Rasi and per House (1–12), plus planet Bhinnashtakavarga (BAV) bindus in its occupied sign.
6. **Vimshottari Dasa & Bhukti Timelines**
   - Searchable date intervals (`start_date` to `end_date`) for every Mahadasa and Bhukti period, enabling instant lookups of who is running which Dasa on any calendar date or during any life event.
7. **Major Transit Overlays (Sade Sati & Gochara)**
   - Pre-indexed planetary transit calendar (such as Saturn sign ingresses) paired with each chart's Natal Moon Rasi, allowing instant identification of charts running **Sade Sati** (Rising / 12th, Peak / 1st, Setting / 2nd from Moon), **Ashtama Shani** (8th from Moon), or **Kantaka Shani** (4th/7th/10th from Moon) during any target date range.

### 4.3 Database Foundation: Standalone Local PostgreSQL (Hybrid Relational + Inverted Index)

Exploratory astrological research demands two very different query patterns:
1. **Arbitrary Multi-Property Matching** (*"Find charts with Leo Lagna, Mars in H3, Venus Vargottama, 5th/9th Parivartana, Gajakesari Yoga, and notes mentioning 'surgeon'"*)—where an **Inverted Index** excels.
2. **Temporal Range & Quantitative Statistical Queries** (*"Sade Sati overlapping 2025"*, *"Active Dasa at date of marriage"*, *"Average Shadbala of 10th lord grouped by profession"*)—where a **Relational Engine** excels.

Instead of running two separate systems (e.g., a relational DB plus an external Elasticsearch cluster, which adds unnecessary operational complexity for 200,000 local charts), the standalone research platform standardizes on **local PostgreSQL**, which provides both engines natively in a single database:

| Capability inside Local PostgreSQL | How It Powers Astrological Research |
|---|---|
| **GIN Inverted Index on Astrological Fact Tokens (`TEXT[]`)** | Every chart is indexed with hundreds of canonical property tokens (`lagna:Leo`, `d1:Mars:H3`, `lord:H1:in:H4`, `vargottama:Venus`, `yoga:Gajakesari`, `tag:Doctor`). Intersecting 10+ arbitrary chart properties takes **< 5ms** with **zero table joins** and requires no schema migration when new research tokens are added. |
| **GIN Inverted Index on Full Chart Payload (`JSONB`)** | Stores the complete hierarchical chart data (all 16 Vargas, Ashtakavarga tables, Shadbala sub-components) for deep ad-hoc JSON path queries without creating dozens of rigid tables. |
| **GIN Full-Text Inverted Index (`tsvector`)** | Enables instant keyword and phrase search over free-text chart notes, biographical summaries, and case annotations. |
| **GiST Range Index (`daterange`)** | Natively indexes continuous time intervals (`start_date..end_date`) for Vimshottari Dasa/Bhukti periods and planetary transit windows (Sade Sati), making date-overlap queries across 200,000 charts instantaneous. |
| **Relational B-Tree & SQL Aggregations** | Powers numerical threshold filters (`shadbala_pct > 120`, `sav_bindus >= 32`) and cohort statistical research (`GROUP BY`, percentages, control-group comparisons). |
| **Simpler, Higher-Accuracy Text-to-SQL** | Because arbitrary property checks collapse into a single `facts @> ARRAY[...]` inverted-index clause rather than 6-table self-joins, LLMs generate markedly simpler and more reliable SQL queries. |

---

## 5. Feature Pillar 3: Rich Search & Natural Language Research Assistant

### 5.1 Moving Beyond Traditional Dropdown Rule-Builders
Commercial desktop packages like *Shri Jyoti Star* and *Parashara’s Light* offer powerful search modules, but require users to construct boolean trees across dozens of nested dialogs and checkboxes. Expressing a multi-condition research hypothesis takes minutes of UI navigation and still struggles with date-range overlaps or statistical groupings.

Astrosoft’s Research Suite aims to let users query their chart collection **directly in natural astrological language** (as well as structured filters).

### 5.2 Target Query Catalog (Benchmark Examples)

The system is designed to answer six classes of astrological questions out of the box:

| Query Category | Example Natural Language Questions |
|---|---|
| **1. Natal Placement & Dignity** | • *"Find all charts where Lagna is Leo and Mars is in the 3rd house."*<br/>• *"Show charts with exalted Saturn in a Kendra house and retrograde Jupiter."*<br/>• *"Charts where Venus is Vargottama and not combust."* |
| **2. Lordship & House Connections** | • *"Find charts where the 1st lord is in the 4th house and aspected by Jupiter."*<br/>• *"Charts with a Parivartana (exchange) between the 5th lord and 9th lord."*<br/>• *"Charts where the 10th lord is in the 6th, 8th, or 12th house."* |
| **3. Classical Yogas** | • *"Find all charts with Gajakesari Yoga formed in the 1st, 4th, 7th, or 10th house."*<br/>• *"Charts having both Ruchaka Yoga and Budhaditya Yoga."* |
| **4. Active Dasa & Transit Windows** | • *"Find all charts running Sade Sati during 2025."*<br/>• *"Which charts are in Peak Sade Sati (Saturn transiting natal Moon sign) in May 2026?"*<br/>• *"Find charts running Jupiter Mahadasa and Venus Bhukti at any point in 2025."* |
| **5. Strength & Varga Filters** | • *"Charts where the 10th house has more than 34 Sarvashtakavarga bindus and the 10th lord has Shadbala above 120%."*<br/>• *"Charts with Karakamsa or Navamsa Lagna in Pisces."* |
| **6. Empirical & Statistical Research** | • *"Group all charts tagged 'Doctors' by Lagna and show the count and percentage for each."*<br/>• *"Across all charts, what is the average Shadbala of Sun when placed in the 10th house vs. the 4th house?"*<br/>• *"In charts with a recorded Marriage Date, how often was the 7th lord or Venus the active Mahadasa or Bhukti lord on that date?"* |

### 5.3 Research Output Actions
When a query executes, the researcher can:
1. **Inspect Matching Charts:** View a summary table of matching charts showing the exact planetary values that satisfied the query.
2. **View Transparent Query Logic:** See the underlying structured filter / SQL query used to produce the result so research findings are 100% auditable and reproducible.
3. **Export Cohort Dossiers:** Export all matching charts (or a selected subset) directly to a folder of `.md` or `.pdf` full horoscopes, or export the tabular results to CSV for external statistical analysis.
4. **Open in Astrosoft Desktop:** Launch any matching chart directly inside the interactive Astrosoft UI for deeper visual inspection.

---

## 6. Hardware & Deployment Profiles (Database & Natural Language Interface)

The hardware footprint splits into two distinct layers: the **Local PostgreSQL Database** (which is lightweight even at full 200,000-chart capacity) and the **Natural Language (Text-to-SQL) Engine** (which depends on whether SQL generation runs via a Cloud LLM API or a 100% local on-device LLM).

### 6.1 Local PostgreSQL Database Footprint (1,000 to 200,000 Charts)
Even with comprehensive per-chart storage (relational columns + ~300 `TEXT[]` inverted-index tokens + 16 Vargas & Shadbala in `JSONB` + Dasa intervals + `GIN`/`GiST`/`B-Tree` indexes), each chart consumes approximately **35–50 KB** on disk including indexes:
- **1,000 charts:** ~40–50 MB disk space
- **200,000 charts:** ~7–10 GB disk space (with active hot indexes occupying ~2–3 GB RAM)
- **Baseline Database Hardware:** Any modern laptop or desktop with an **SSD and 8–16 GB RAM** can hold the active indexes in memory and execute multi-condition relational and inverted-index queries in **5–50 milliseconds**.

### 6.2 Natural Language (Text-to-SQL) Hardware Options

#### Option A: Cloud LLM API for SQL Generation + Local Database Execution
- **How It Works:** Only the **user's question + database schema + astrological glossary** are sent to a cloud LLM API (e.g., Gemini, Claude, OpenAI) to translate English into a `SELECT` query. The generated SQL executes locally against PostgreSQL—**personal birth records and chart data never leave the local machine.**
- **Hardware Required:** **Any standard laptop/desktop (8–16 GB RAM, no dedicated GPU required).**
- **Latency & Accuracy:** ~1–2 seconds per query with frontier-level accuracy on complex multi-condition and statistical research prompts.

#### Option B: 100% Local On-Device LLM (Offline via Ollama / LM Studio)
For completely offline operation where even the prompt stays on-device, the LLM runs in Apple Silicon Unified Memory or discrete GPU VRAM:

| Local Model Tier | Representative Models (4-bit Quantized) | Model Memory Footprint | Recommended Hardware | Query Latency & Research Capability |
|---|---|---|---|---|
| **Entry Local (7B–8B)** | `Qwen2.5-Coder-7B`, `Llama-3.1-8B`, `SQLCoder-7B` | ~5–6 GB | **16 GB RAM** Apple Silicon Mac (M1/M2/M3/M4) or 8 GB VRAM GPU | **~1–2 sec.** Handles standard 2–4 condition queries well, aided by the flat `facts TEXT[]` inverted index. |
| **Sweet-Spot Local (14B)** | `Qwen2.5-Coder-14B` | ~9–10 GB | **24 GB – 32 GB RAM** Apple Silicon Mac or 12–16 GB VRAM GPU | **~2–3 sec.** Strong accuracy on multi-step astrological logic, Dasa/Sade Sati date windows, and `GROUP BY` statistics. |
| **Heavy Research Local (32B)** | `Qwen2.5-Coder-32B`, `DeepSeek-R1-Distill-32B` | ~19–22 GB | **36 GB – 64 GB RAM** Mac (M-Pro/Max/Studio) or 24 GB VRAM GPU | **~3–5 sec.** Near-cloud accuracy for intricate exploratory hypotheses and automatic SQL self-correction. |

> [!TIP]
> **Why the Hybrid Inverted-Index Schema Reduces LLM Hardware Needs:** In a pure relational schema, a 6-condition astrological query requires a 6-table SQL join that smaller local models frequently miswrite. By collapsing arbitrary chart properties into PostgreSQL's `GIN` inverted index (`WHERE facts @> ARRAY['lagna:Leo', 'd1:Mars:H3', 'yoga:Gajakesari']`), the target SQL stays flat and simple—allowing even a **7B–14B local model on a 16–32 GB Mac** (or any Cloud API on an 8 GB machine) to perform reliably.

---

## 7. Phased Product Roadmap

### Phase 1 (Inside Astrosoft): Headless Batch Horoscope Generator (CLI & UI Hook)
- Deliver the single-threaded CLI batch processor inside Astrosoft for `.ash` files.
- Support `.md` (default), `.xml`, and `.pdf` outputs with side-by-side or custom `--out` directory placement and skip-if-exists resume behavior.
- Enforce deterministic in-memory defaults (English, South Indian, Lahiri, Rahu Mean Node) with CLI override flags.
- Audit and enrich XML/Markdown export payloads so all research-critical fields (explicit house numbers 1–12, house lordships, ISO-8601 Dasa dates, and Yogas) are cleanly emitted for downstream ingestion.
- *(Optional follow-up in Astrosoft)*: Add `File -> Batch Export...` dialog in the Astrosoft Swing UI.

### Phase 2 (Standalone Research Product): Local PostgreSQL Catalog & Importer
- Create a standalone companion repository/product backed by a **local PostgreSQL database**.
- Build the batch ingestion pipeline that imports Astrosoft’s exported horoscope files (up to 200,000 charts), populates relational tables + `GIN` inverted-index fact tokens (`TEXT[]`, `JSONB`, `tsvector`), and attaches cohort tags and life-event metadata.
- Include the global planetary transit reference table (enabling Sade Sati and transit queries across all charts).
- Provide pre-built astrological SQL views and a benchmark suite of validated research queries.

### Phase 3 (Standalone Research Product): Natural Language Query Assistant
- Add the Natural Language (Text-to-SQL) query interface trained on the hybrid relational + inverted-index schema and Astrosoft’s astrological glossary (Kendra, Trikona, Sade Sati, Vargottama, Parivartana, Yogas, Dasa periods).
- Support exporting matched chart subsets directly into research dossier bundles (`.md`, `.pdf`, `.csv`).

---

## 8. Non-Goals & Scope Boundaries (Initial Releases)
- **No Modification of `.ash` Source Files:** The batch processor and database importer are strictly read-only with respect to `.ash` files.
- **No Mandatory Cloud / SaaS Dependency:** All batch processing and database storage operate locally on the user’s machine.
- **Single-Chart Focus first, Pair/Compatibility Later:** Initial batch export and research indexing focus on natal horoscopes (`.ash`); batch indexing of Marriage Compatibility pairs or Muhurta documents can be considered as a future extension.
