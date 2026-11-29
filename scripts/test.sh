#!/usr/bin/env bash
# Runs the integration tests. Every line should say PASS.
cd "$(dirname "$0")/.." || exit 1
export DISPLAY="${DISPLAY:-:1}"
mvn -q test-compile dependency:build-classpath -Dmdep.outputFile=target/cp.txt || exit 1
CP="target/classes:target/test-classes:$(cat target/cp.txt)"
FAILED=0
echo "=== Test 1: controllers, core model and database (no screens) ==="
java -cp "$CP" bank.IntegrationTest || FAILED=1
echo
echo "=== Test 2: real JavaFX screens through to the database (needs the desktop) ==="
java -cp "$CP" bank.ui.GuiIntegrationTest || FAILED=1
exit $FAILED
