# KPFL: Demonstration Script (10 to 15 minutes)

Every member must speak and answer at least one technical question. Fill in the presenter column. Use the demonstration data (delete `data/saved` first) and also type some live input.

| Min | Presenter | Do this | Say |
| --- | --- | --- | --- |
| 0:00 | [ ] | Slide 1-2 | The system, the team, who did what |
| 1:00 | [ ] | Slide 3-4: UML and layers | Inheritance, composition and aggregation choices |
| 3:00 | [ ] | Start the program. Reports > Standings | Demonstration data loads |
| 3:30 | [ ] | Fixtures > Create fixture with `T05` (pending) | BR1 refused. Then Team menu 2: approve `T05` and create `F01` T05 v T01 at S01, 2026-12-05 15:00 |
| 5:00 | [ ] | Create `F02` for T01 at the same date and time | BR2 refused |
| 5:30 | [ ] | Create `F03` T03 v T04 at S02 same time; assign O01 to F01 then F03 | BR3 refused |
| 6:30 | [ ] | Record result F01 2-2, try a second result, try -1 | BR8 and BR5; standings update (3/1/0) |
| 7:30 | [ ] | Tickets: buy 2 General for F03 (new spectator); pay too little; then enough | Subtotal, GCT, total, change; BR7 |
| 9:00 | [ ] | Shop: sell an item, pay too little, then enough; show the receipt | GCT = total x 15 / 115 |
| 10:00 | [ ] | Update menus: change a jersey to a taken number; player age 15 | Validation and custom exceptions |
| 11:00 | [ ] | Save and exit. Start again. Reports > Shop sales and Fixtures | Persistence; sequential and random access files; sales history fixed in Week 5 |
| 12:30 | [ ] | Slide: testing. Show `./run-tests.sh` | 596 checks, normal, boundary and invalid |
| 13:30 | [ ] | Questions | |

Likely questions: where is polymorphism (`describe()`, `isLowStock()`); composition vs aggregation (Fixture-Ticket vs Team-Player); why `FootballLeague` enforces clashes (needs all fixtures); how GCT is worked out; how loading re-checks rules; what a random access record is (fixed length, `seek`).
