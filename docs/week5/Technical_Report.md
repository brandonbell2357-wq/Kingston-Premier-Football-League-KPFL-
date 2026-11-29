# KPFL: Technical Report (Week 5)

## 1. Overview

A Java 17 console application. Layers: `model` (domain classes and business rules), `exception` (custom exceptions), `service` (standings, reports, sample data), `storage` (files), `ui` (console menu). The model has no input or output. The menu only collects input, calls the model and prints messages.

## 2. Required OOP features

| Feature | Where |
| --- | --- |
| Encapsulation | Private fields with validating setters in every model class; unmodifiable list views from `getPlayers()`, `getSales()` and similar |
| Inheritance | `Person` -> `Player`, `Coach`, `MatchOfficial`, `LeagueCommissioner`, `Spectator`; `Product` -> `Merchandise`, `FoodItem`; `KPFLException` -> 12 specific exceptions |
| Polymorphism | `describe()` overridden by Person subclasses; `isLowStock()` answered differently by `Merchandise` and `FoodItem` |
| Abstraction | Abstract `Person` and `Product` |
| Relationships | Composition: `Fixture` owns its `Ticket`s and `MatchResult`; `StadiumShop` owns its `Sale`s. Aggregation: `FootballTeam` has `Player`s and `Coach`es; `StadiumShop` has `Product`s. Association: `Fixture` refers to teams, stadium and officials; `Ticket` and `Sale` refer to a `Spectator` |
| Exceptions | Custom checked exceptions for each business rule, caught in `Menu` and reported |
| Persistence | Sequential text files for league data and sales; random access files for products and tickets; saves write temporary files first, then replace the real files |
| Testing | 596 normal, boundary and invalid checks in 9 suites |

## 3. Business rules and where they are enforced

| Rule | Enforced in | Exception |
| --- | --- | --- |
| BR1 team must be registered | `Fixture` / `FootballTeam.isEligibleForFixtures` | `TeamNotEligibleException` |
| BR2 team clash | `FootballLeague.scheduleFixture` (uses `Fixture.clashesWith`) | `SchedulingConflictException` |
| BR3 official clash | `Fixture.assignOfficial` against all fixtures | `SchedulingConflictException` |
| BR4 capacity | `Fixture.sellTickets`, `Stadium.checkCapacity` | `StadiumCapacityExceededException` |
| BR5 negatives | constructors and setters, `MatchResult`, `SaleItem` | `InvalidDataException` |
| BR6 minimum age | `Player.setAge` | `UnderageException` |
| BR7 payment | `Sale.checkPayment`; `FootballLeague.sellTickets(..., amountPaid)` | `InsufficientPaymentException` |
| BR8 result before completion, once only | `Fixture.complete` | `FixtureStateException` |

### Differences from the recommended model

The brief allows changes to the recommended model when they are documented and justified. These are the additions:

| Addition | Reason |
| --- | --- |
| `Sale`, `SaleItem` | A shop transaction has several lines and its own total, tax, payment and change, so it is a class and not fields on `StadiumShop` |
| `StandingsEntry`, `StandingsService` | The league table is rebuilt from completed fixtures, so it is never stored and cannot disagree with the results |
| `TicketCategory` (enum) | General, Grandstand and VIP prices come from one stadium price and a factor, which keeps prices exact |
| `TeamStatus`, `FixtureStatus` (enums) | A fixed set of states that the business rules test (BR1, BR8) |
| `ReportService`, `LeagueFileStorage`, `RandomAccessRecords`, `SampleData` | Reports, file handling and demonstration data are kept out of the model, so the model has no input or output |

## 4. Design points

- **GCT:** shop and ticket prices include 15% GCT. GCT = total x 15 / 115, subtotal = total - GCT, so subtotal + GCT always equals the total. All money is `BigDecimal` rounded to cents.
- **Refused operations change nothing:** sales validate every line and the payment before removing stock; ticket sales check capacity and payment before issuing tickets; updates check a value before applying it.
- **Standings are rebuilt** from completed fixtures rather than stored (`StandingsService`).
- **Loading rebuilds objects through their constructors and the league's methods,** so every rule is checked again and damaged data becomes a `DataFileException`.

### Persistence

| Files in `data/saved/` | Kind | Contents |
| --- | --- | --- |
| `league.txt`, `stadiums.txt`, `officials.txt`, `teams.txt`, `players.txt`, `coaches.txt`, `fixtures.txt`, `spectators.txt`, `sales.txt` | Sequential text, one record per line, fields separated by `\|` (a `\|`, a backslash or a line break inside a value is escaped) | League data and the shop sales history |
| `products.dat` | Random access, fixed 175-byte records | Shop products, so one product can be read by record number |
| `tickets.dat` | Random access, fixed 128-byte records | Sold tickets |

Saving writes every file to a temporary name and then replaces the real files, so a failed save does not damage the previous save. Loading rebuilds objects through their constructors and the league's methods, so every rule is checked again and a damaged file produces a `DataFileException`. The fixed record sizes are why some values have a maximum length (see section 6).

## 5. Week 5 changes

| Change | Files |
| --- | --- |
| Persist the shop sales history (`sales.txt`) and restore it on load (fixes defect D1) | `LeagueFileStorage`, `Sale`, `SaleItem`, `StadiumShop` |
| Unique jersey numbers when a player is updated (D2) | `FootballTeam.changeJerseyNumber`, `findPlayer`, `findCoach` |
| Ticket sales take payment and show subtotal, GCT, total, change (G2) | `FootballLeague.sellTickets(..., amountPaid)`, `Sale.gctIncludedIn`, `Menu` |
| Update team, player, coach, stadium; set official availability (G1) | `Menu` |
| `Week5Test` and `run-tests` scripts | `test/Week5Test.java`, `run-tests.sh`, `run-tests.ps1` |
| Input layer: every question loops until the answer is valid; `cancel` and end of input leave a form (D3) | `Menu` (`ask`, `askText`, `askInt`, `askMoney`, `askDate`, `askTime`, `askYesNo`, `askExisting`, `askNewId`, `perform`) |
| Strict yes/no answers (D4) | `Menu.askYesNo`, `Menu.confirmExitWithoutSaving` |
| Length limits that match the fixed-length record files, so anything accepted can be saved (D5) | `Menu` (uses the constants in `RandomAccessRecords`) |
| Player and coach IDs compared without regard to case when adding and removing (D6) | `FootballTeam` |
| Money and capacity limits; exponent amounts such as `1E3` normalised (D7) | `Menu.parseMoney`, `Menu.capacityCheck`, `Menu.productPriceCheck` |
| Confirmation before recording a result and before removing a player or coach (D8) | `Menu.recordResult`, `Menu.removeFromSquad` |
| "Nothing to work with yet" messages instead of questions that cannot be answered (D9) | `Menu.hasTeams`, `hasProducts`, `hasScheduledFixtures` and the guards in each form |
| Failed searches ask again, a blank search lists everything, removing a player or coach asks for confirmation (G3) | `Menu.searchTeams`, `searchPlayers`, `searchStadiums`, `searchFixtures`, `removeFromSquad` |
| `MenuInputTest` drives the real `Menu` with scripted answers | `test/MenuInputTest.java` |

See `Week5_Test_Report.md` for the evidence.

### Input design

`Menu` does not duplicate the business rules. Each question passes the typed value to a `Check` that calls the model's own validation on a throw-away object (for example `new Player().setAge(v)`, `new Stadium().setSeatingCapacity(v)`, `new FootballTeam(team).setSquadSize(v)` on a copy), so the rule exists once, in the model. Rules that need several answers together (BR2, BR3) are still enforced by `FootballLeague` when the form is submitted; the Create Fixture and Assign Official forms then ask only for the part that clashed (date and time, or the official) again. `ask` throws a private `CancelledException` for `cancel` and for the end of the input, and `perform` catches it, so no retry loop can run forever when the input stops.

## 6. Limitations and future work

- A clash means an identical date and time (group decision); a minimum gap between matches is not enforced.
- The saved record files have fixed field sizes, so some values have maximum lengths: product ID 10 characters, product and team names 30, size 10, spectator ID 15, fixture ID 12. The menu enforces them when the value is typed; the model classes themselves do not.
- The menus are tested by scripted input (`MenuInputTest`); the screen layout is checked by eye.
- Single user, no login. Possible extensions from the brief: top scorers, cards and suspensions, transfers, JavaFX, a database, role-based login, PDF or CSV export.
- The minimum player age (16) is an assumption to confirm with the lecturer.
- The Week 5 UML needs a few operations added (listed in the test report, section 6).

## 7. AI assistance and sources

In Week 5, Claude was used to review the integrated program, to help find the defects listed in `Week5_Test_Report.md` and `Week5_Change_Log.md`, and to draft code (the menu input handling and related fixes), tests (`MenuInputTest`), scripts and documents. Roshaun Irving reviewed the output and ran the tests, and the group made the design decisions (for example the minimum player age of 16 and the clash rule); each member can explain the parts credited to them; what each member did is in their row of the contribution log. The results of the test runs are in `Week5_Test_Report.md`. Only the Java standard library was used.
