#!/bin/sh
# Compiles the program and every test into "out", runs all nine suites and prints a total.
# Run from the repository root (the folder that contains src, test and data).
# Exit code is 0 only if every check passed.
set -e
mkdir -p out
javac -d out $(find src -name '*.java')
javac -d out -cp out test/*.java

total=0
failed=0
for suite in ModelTest FixtureTest LeagueTest TicketTest ShopTest RandomAccessTest StorageTest Week5Test MenuInputTest; do
    line=$(java -cp out "$suite" | grep 'Passed:' | tail -1)
    passed=$(echo "$line" | sed -E 's/.*Passed: *([0-9]+).*/\1/')
    bad=$(echo "$line" | sed -E 's/.*Failed: *([0-9]+).*/\1/')
    printf '%-18s passed %4s   failed %s\n' "$suite" "$passed" "$bad"
    total=$((total + passed))
    failed=$((failed + bad))
done

echo "----------------------------------------"
echo "Total: $total checks passed, $failed failed"
[ "$failed" -eq 0 ]
