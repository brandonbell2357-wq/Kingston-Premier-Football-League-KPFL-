KINGSTON PREMIER FOOTBALL LEAGUE (KPFL)
=======================================

The Kingston Premier Football League (KPFL) requires a group of three to five members to create an object-oriented solution to manage their football competition. The KPFL consists of football teams, players, coaches, match officials, stadiums, fixtures, ticket sales, merchandise, and match-day operations.

This repository holds the group's six-week object-oriented programming project.

Group members
-------------

-Lamar Martin - 2508314
-Brandon Bell - 2510297
-Landon Williams - 2509802
-Theo-Jean Forester - 2506933
-Roshaun Irving - 2405395


Repository layout
-----------------

- src/model: Domain classes such as Person, FootballTeam, Fixture and Product
- src/exception: Custom exceptions for the business rules
- src/service: League and shop logic that enforces the business rules
- src/storage: Saving and loading data from files
- src/ui: The console menu
- test: Unit tests
- data/sample: Sample data files used for demonstrations and tests
- docs: Design documents, the UML diagram and the contribution log


How to compile and run
----------------------

Requires a JDK, Java 17 or later (check with java -version and javac -version). Run every command from the repository root, the folder that contains src, test and data. Do not run from inside src or src/ui.

Compile

Windows (PowerShell):

    mkdir out -Force
    javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName

Mac or Linux:

    mkdir -p out
    javac -d out $(find src -name '*.java')

Run the program

    java -cp out ui.Main

Menu option 5 saves the data to data/saved/ and exits. The next run loads the saved data. The data/saved/ folder is ignored by Git.

Run the tests

The tests are plain Java programs in test/ (no JUnit). Each prints Passed: N Failed: 0.

    javac -d out -cp out test/ModelTest.java
    java -cp out ModelTest

Repeat for FixtureTest, LeagueTest, TicketTest, ShopTest, RandomAccessTest and StorageTest.

