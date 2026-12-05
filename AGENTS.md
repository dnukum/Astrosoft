# Astrosoft Project Guidelines & Rules

## Documentation & Rule Ownership (Single Source of Truth)

Never duplicate rules across `AGENTS.md`, `spec/*.md`, and `.agents/skills/*/SKILL.md`. Place new rules only in their owning document, and reference other documents by link:

| File | Owns (Scope) |
|---|---|
| `AGENTS.md` | Global LLM guardrails (git/approval, RCA-first, iterative hygiene, logging, test fixtures), domain/runtime baselines, and pointers below. |
| [spec/ARCHITECTURE.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/ARCHITECTURE.md) | 3-layer architecture (`Core`, `Beans`, `Presentation/UI`) and module boundaries. |
| [spec/DOMAIN_BASELINE.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/DOMAIN_BASELINE.md) | Canonical B.V. Raman astrological rules (whole-sign dignity, Moolatrikona, combustion orbs, Vargottama) and BPHS/PyJHora comparisons. |
| [spec/UI_ARCHITECTURE.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/UI_ARCHITECTURE.md) | All Swing UI rules: 13 legacy screens preservation, window tiers/modality, floating palettes, preference propagation, Tamil fonts, and Swing HTML/multiline policy. |
| [.agents/skills/astrosoft-regression-guardian/SKILL.md](file:///Users/mukunds100/Dev/Astrosoft2/.agents/skills/astrosoft-regression-guardian/SKILL.md) | UI verification & test-runner playbook (`run_legacy_regression.sh`, `run_ui_smoke.sh`, headless test gates). |
| [.agents/skills/astrosoft-release-publisher/SKILL.md](file:///Users/mukunds100/Dev/Astrosoft2/.agents/skills/astrosoft-release-publisher/SKILL.md) | Build, `bin/AstroSoft.jar` packaging, and GitHub release playbook (`verify_and_package.sh`, `publish_release.sh`, 2-release retention). |

## Git & Version Control Policy

- **Approval Before Commit or Push**: **NEVER** run `git commit`, `git push`, publish branches, or perform any remote modifications without explicit, prior user approval in the chat. Leave edits in the working tree for user review until asked to commit.
- **Commit Style**: When commits are approved, follow conventional commit style (e.g., `feat:`, `fix:`, `test:`, `refactor:`, `build:`, `docs:`).
- **Pre-Push Packaging**: Before pushing commits or publishing releases to remote, run the [astrosoft-release-publisher](file:///Users/mukunds100/Dev/Astrosoft2/.agents/skills/astrosoft-release-publisher/SKILL.md) workflow so `bin/AstroSoft.jar` and `resources/version.properties` stay synchronized with source.

## Architecture & Domain Baselines

- **Canonical Astrology Reference**: When classical texts or ephemeris calculations disagree, **B.V. Raman** (*Hindu Predictive Astrology*, *Graha and Bhava Balas*) is the authoritative baseline for Astrosoft — see [spec/DOMAIN_BASELINE.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/DOMAIN_BASELINE.md). Note discrepancies against BPHS or PyJHora explicitly in specifications or commit notes.
- **Runtime & Build Baseline**: **Java 21 (LTS)** (`release="21"`) built with **Apache Ant** (`build.xml`) and **Swiss Ephemeris** (`swisseph`). Preserve required JVM module flags (`--add-exports java.desktop/sun.awt=ALL-UNNAMED`, `--add-opens java.desktop/sun.awt=ALL-UNNAMED`, `--add-exports java.desktop/sun.awt.shell=ALL-UNNAMED`).
- **Critical Data & UI Contracts**:
  - `NotesOwner` documents (`.ash`, `.muh`, `.asc`) must track `isModified()`, flush notes before view switches, and create `.bak` backups on save (`XMLHelper.saveXML`).
  - Modal alerts and file pickers must route through `OptionDialog` and `FileOps.openFileDialog(...)` (never raw `JOptionPane` or `JFileChooser`).
- **Primary Verification Commands**:
  - Build: `ant compile`
  - Unit & Default Regression Suite: `ant test` (or `ant test -Dtestcase=<fqcn>`)
  - UI Regression & Smoke Gates: `./.agents/skills/astrosoft-regression-guardian/scripts/run_legacy_regression.sh` and `./.agents/skills/astrosoft-regression-guardian/scripts/run_ui_smoke.sh`
- **Layer & UI Architecture**: Follow [spec/ARCHITECTURE.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/ARCHITECTURE.md) for Core/Beans/UI separation and [spec/UI_ARCHITECTURE.md](file:///Users/mukunds100/Dev/Astrosoft2/spec/UI_ARCHITECTURE.md) before modifying any Swing UI, dialogs, fonts, or HTML components. Run [astrosoft-regression-guardian](file:///Users/mukunds100/Dev/Astrosoft2/.agents/skills/astrosoft-regression-guardian/SKILL.md) after UI changes.

## Testing & Fixtures Policy

- **Anonymized Test Inputs**: All test input files (`.ash`, `.xml`, `.asc`, `.muh`, etc.) as well as test method names, assertions, and comments must use anonymized, non-personal identifiers (e.g., `sample_chart_1.ash`, `rahu_cusp_aries_taurus.ash`).
- **Self-Contained in `tests/`**: All unit and regression test inputs must live inside `tests/` (e.g., `tests/charts/`, `tests/options/`). Tests must never read from `samples/`, `Downloads/`, `MyDocs/`, or other external directories, and must never modify `samples/` directly.
- **Offline Generator Dependencies**: `PyJHora` is an optional offline test-fixture generator/reference only (`tools/gen_status_cases.py`, `generate_golden_test_cases.py`); generated fixtures are checked into `src/`, and `PyJHora` is never required to build or run `ant test`.
- **Unattended & Headless Execution**: `ant test` runs with `-Dastrosoft.test.unattended=true` and `failonerror="true"` in `build.xml` so `JFrame`/`JDialog` suites and offscreen suites both run without human interaction. Any blocking modal dialog or prompt exercised by tests must guard `setVisible(true)` against `GraphicsEnvironment.isHeadless()` and `Boolean.getBoolean("astrosoft.test.unattended")`.
- **Test-Driven Development (Core & Bug Fixes)**: For new `Core` rules and approved bug fixes, follow **Red → Green → Refactor**: write a deterministic failing unit test first (confirming it fails for the expected reason), implement the minimal change to pass it, clean up scaffolding, and run `ant test` (plus [astrosoft-regression-guardian](file:///Users/mukunds100/Dev/Astrosoft2/.agents/skills/astrosoft-regression-guardian/SKILL.md) for UI changes). For Swing UI layout/rendering, pair structural/model contract tests with headless verification rather than brittle pixel assertions.

## Issue Reporting & Bug Fix Protocol

- **Root Cause Analysis First**: When the user reports an issue, bug, or regression, **NEVER** immediately modify codebase files or implement a fix unless the user explicitly instructs to fix it in their prompt.
- **Mandatory Approval Workflow**:
  1. Reproduce deterministically and trace the failing data/control flow back to its origin (avoid symptom-only patches).
  2. Conduct a comprehensive root cause analysis (RCA) identifying the failing code paths, architectural causes, and affected lifecycle scopes.
  3. Explain the root cause clearly to the user.
  4. Outline the proposed fix strategy and verification plan.
  5. Wait for explicit user approval before touching code, running file edits, or deploying fixes.
- **3-Strikes Architecture Check**: If 2–3 fix attempts fail or introduce new regressions, stop patching and escalate to the user to re-examine the underlying design assumption rather than stacking workarounds.

## Iterative Hygiene & Refactoring Policy

- **Clean As You Iterate (Zero Leftover Scaffolding)**: Whenever an iterative change replaces or simplifies a previous approach (e.g., swapping a UI control, dropping a table column/field, or changing a calculation), immediately remove any superseded fields, getters, helper methods, and unused imports in the same turn.
- **No Copy-Paste UI/Logic Duplication**: When adding a second similar panel, card, grid, or calculation, generalize the existing helper (e.g., widen `JLabel[]` to `JComponent[]`, extract a shared factory method, or promote formatters to `static final` constants) rather than duplicating layout or domain code.
- **Leave Touched Files Cleaner**: When modernizing or modifying a legacy class, remove dead commented-out code blocks, debug `System.out.println` statements, and orphaned constants in the touched file before completing the turn.

## Logging & Console Policy

- **Developer Tracing at `FINE` Level**: Routine operational tracing, action handling, font registration, file dialog events, window close checks, pagination, and preference changes must strictly use `log.fine(...)` (or `log.finer(...)`), **never** `log.info(...)`.
- **Clean Terminal Output**: Because `ConsoleHandler.level` defaults to `INFO` in `bin/logging.properties`, using `log.info(...)` causes noisy terminal output during normal user interactions (clicking menus, opening files, resizing). Reserve `log.info(...)` solely for high-level application lifecycle events, and use `log.warning(...)` or `log.severe(...)` for actual error conditions.

## EGM (Elephant-Goldfish Model) Workflow & Guardrails

- **Optional Developer-Invoked Tooling:** `/egm:*` commands (`/egm:egm-brainstorm`, `/egm:egm-draft`, `/egm:egm-review`, `/egm:egm-resolve`, `/egm:egm-drift-report`, `/egm:egm-bootstrap`) are invoked explicitly by the user when the EGM plugin (`google/elephant-goldfish-model`) is installed. If EGM is absent, all native `AGENTS.md` guardrails (`ant test`, RCA-first, `astrosoft-regression-guardian`, `astrosoft-release-publisher`) still apply without mimicking EGM.
- **Artifact & Contract Locations:** Store new concept briefs and design specs under `docs/designs/` (existing baselines remain in `spec/`). Update `src/app/astrosoft/{core,beans,consts,util,ui,export}/README.md` when cross-layer interfaces or invariants change; only run `/egm:egm-bootstrap <dir>` for new non-`ui/*` packages.
- **Drift Checks:** Run `/egm:egm-drift-report` scoped to touched specs/`README.md`s after features or spot fixes (`git status --short` + `git diff --stat @{u} 2>/dev/null || git diff --stat origin/master`), and run a full-repo sweep before `astrosoft-release-publisher` (`verify_and_package.sh`) on release milestones.
