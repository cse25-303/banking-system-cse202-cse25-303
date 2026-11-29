#!/usr/bin/env bash
# Starts the Banking System window.
# In Codespaces: open port 6080 (Ports tab) in the browser first, then run:  bash scripts/run.sh
cd "$(dirname "$0")/.." || exit 1
export DISPLAY="${DISPLAY:-:1}"
mvn -q compile javafx:run
