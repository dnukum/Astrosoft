#!/usr/bin/env python3
"""
Diff-scoped Java code hygiene gate for Astrosoft.

Checks modified/untracked .java files (from `git status --porcelain`) for:
1. Unused explicit imports
2. Debug System.out.print / System.err.print statements (outside tests)
3. log.info(...) in UI/util code (per AGENTS.md FINE-level logging policy)
4. Raw JOptionPane.show* / new JFileChooser outside OptionDialog / FileOps
5. Commented-out code blocks (multi-line /* ... */ or 2+ consecutive // statements)
"""

import os
import re
import subprocess
import sys


IMPORT_RE = re.compile(r"^\s*import\s+(?!static\s+)([a-zA-Z0-9_.]+)\.([A-Za-z0-9_]+)\s*;\s*$")
PRINT_RE = re.compile(r"\bSystem\.(out|err)\.print(?:ln|f)?\s*\(")
LOG_INFO_RE = re.compile(r"\blog\.info\s*\(")
RAW_OPTION_PANE_RE = re.compile(r"\bJOptionPane\.show[A-Za-z]*\s*\(")
RAW_FILE_CHOOSER_RE = re.compile(r"\bnew\s+JFileChooser\b")


def get_changed_java_files():
    try:
        out = subprocess.check_output(
            ["git", "status", "--porcelain"],
            stderr=subprocess.DEVNULL,
            text=True,
        )
    except Exception:
        return []

    files = []
    for line in out.splitlines():
        if len(line) < 4:
            continue
        status = line[:2]
        if "D" in status:
            continue
        path = line[3:].strip()
        if " -> " in path:
            path = path.split(" -> ", 1)[1].strip()
        if path.startswith('"') and path.endswith('"'):
            path = path[1:-1]
        if path.endswith(".java") and os.path.isfile(path):
            files.append(path)
    return files


def strip_comments_for_code_scan(text):
    # Replace block and line comments with spaces while preserving line count
    def blank_block(m):
        return re.sub(r"[^\n]", " ", m.group(0))

    no_block = re.sub(r"/\*.*?\*/", blank_block, text, flags=re.DOTALL)
    return re.sub(r"//[^\n]*", "", no_block)


def check_file(path):
    with open(path, "r", encoding="utf-8", errors="replace") as f:
        raw = f.read()

    lines = raw.splitlines()
    code_only = strip_comments_for_code_scan(raw)
    code_lines = code_only.splitlines()
    norm_path = path.replace("\\", "/")
    is_test = "/test/" in norm_path or norm_path.endswith("Test.java")
    issues = []

    # 1. Unused explicit imports
    body_without_imports = "\n".join(
        line for line in code_lines if not IMPORT_RE.match(line)
    )
    for idx, line in enumerate(lines, 1):
        m = IMPORT_RE.match(line)
        if m:
            cls = m.group(2)
            if not re.search(r"\b" + re.escape(cls) + r"\b", body_without_imports):
                issues.append(f"{path}:{idx}: unused import '{m.group(1)}.{cls}'")

    # 2. Debug System.out/err prints (outside tests & CLI tools)
    if not is_test and "/export/Batch" not in norm_path:
        for idx, line in enumerate(code_lines, 1):
            if PRINT_RE.search(line):
                issues.append(f"{path}:{idx}: debug System.out/err print (use Logger)")

    # 3. log.info in UI/util code (except AstroSoft.java app lifecycle)
    if ("/ui/" in norm_path or "/util/" in norm_path) and not norm_path.endswith("/AstroSoft.java") and not is_test:
        for idx, line in enumerate(code_lines, 1):
            if LOG_INFO_RE.search(line):
                issues.append(f"{path}:{idx}: log.info(...) in UI/util code (use log.fine)")

    # 4. Raw JOptionPane.show* / new JFileChooser
    if not is_test:
        if not norm_path.endswith("/OptionDialog.java"):
            for idx, line in enumerate(code_lines, 1):
                if RAW_OPTION_PANE_RE.search(line):
                    issues.append(f"{path}:{idx}: raw JOptionPane.show* (use OptionDialog)")
        if not norm_path.endswith("/FileOps.java"):
            for idx, line in enumerate(code_lines, 1):
                if RAW_FILE_CHOOSER_RE.search(line):
                    issues.append(f"{path}:{idx}: raw new JFileChooser (use FileOps.openFileDialog)")

    # 5. Commented-out code blocks
    for m in re.finditer(r"/\*.*?\*/", raw, flags=re.DOTALL):
        block = m.group(0)
        if block.startswith("/**"):
            continue
        if re.search(r";\s*(?:\*/)?\s*$", block, re.MULTILINE) and re.search(
            r"\b(if|for|while|return|new|System\.out|log\.|String|int|boolean)\b", block
        ):
            line_no = raw[:m.start()].count("\n") + 1
            issues.append(
                f"{path}:{line_no}: suspected commented-out code block /* ... */ (verify dead code vs. prose comment)"
            )

    consecutive_stmt_comments = 0
    for idx, line in enumerate(lines, 1):
        stripped = line.strip()
        if stripped.startswith("//") and stripped.endswith(";") and not stripped.startswith("///"):
            consecutive_stmt_comments += 1
            if consecutive_stmt_comments == 2:
                issues.append(
                    f"{path}:{idx - 1}: suspected commented-out code statements (verify dead code vs. prose comment)"
                )
        else:
            consecutive_stmt_comments = 0

    return issues


def main():
    targets = sys.argv[1:] if len(sys.argv) > 1 else get_changed_java_files()
    if not targets:
        print("Hygiene check: no modified .java files.")
        return 0

    all_issues = []
    for path in targets:
        all_issues.extend(check_file(path))

    if all_issues:
        print("Code hygiene check FAILED:")
        for issue in all_issues:
            print("  " + issue)
        return 1

    print(f"Hygiene check passed ({len(targets)} modified .java file(s)).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
