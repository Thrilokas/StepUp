#!/bin/bash
# StepUp - compile and run (Java 17+)
cd "$(dirname "$0")"
javac -d out $(find src -name "*.java") && java -cp out stepup.Main
