import exception.*;
import model.*;
import service.SampleData;
import storage.LeagueFileStorage;
import ui.Menu;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Menu input tests (plain Java, no libraries). Each test types a scripted list of answers into the real
 * console Menu and checks (1) that a wrong answer prints a reason and asks the same question again instead of
 * leaving the form, (2) that the form still finishes with the right result once a valid answer is typed,
 * (3) that "cancel" and the end of the input leave a form cleanly without changing anything or hanging, and
 * (4) that values which could not be saved to the fixed-length files are refused when they are typed.
 * Run from the project root after compiling src into "out":
 *   javac -d out -cp out test/MenuInputTest.java
 *   java -cp out MenuInputTest
 */
public class MenuInputTest {

    private static int passed = 0;
    private static int failed = 0;
    private static boolean lastRunHung = false;

    private interface Action {
        void run() throws Exception;
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL: " + name);
        }
    }

    private static void expect(String name, Class<? extends Exception> type, Action action) {
        try {
            action.run();
            failed++;
            System.out.println("FAIL: " + name + " (no exception thrown)");
        } catch (Exception e) {
            if (type.isInstance(e)) {
                passed++;
            } else {
                failed++;
                System.out.println("FAIL: " + name + " (threw " + e.getClass().getSimpleName() + ": " + e.getMessage() + ")");
            }
        }
    }

    /*
      Types the lines into a new Menu (starting at the main menu) and returns everything the Menu printed.
      When the lines run out the Menu must close by itself; if it does not within 10 seconds,
      lastRunHung is set (a retry loop that never ends).
     */
    private static String run(FootballLeague league, String... lines) throws Exception {
        InputStream oldIn = System.in;
        PrintStream oldOut = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try {
            System.setIn(new ByteArrayInputStream((String.join("\n", lines) + "\n").getBytes(StandardCharsets.UTF_8)));
            System.setOut(new PrintStream(buffer, true, "UTF-8"));
            Menu menu = new Menu(league);
            Thread worker = new Thread(menu::run);
            worker.setDaemon(true);
            worker.start();
            worker.join(10_000);
            lastRunHung = worker.isAlive();
        } finally {
            System.setIn(oldIn);
            System.setOut(oldOut);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    private static boolean has(String output, String text) {
        return output.contains(text);
    }

    private static FootballLeague sample() throws Exception {
        return SampleData.createLeague();
    }

    private static LocalDate day(String text) {
        return LocalDate.parse(text);
    }

    public static void main(String[] args) throws Exception {
        menuChoices();
        createFixtureLoops();
        schedulingConflictLoop();
        assignOfficialLoops();
        cancelAndEndOfInput();
        registerTeamLoops();
        playerAndCoachLoops();
        removeAndUpdateLoops();
        stadiumAndOfficialLoops();
        resultLoops();
        ticketLoops();
        shopLoops();
        searchLoops();
        guardsOnEmptyLeague();
        caseInsensitiveIds();

        System.out.println();
        System.out.println("Menu input tests - Passed: " + passed + "   Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ---------- Menu choices ----------

    private static void menuChoices() throws Exception {
        String out = run(sample(), "abc", "99", "0", "-1", "", "4", "6");
        check("menu: text instead of a number is refused", has(out, "Enter a number, not text."));
        check("menu: out-of-range number is refused", has(out, "Enter a number from 1 to 5."));
        check("menu: still reached the reports menu after wrong answers", has(out, "--- 4. Management Reports ---"));
        check("menu: ends cleanly when the input runs out", !lastRunHung && has(out, "Goodbye!"));
    }

    // ---------- Create fixture: the exact problem reported (nothing typed was found, form ended at once) ----------

    private static void createFixtureLoops() throws Exception {
        FootballLeague league = sample();
        String out = run(league, "2", "3",
                "SW2",
                "3232", "T05", "T06", "T01",          // home team: unknown, pending, suspended, valid
                "112313", "T01", "T02",               // away team: unknown, same team, valid
                "233", "S01",                         // stadium: unknown, valid
                "25415-2525-255", "2026-02-30", "2026-12-05",   // date: nonsense, impossible, valid
                "25:99", "3pm", "15:00");              // time: nonsense, nonsense, valid
        check("fixture: unknown home team is asked again", has(out, "No team with registration number 3232."));
        check("fixture: pending home team is refused (BR1)", has(out, "Cavalier SC cannot be placed in a fixture (status: PENDING)"));
        check("fixture: suspended home team is refused (BR1)", has(out, "Arnett Gardens cannot be placed in a fixture (status: SUSPENDED)"));
        check("fixture: unknown away team is asked again", has(out, "No team with registration number 112313."));
        check("fixture: a team cannot play itself", has(out, "A team cannot play itself."));
        check("fixture: unknown stadium is asked again", has(out, "No stadium with ID 233."));
        check("fixture: nonsense date is asked again", has(out, "That is not a valid date."));
        check("fixture: nonsense time is asked again", has(out, "That is not a valid time."));
        check("fixture: created once every answer was valid", has(out, "Fixture created: SW2"));
        Fixture created = league.findFixture("SW2");
        check("fixture: stored with the valid answers", created.getHomeTeam().getRegistrationNumber().equals("T01")
                && created.getAwayTeam().getRegistrationNumber().equals("T02")
                && created.getStadium().getStadiumId().equals("S01")
                && created.getDate().equals(day("2026-12-05")) && created.getTime().equals(LocalTime.of(15, 0)));
        check("fixture: only one fixture was created", league.getFixtures().size() == 1);

        FootballLeague second = sample();
        String out2 = run(second, "2", "3", "ABCDEFGHIJKLM", "ABCDEFGHIJKL", "T01", "T02", "S01", "2026-12-05", "15:00",
                "3", "abcdefghijkl", "F2", "T03", "T04", "S01", "2026-12-06", "15:00");
        check("fixture: ID too long for the ticket file is refused", has(out2, "A fixture ID can have at most 12 characters"));
        check("fixture: duplicate ID is refused (same ID in a different case)", has(out2, "A fixture with ID abcdefghijkl already exists."));
        check("fixture: both valid fixtures exist", second.getFixtures().size() == 2);
    }

    private static void schedulingConflictLoop() throws Exception {
        FootballLeague league = sample();
        league.scheduleFixture("F01", "T01", "T02", "S01", day("2026-12-05"), LocalTime.of(15, 0));
        String out = run(league, "2", "3", "F02", "T01", "T03", "S02",
                "2026-12-05", "15:00",      // BR2: T01 already plays at this date and time
                "2026-12-05", "18:00");     // different time: allowed
        check("fixture: BR2 clash is reported", has(out, "Harbour View FC already plays in F01"));
        check("fixture: after a clash the form asks for another date/time", has(out, "Choose a different date or time."));
        check("fixture: second fixture created at the new time", league.getFixtures().size() == 2
                && league.findFixture("F02").getTime().equals(LocalTime.of(18, 0)));

        FootballLeague none = new FootballLeague("Empty");
        String out2 = run(none, "2", "3");
        check("fixture: refuses to start without two registered teams", has(out2, "A fixture needs two REGISTERED teams"));
    }

    private static void assignOfficialLoops() throws Exception {
        FootballLeague league = sample();
        String none = run(league, "2", "4");
        check("assign: says so when there is no fixture yet", has(none, "There are no fixtures yet."));

        league.scheduleFixture("F01", "T01", "T02", "S01", day("2026-12-05"), LocalTime.of(15, 0));
        league.scheduleFixture("F02", "T03", "T04", "S02", day("2026-12-05"), LocalTime.of(15, 0));
        String out = run(league, "2", "4", "Alvin Brown", "F01", "Garnet WEilliams", "O01",
                "4", "F02", "O01", "O02");   // O01 already works F01 at that time: BR3, then O02
        check("assign: unknown fixture is asked again", has(out, "No fixture with ID Alvin Brown."));
        check("assign: unknown official is asked again", has(out, "No match official with ID Garnet WEilliams."));
        check("assign: official assigned", league.findFixture("F01").getOfficials().size() == 1);
        check("assign: BR3 clash is reported and another official can be chosen",
                has(out, "Daniel Brown is already assigned to F01") && league.findFixture("F02").hasOfficial(league.findOfficial("O02")));
        check("assign: the clashing official was not assigned", !league.findFixture("F02").hasOfficial(league.findOfficial("O01")));

        league.findOfficial("O03").setAvailable(true);
        String out2 = run(league, "2", "9", "O03", "perhaps", "no", "4", "F01", "O03", "O02");
        check("availability: y/n answer is validated", has(out2, "Please answer y or n."));
        check("availability: 'no' marks the official unavailable", !league.findOfficial("O03").isAvailable());
        check("assign: unavailable official is refused and the form continues", has(out2, "marked as unavailable"));
    }

    // ---------- cancel and end of input ----------

    private static void cancelAndEndOfInput() throws Exception {
        FootballLeague league = sample();
        String out = run(league, "2", "1", "S09", "Cancel Ground", "cancel");
        check("cancel: leaves the form", has(out, "Cancelled."));
        check("cancel: nothing was registered", league.getStadiums().size() == 2);
        check("cancel: the menu still works afterwards", has(out, "Goodbye!") && !lastRunHung);

        FootballLeague league2 = sample();
        String out2 = run(league2, "2", "3", "SW2", "T01", "T02");   // input ends in the middle of the form
        check("end of input: does not hang inside a form", !lastRunHung);
        check("end of input: nothing was created", league2.getFixtures().isEmpty());
        check("end of input: program exits cleanly", has(out2, "Goodbye!"));

        FootballLeague league3 = sample();
        run(league3, "1", "1", "T07", "New Team", "Kingston", "abc");   // input ends while a loop is retrying
        check("end of input: does not hang while retrying an invalid number", !lastRunHung && league3.getTeams().size() == 6);
    }

    // ---------- teams, players, coaches ----------

    private static void registerTeamLoops() throws Exception {
        FootballLeague league = sample();
        String out = run(league, "1", "1",
                "T01", "", "T07",                       // reg no: taken, blank, valid
                "Harbour View FC", "Spanish Town FC",   // name: taken, valid
                "", "St Catherine",                     // parish: blank, valid
                "0", "abc", "-5", "20");                // squad size: too small, text, negative, valid
        check("team: taken registration number is refused", has(out, "A team with ID T01 already exists."));
        check("team: blank answer is refused", has(out, "This cannot be blank."));
        check("team: taken name is refused", has(out, "A team named Harbour View FC already exists."));
        check("team: squad size of 0 is refused", has(out, "Squad size must be at least 1"));
        check("team: text squad size is refused", has(out, "Enter a whole number"));
        FootballTeam team = league.findTeam("T07");
        check("team: registered as PENDING once everything was valid", team.getStatus() == TeamStatus.PENDING
                && team.getSquadSize() == 20 && team.getParish().equals("St Catherine"));

        String out2 = run(league, "1", "2", "T99", "T07", "1");   // approve
        check("status: unknown team asked again", has(out2, "No team with registration number T99."));
        check("status: team approved", league.findTeam("T07").getStatus() == TeamStatus.REGISTERED);
    }

    private static void playerAndCoachLoops() throws Exception {
        FootballLeague league = sample();
        String out = run(league, "1", "5", "T01", "1",
                "t01-p1", "P9",                 // ID: taken (different case), valid
                "Test Player",
                "abc", "15", "16",              // age: text, underage, valid
                "Male", "Midfielder",
                "100", "0", "9", "10",          // jersey: too high, too low, taken, valid
                "Active");
        check("player: taken ID refused (case ignored)", has(out, "A player with ID t01-p1 already exists."));
        check("player: text age refused", has(out, "Enter a whole number"));
        check("player: underage refused (minimum age rule)", has(out, "A player must be at least 16 years old"));
        check("player: jersey out of range refused", has(out, "Jersey number must be between 1 and 99"));
        check("player: taken jersey refused", has(out, "Jersey number 9 is already taken"));
        Player added = league.findTeam("T01").findPlayer("P9");
        check("player: added with the valid answers", added.getAge() == 16 && added.getJerseyNumber() == 10);

        FootballLeague full = sample();
        FootballTeam tiny = new FootballTeam("T07", "Tiny FC", "Kingston", 1);
        tiny.addPlayer(new Player("T07-P1", "Only Player", 20, "Male", "Forward", 7, "Active"));
        full.registerTeam(tiny);
        String out2 = run(full, "1", "5", "T07", "1");
        check("player: full squad is reported before any question", has(out2, "squad is full") && !has(out2, "Player ID"));

        String out3 = run(league, "1", "5", "T02", "2", "T02-C1", "C77", "New Coach", "200", "50", "Male", "Level 1", "Assistant");
        check("coach: taken ID refused", has(out3, "A coach with ID T02-C1 already exists."));
        check("coach: impossible age refused", has(out3, "Age must be between 0 and 120"));
        check("coach: added once valid", league.findTeam("T02").findCoach("C77").getAge() == 50);
    }

    private static void removeAndUpdateLoops() throws Exception {
        FootballLeague league = sample();
        String out = run(league, "1", "6", "T01", "1", "nobody", "t01-p1", "maybe", "n");
        check("remove: unknown player asked again", has(out, "No player with ID nobody is on this team."));
        check("remove: answer must be y or n", has(out, "Please answer y or n."));
        check("remove: 'n' keeps the player", league.findTeam("T01").getPlayers().size() == 2);
        run(league, "1", "6", "T01", "1", "t01-p1", "yes");
        check("remove: 'yes' removes the player, ID case ignored", league.findTeam("T01").getPlayers().size() == 1);
        run(league, "1", "6", "T01", "2", "t01-c1", "y");
        check("remove: coach removed, ID case ignored", league.findTeam("T01").getCoaches().isEmpty());
        String out2 = run(league, "1", "6", "T01", "2");
        check("remove: says so when the team has no coaches", has(out2, "has no coaches to remove."));

        String out3 = run(league, "1", "7", "T01", "Portmore United", "Harbour View FC", "", "0", "x", "30");
        check("update team: name of another team refused", has(out3, "A team named Portmore United already exists."));
        check("update team: squad size below 1 refused", has(out3, "Squad size must be at least 1"));
        String out3b = run(league, "1", "7", "T02", "", "", "1", "25");
        check("update team: squad size below the players on the team refused", has(out3b, "Squad size cannot be less than the 2 players"));
        check("update team: own name and blank parish accepted, squad changed", league.findTeam("T01").getSquadSize() == 30
                && league.findTeam("T01").getName().equals("Harbour View FC") && league.findTeam("T01").getParish().equals("Kingston"));

        String out4 = run(league, "1", "8", "T02", "1", "T02-P1", "15", "16", "", "1", "2", "");
        check("update player: underage refused", has(out4, "A player must be at least 16"));
        check("update player: jersey taken by a teammate refused", has(out4, "Jersey number 1 is already taken by Portmore United Keeper."));
        check("update player: valid values applied", league.findTeam("T02").findPlayer("T02-P1").getAge() == 16
                && league.findTeam("T02").findPlayer("T02-P1").getJerseyNumber() == 2);
    }

    // ---------- stadiums and officials ----------

    private static void stadiumAndOfficialLoops() throws Exception {
        FootballLeague league = sample();
        String out = run(league, "2", "1",
                "S01", "S09",                         // ID: taken, valid
                "Test Ground", "Spanish Town",
                "0", "abc", "1000000", "5000",        // capacity: zero, text, too big, valid
                "Good",
                "-5", "abc", "1.234", "900.50");       // price: negative, text, 3 decimals, valid
        check("stadium: taken ID refused", has(out, "A stadium with ID S01 already exists."));
        check("stadium: zero capacity refused", has(out, "Seating capacity must be greater than 0"));
        check("stadium: capacity too large refused", has(out, "cannot be more than 999999"));
        check("stadium: negative price refused", has(out, "Ticket price cannot be null or negative."));
        check("stadium: price with 3 decimals refused", has(out, "at most 2 decimal places"));
        Stadium stadium = league.findStadium("S09");
        check("stadium: registered with the valid answers", stadium.getSeatingCapacity() == 5000
                && stadium.getTicketPrice().compareTo(new BigDecimal("900.50")) == 0);

        String out2 = run(league, "2", "8", "S09", "Excellent", "0", "8000", "");
        check("update stadium: zero capacity refused", has(out2, "Seating capacity must be greater than 0"));
        check("update stadium: valid values applied, blank price kept", league.findStadium("S09").getSeatingCapacity() == 8000
                && league.findStadium("S09").getFieldCondition().equals("Excellent")
                && league.findStadium("S09").getTicketPrice().compareTo(new BigDecimal("900.50")) == 0);

        String out3 = run(league, "2", "2", "O01", "O09", "Sam Test", "-3", "37", "Male", "Referee", "Junior");
        check("official: taken ID refused", has(out3, "A match official with ID O01 already exists."));
        check("official: negative age refused", has(out3, "Age must be between 0 and 120"));
        check("official: registered once valid", league.findOfficial("O09").getAge() == 37);
    }

    // ---------- results ----------

    private static void resultLoops() throws Exception {
        FootballLeague league = sample();
        league.scheduleFixture("F01", "T01", "T02", "S01", day("2026-12-05"), LocalTime.of(15, 0));
        String out = run(league, "2", "5", "F99", "F01", "-1", "abc", "2", "1", "maybe", "n");
        check("result: unknown fixture asked again", has(out, "No fixture with ID F99."));
        check("result: negative goals refused (BR5)", has(out, "Home goals cannot be negative"));
        check("result: text goals refused", has(out, "Enter a whole number"));
        check("result: answering 'n' records nothing", !league.findFixture("F01").isCompleted());

        String out2 = run(league, "2", "5", "F01", "2", "1", "y");
        check("result: recorded after confirmation", league.findFixture("F01").isCompleted()
                && league.findFixture("F01").getResult().getHomeGoals() == 2);
        check("result: standings are shown", has(out2, "Result recorded") && has(out2, "Harbour View FC"));

        String out3 = run(league, "2", "5");
        check("result: says so when every fixture is completed", has(out3, "Every fixture has already been completed."));
        String out4 = run(league, "2", "4");
        check("assign: completed fixtures are not offered", has(out4, "Every fixture has already been completed."));
    }

    // ---------- tickets ----------

    private static void ticketLoops() throws Exception {
        FootballLeague league = sample();
        String none = run(league, "3", "1");
        check("tickets: says so when there is no fixture", has(none, "No fixture has tickets on sale."));

        league.scheduleFixture("F01", "T01", "T02", "S02", day("2026-12-05"), LocalTime.of(15, 0));
        String out = run(league, "3", "1", "F77", "F01", "", "SP01", "9", "x", "1",
                "0", "7001", "abc", "2",         // quantity: zero, too many, text, valid
                "1000", "abc", "2000");          // payment: too low (BR7), text, enough
        check("tickets: unknown fixture asked again", has(out, "No fixture with ID F77."));
        check("tickets: blank spectator ID asked again", has(out, "A spectator ID is needed"));
        check("tickets: category outside the list asked again", has(out, "Enter a number from 1 to 3."));
        check("tickets: quantity 0 refused", has(out, "Ticket quantity must be at least 1"));
        check("tickets: quantity above the seats left refused (BR4)", has(out, "Only 7000 seats are left."));
        check("tickets: payment too low refused and asked again (BR7)", has(out, "Payment refused"));
        check("tickets: sold once the payment covered the total", league.findFixture("F01").getTickets().size() == 2
                && has(out, "2 ticket(s) sold."));

        String out2 = run(league, "3", "1", "F01", "SP9", "New Person", "abc", "-4", "35", "Female", "1", "1", "1000");
        check("tickets: new spectator age is validated", has(out2, "Age must be between 0 and 120"));
        check("tickets: new spectator was registered and bought a ticket", league.findSpectator("SP9").getAge() == 35
                && league.findFixture("F01").getTickets().size() == 3);
    }

    // ---------- shop ----------

    private static void shopLoops() throws Exception {
        FootballLeague league = sample();
        String out = run(league, "3", "2", "2",
                "M01", "ABCDEFGHIJK", "M10",                                     // ID: taken, 11 characters, valid
                "ABCDEFGHIJKLMNOPQRSTUVWXYZ123456", "ABCDEFGHIJKLMNOPQRSTUVWXYZ1234",  // name: 32, 30
                "-5", "abc", "0", "4500.00",                                     // price
                "-1", "x", "3",                                                  // stock
                "ABCDEFGHIJKL", "L",                                             // size: 12 chars, valid
                "ABCDEFGHIJKLMNOPQRSTUVWXYZ12345", "KPFL");                      // team: 31 chars, valid
        check("shop: taken product ID refused", has(out, "A product with ID M01 already exists."));
        check("shop: 11-character ID refused (would not fit products.dat)", has(out, "A product ID can have at most 10 characters"));
        check("shop: 32-character name refused", has(out, "The name can have at most 30 characters"));
        check("shop: negative and zero price refused", has(out, "Product price must be greater than 0."));
        check("shop: negative stock refused", has(out, "Stock cannot be negative"));
        check("shop: long size refused", has(out, "The size can have at most 10 characters"));
        check("shop: long team refused", has(out, "The team can have at most 30 characters"));
        Product added = league.getShop().findProduct("M10");
        check("shop: product added once valid", added.getStockQuantity() == 3 && added.getName().length() == 30);

        Path folder = Files.createTempDirectory("kpfl-menu-test");
        LeagueFileStorage storage = new LeagueFileStorage(folder);
        boolean saved;
        try {
            storage.save(league);
            saved = storage.load().getShop().findProduct("M10").getName().length() == 30;
        } catch (Exception e) {
            saved = false;
        }
        check("shop: a product that passed the checks can be saved and reloaded", saved);

        String out2 = run(league, "3", "2", "3", "F10", "Cola", "200", "10", "maybe", "yes");
        check("shop: y/n answer is validated", has(out2, "Please answer y or n."));
        check("shop: 'yes' makes it a beverage", ((FoodItem) league.getShop().findProduct("F10")).isBeverage());

        String out3 = run(league, "3", "2", "4", "ZZZ", "m02", "0", "abc", "5");
        check("restock: unknown product asked again", has(out3, "No product with ID ZZZ"));
        check("restock: quantity 0 refused", has(out3, "Restock quantity must be at least 1"));
        check("restock: stock increased once valid", league.getShop().findProduct("M02").getStockQuantity() == 10);

        String out4 = run(league, "3", "2", "5", "M02", "0", "-3", "abc", "1300.00");
        check("price: zero and negative refused", has(out4, "Product price must be greater than 0."));
        check("price: changed once valid", league.getShop().findProduct("M02").getPrice().compareTo(new BigDecimal("1300.00")) == 0);

        String out5 = run(league, "3", "3", "", "ZZZ", "M02", "abc", "-1", "2", "", "abc", "100", "5000");
        check("transaction: unknown product does not end the sale", has(out5, "Not added") || has(out5, "No product with ID ZZZ"));
        check("transaction: quantity is asked until valid", has(out5, "Enter a whole number") && has(out5, "Quantity must be at least 1"));
        check("transaction: payment below the total is refused (BR7)", has(out5, "Payment refused"));
        check("transaction: sale completed and stock reduced", league.getShop().getSales().size() == 1
                && league.getShop().findProduct("M02").getStockQuantity() == 8);
    }

    // ---------- searches ----------

    private static void searchLoops() throws Exception {
        FootballLeague league = sample();
        String out = run(league, "1", "4", "zzz", "");
        check("search players: no match says so and asks again", has(out, "No players found matching: zzz"));
        check("search players: blank shows everyone", has(out, "Harbour View FC Striker") && has(out, "Arnett Gardens Keeper"));

        String out2 = run(league, "1", "3", "nowhere", "portmore");
        check("search teams: no match says so and asks again", has(out2, "No teams found matching: nowhere"));
        check("search teams: finds a team by name", has(out2, "Portmore United"));

        String out3 = run(league, "2", "6", "xyz", "national");
        check("search stadiums: no match asks again, then finds", has(out3, "No stadiums found matching: xyz") && has(out3, "National Stadium"));

        String none = run(league, "2", "7");
        check("search fixtures: says so when there are none", has(none, "There are no fixtures yet."));
        league.scheduleFixture("F01", "T01", "T02", "S01", day("2026-12-05"), LocalTime.of(15, 0));
        String out4 = run(league, "2", "7", "2027", "scheduled");
        check("search fixtures: no match asks again, then finds", has(out4, "No fixtures found matching: 2027") && has(out4, "F01"));
    }

    // ---------- nothing to work with ----------

    private static void guardsOnEmptyLeague() throws Exception {
        FootballLeague empty = new FootballLeague("Empty");
        String out = run(empty, "1", "2", "3", "5", "6", "7", "8");
        check("empty league: team forms say there are no teams", has(out, "No teams are registered yet."));
        String out2 = run(empty, "2", "5", "8", "9", "10", "3", "2", "4", "5", "6", "3");
        check("empty league: result form says there are no fixtures", has(out2, "There are no fixtures yet."));
        check("empty league: stadium update says there are no stadiums", has(out2, "There are no stadiums yet."));
        check("empty league: official form says there are no officials", has(out2, "There are no match officials yet."));
        check("empty league: shop forms say there are no products", has(out2, "The shop has no products yet."));
        check("empty league: nothing hangs", !lastRunHung);
    }

    // ---------- the model fix behind the menu ----------

    private static void caseInsensitiveIds() throws Exception {
        FootballTeam team = new FootballTeam("T01", "Test FC", "Kingston", 5);
        team.addPlayer(new Player("P1", "A", 20, "Male", "Forward", 9, "Active"));
        team.addCoach(new Coach("C1", "B", 40, "Male", "Level 1", "Head Coach"));
        expect("model: same player ID in another case is a duplicate",
                DuplicateEntryException.class, () -> team.addPlayer(new Player("p1", "B", 21, "Male", "Forward", 10, "Active")));
        expect("model: same coach ID in another case is a duplicate",
                DuplicateEntryException.class, () -> team.addCoach(new Coach("c1", "C", 41, "Male", "Level 1", "Assistant")));
        team.removePlayer("p1");
        team.removeCoach("c1");
        check("model: players and coaches can be removed with the ID in another case",
                team.getPlayers().isEmpty() && team.getCoaches().isEmpty());
        expect("model: removing an unknown player still fails", NotFoundException.class, () -> team.removePlayer("nobody"));
    }
}
