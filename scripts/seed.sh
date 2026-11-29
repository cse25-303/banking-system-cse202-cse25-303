#!/usr/bin/env bash
# Inserts the 10 sample customers (password for all: pass123). Safe to run more than once.
cd "$(dirname "$0")/.." || exit 1
mvn -q compile dependency:build-classpath -Dmdep.outputFile=target/cp.txt || exit 1
java -cp "target/classes:$(cat target/cp.txt)" bank.dao.SampleData
