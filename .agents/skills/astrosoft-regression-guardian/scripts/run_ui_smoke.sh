#!/bin/bash
# run_ui_smoke.sh - Runs the headless UI smoke suite covering legacy screens, dirty-tracking, themes, and dialogs.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/../../../.." && pwd)"

cd "${PROJECT_ROOT}"

TEST_CLASSES=(
    "app.astrosoft.ui.test.LegacyScreensRegressionTest"
    "app.astrosoft.test.DocumentDirtyAndPromptIntegrationTest"
    "app.astrosoft.ui.test.ChartThemeTest"
    "app.astrosoft.ui.test.AshtavargaMultiGridTest"
    "app.astrosoft.ui.test.TransitChartDialogTest"
    "app.astrosoft.ui.test.ModernBirthDataPanelTest"
    "app.astrosoft.ui.test.FloatingDialogsLifecycleTest"
    "app.astrosoft.ui.test.PanchangChartAndTodayTest"
)

echo "============================================================"
echo " Running Astrosoft Full UI Smoke Suite (${#TEST_CLASSES[@]} test classes)"
echo "============================================================"

ant build

CP="deploy"
for jar in lib/*.jar; do
    CP="${CP}:${jar}"
done

JAVA_BIN="${JAVA_HOME:-/usr/local/opt/openjdk}/bin/java"
if [ ! -x "${JAVA_BIN}" ]; then
    JAVA_BIN="java"
fi

FAILED=0
LOG_A="$(mktemp)"
LOG_B="$(mktemp)"
LOG_C="$(mktemp)"
HOME_A="$(mktemp -d)"
HOME_B="$(mktemp -d)"
HOME_C="$(mktemp -d)"

(
    echo "--- Running: app.astrosoft.test.DocumentDirtyAndPromptIntegrationTest ---"
    "${JAVA_BIN}" -cp "${CP}" \
        -Duser.home="${HOME_A}" \
        -Dastrosoft.test.unattended=true \
        --add-exports=java.desktop/sun.awt=ALL-UNNAMED \
        --add-opens=java.desktop/sun.awt=ALL-UNNAMED \
        --add-exports=java.desktop/sun.awt.shell=ALL-UNNAMED \
        -Djava.util.logging.config.file=resources/logging.properties \
        -Djava.util.prefs.PreferencesFactory=app.astrosoft.pref.UserPreferencesFactory \
        org.junit.runner.JUnitCore app.astrosoft.test.DocumentDirtyAndPromptIntegrationTest
) > "${LOG_A}" 2>&1 &
PID_A=$!

(
    echo "--- Running: app.astrosoft.ui.test.FloatingDialogsLifecycleTest ---"
    "${JAVA_BIN}" -cp "${CP}" \
        -Duser.home="${HOME_B}" \
        -Dastrosoft.test.unattended=true \
        --add-exports=java.desktop/sun.awt=ALL-UNNAMED \
        --add-opens=java.desktop/sun.awt=ALL-UNNAMED \
        --add-exports=java.desktop/sun.awt.shell=ALL-UNNAMED \
        -Djava.util.logging.config.file=resources/logging.properties \
        -Djava.util.prefs.PreferencesFactory=app.astrosoft.pref.UserPreferencesFactory \
        org.junit.runner.JUnitCore app.astrosoft.ui.test.FloatingDialogsLifecycleTest
) > "${LOG_B}" 2>&1 &
PID_B=$!

(
    echo "--- Running: 6 fast UI smoke suites ---"
    "${JAVA_BIN}" -cp "${CP}" \
        -Duser.home="${HOME_C}" \
        -Dastrosoft.test.unattended=true \
        --add-exports=java.desktop/sun.awt=ALL-UNNAMED \
        --add-opens=java.desktop/sun.awt=ALL-UNNAMED \
        --add-exports=java.desktop/sun.awt.shell=ALL-UNNAMED \
        -Djava.util.logging.config.file=resources/logging.properties \
        -Djava.util.prefs.PreferencesFactory=app.astrosoft.pref.UserPreferencesFactory \
        org.junit.runner.JUnitCore \
            app.astrosoft.ui.test.LegacyScreensRegressionTest \
            app.astrosoft.ui.test.ChartThemeTest \
            app.astrosoft.ui.test.AshtavargaMultiGridTest \
            app.astrosoft.ui.test.TransitChartDialogTest \
            app.astrosoft.ui.test.ModernBirthDataPanelTest \
            app.astrosoft.ui.test.PanchangChartAndTodayTest
) > "${LOG_C}" 2>&1 &
PID_C=$!

for entry in "PID_A:${LOG_A}" "PID_B:${LOG_B}" "PID_C:${LOG_C}"; do
    pid_var="${entry%%:*}"
    log_file="${entry#*:}"
    pid="${!pid_var}"
    if ! wait "${pid}"; then
        FAILED=$((FAILED + 1))
    fi
    cat "${log_file}"
    rm -f "${log_file}"
done
rm -rf "${HOME_A}" "${HOME_B}" "${HOME_C}"

echo "============================================================"
if [ "$FAILED" -eq 0 ]; then
    echo " SUCCESS: All UI smoke tests passed without regressions!"
    exit 0
else
    echo " FAILURE: ${FAILED} test suite(s) failed!"
    exit 1
fi
