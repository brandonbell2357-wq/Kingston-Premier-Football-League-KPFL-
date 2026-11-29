# Compiles the program and every test into "out", runs all nine suites and prints a total.
# Run from the repository root (the folder that contains src, test and data).
New-Item -ItemType Directory -Force out | Out-Null
javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
if ($LASTEXITCODE -ne 0) { exit 1 }
javac -d out -cp out (Get-ChildItem test -Filter *.java).FullName
if ($LASTEXITCODE -ne 0) { exit 1 }

$total = 0
$failed = 0
foreach ($suite in "ModelTest","FixtureTest","LeagueTest","TicketTest","ShopTest","RandomAccessTest","StorageTest","Week5Test","MenuInputTest") {
    $line = (java -cp out $suite | Select-String "Passed:" | Select-Object -Last 1).Line
    if ($line -match "Passed:\s*(\d+)\s+Failed:\s*(\d+)") {
        $p = [int]$Matches[1]; $f = [int]$Matches[2]
    } else {
        $p = 0; $f = 1
    }
    "{0,-18} passed {1,4}   failed {2}" -f $suite, $p, $f
    $total += $p
    $failed += $f
}
"----------------------------------------"
"Total: $total checks passed, $failed failed"
if ($failed -ne 0) { exit 1 }
