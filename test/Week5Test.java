import exception.*;
import model.*;
import service.ReportService;
import service.SampleData;
import storage.LeagueFileStorage;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Week 5 integration and regression tests (plain Java, no libraries).
 * Covers: the sales-history persistence fix, jersey uniqueness on update, ticket payment (BR7),
 * boundary values for the update operations, and one full match-day lifecycle that crosses
 * every module (teams -> fixtures -> officials -> results -> tickets -> shop -> save -> reload -> reports).
 * Run from the project root after compiling src into "out":
 *   javac -d out -cp out test/Week5Test.java
 *   java -cp out Week5Test
 */
public class Week5Test {

    private static int passed = 0;
    private static int failed = 0;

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

    private static BigDecimal m(String text) {
        return new BigDecimal(text);
    }

    private static Path tempFolder() throws Exception {
        return Files.createTempDirectory("kpfl-week5");
    }

    private static Sale sell(FootballLeague league, Spectator customer, BigDecimal paid, Object... productAndQty)
            throws Exception {
        StadiumShop shop = league.getShop();
        Sale sale = shop.startSale(customer);
        for (int i = 0; i < productAndQty.length; i += 2) {
            sale.addItem(shop.findProduct((String) productAndQty[i]), (Integer) productAndQty[i + 1]);
        }
        return shop.completeSale(sale, paid);
    }

    public static void main(String[] args) throws Exception {
        salesPersistence();
        jerseyUpdate();
        ticketPayment();
        updateBoundaries();
        fullLifecycle();
        System.out.println("Passed: " + passed + "   Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ---------- Regression: the shop sales history must survive save and reload ----------
    private static void salesPersistence() throws Exception {
        FootballLeague league = SampleData.createLeague();
        Spectator ann = new Spectator("SP1", "Ann Lee", 30, "Female");
        league.addSpectator(ann);
        Sale s1 = sell(league, ann, m("1000.00"), "F01", 2, "F03", 1);          // 700 + 150 = 850
        Sale s2 = sell(league, null, m("5000.00"), "M01", 1);                  // walk-in, 4500
        check("sale ids are SALE0001/SALE0002", s1.getSaleId().equals("SALE0001") && s2.getSaleId().equals("SALE0002"));

        Path dir = tempFolder();
        LeagueFileStorage storage = new LeagueFileStorage(dir);
        storage.save(league);
        check("sales.txt is written", Files.exists(dir.resolve("sales.txt")));
        FootballLeague back = storage.load();
        StadiumShop shop = back.getShop();

        check("sales count survives reload", shop.getSales().size() == 2);
        check("total sales survive reload", shop.getTotalSales().compareTo(m("5350.00")) == 0);
        check("GCT collected survives reload", shop.getTotalTaxCollected().compareTo(league.getShop().getTotalTaxCollected()) == 0);
        check("units sold survive reload (F01)", shop.unitsSold(shop.findProduct("F01")) == 2);
        check("units sold survive reload (M01)", shop.unitsSold(shop.findProduct("M01")) == 1);
        check("stock was not reduced twice", shop.findProduct("F01").getStockQuantity() == 78);
        Sale r1 = shop.getSales().get(0);
        check("customer link restored", r1.getCustomer() != null && r1.getCustomer().getId().equals("SP1"));
        check("walk-in stays a walk-in", shop.getSales().get(1).getCustomer() == null);
        check("change restored", r1.getChange().compareTo(m("150.00")) == 0);
        check("receipt still prints the same total", r1.toReceipt().contains("$850.00"));
        check("report shows restored sales", new ReportService(back).generateShopReport().contains("Completed sales: 2"));

        // A price change after the sale must not change the saved line (unit price was copied at sale time).
        shop.updatePrice("F01", m("999.00"));
        storage.save(back);
        FootballLeague again = storage.load();
        check("old receipt keeps old unit price", again.getShop().getSales().get(0).getTotal().compareTo(m("850.00")) == 0);

        // New sale after reload continues the numbering.
        Sale s3 = sell(again, null, m("500.00"), "F03", 1);
        check("numbering continues after reload", s3.getSaleId().equals("SALE0003"));

        // BOUNDARY: a save with no sales at all.
        Path empty = tempFolder();
        LeagueFileStorage emptyStorage = new LeagueFileStorage(empty);
        emptyStorage.save(SampleData.createLeague());
        check("no sales saves and reloads", emptyStorage.load().getShop().getSales().isEmpty());

        // Older save folder (before Week 5) has no sales.txt: still loads, with no sales.
        Files.delete(dir.resolve("sales.txt"));
        check("folder without sales.txt still loads", storage.load().getShop().getSales().isEmpty());

        // INVALID: damaged sales.txt is reported, not ignored.
        Path bad = tempFolder();
        LeagueFileStorage badStorage = new LeagueFileStorage(bad);
        badStorage.save(league);
        Files.writeString(bad.resolve("sales.txt"), "SALE0001|SP1|1000.00|not-a-date|F01|2|350.00\n", StandardCharsets.UTF_8);
        expect("bad date in sales.txt", DataFileException.class, () -> badStorage.load());
        Files.writeString(bad.resolve("sales.txt"), "SALE0001|SP1|10.00|2026-12-05T10:00:00|F01|2|350.00\n", StandardCharsets.UTF_8);
        expect("sale paid less than total in sales.txt", DataFileException.class, () -> badStorage.load());
        Files.writeString(bad.resolve("sales.txt"), "SALE0001|SP1|1000.00|2026-12-05T10:00:00|ZZZ|2|350.00\n", StandardCharsets.UTF_8);
        expect("unknown product in sales.txt", DataFileException.class, () -> badStorage.load());
        Files.writeString(bad.resolve("sales.txt"), "SALE0001|SP1|1000.00\n", StandardCharsets.UTF_8);
        expect("wrong field count in sales.txt", DataFileException.class, () -> badStorage.load());
        Files.writeString(bad.resolve("sales.txt"), "SALE0001|SP1|1000.00|2026-12-05T10:00:00|F01|0|350.00\n", StandardCharsets.UTF_8);
        expect("zero quantity in sales.txt (BR5)", DataFileException.class, () -> badStorage.load());
        Files.writeString(bad.resolve("sales.txt"), "SALE0001||1000.00|2026-12-05T10:00:00|F01|1|350.00\nSALE0001||1000.00|2026-12-05T10:00:00|F03|1|150.00\nSALE0002||1000.00|2026-12-05T10:00:00|F03|1|150.00\n", StandardCharsets.UTF_8);
        check("grouped lines load as 2 sales", badStorage.load().getShop().getSales().size() == 2);
    }

    // ---------- Jersey numbers stay unique when a player is updated ----------
    private static void jerseyUpdate() throws Exception {
        FootballLeague league = SampleData.createLeague();
        FootballTeam team = league.findTeam("T01");   // players #9 (T01-P1) and #1 (T01-P2)
        expect("jersey already used", DuplicateEntryException.class, () -> team.changeJerseyNumber("T01-P1", 1));
        check("jersey unchanged after refusal", team.findPlayer("T01-P1").getJerseyNumber() == 9);
        team.changeJerseyNumber("T01-P1", 10);
        check("jersey changed", team.findPlayer("T01-P1").getJerseyNumber() == 10);
        team.changeJerseyNumber("T01-P1", 10);
        check("same number for same player is allowed", team.findPlayer("T01-P1").getJerseyNumber() == 10);
        team.changeJerseyNumber("t01-p1", 99);
        check("boundary 99 accepted (id not case sensitive)", team.findPlayer("T01-P1").getJerseyNumber() == 99);
        expect("jersey 0", InvalidDataException.class, () -> team.changeJerseyNumber("T01-P1", 0));
        expect("jersey 100", InvalidDataException.class, () -> team.changeJerseyNumber("T01-P1", 100));
        expect("unknown player", NotFoundException.class, () -> team.changeJerseyNumber("NOPE", 5));
        expect("find unknown coach", NotFoundException.class, () -> team.findCoach("NOPE"));
        check("find coach", team.findCoach(team.getCoaches().get(0).getId()) != null);
    }

    // ---------- Ticket sale with payment (BR7) ----------
    private static void ticketPayment() throws Exception {
        FootballLeague league = SampleData.createLeague();
        league.addSpectator(new Spectator("SP1", "Ann Lee", 30, "Female"));
        Fixture f = league.scheduleFixture("F01", "T01", "T02", "S02", LocalDate.of(2026, 12, 5), LocalTime.of(15, 0));
        // S02 ticket price is 1000.00; GRANDSTAND x1.5 = 1500.00; 2 tickets = 3000.00
        expect("payment short by one cent", InsufficientPaymentException.class,
                () -> league.sellTickets("F01", "SP1", TicketCategory.GRANDSTAND, 2, m("2999.99")));
        check("nothing issued when payment is short", f.getOccupancy() == 0);
        List<Ticket> sold = league.sellTickets("F01", "SP1", TicketCategory.GRANDSTAND, 2, m("3000.00"));
        check("exact payment sells", sold.size() == 2 && f.getOccupancy() == 2);
        check("GCT in 3000.00 is 391.30", Sale.gctIncludedIn(m("3000.00")).compareTo(m("391.30")) == 0);
        check("subtotal + GCT = total", Sale.gctIncludedIn(m("3000.00")).add(m("3000.00").subtract(Sale.gctIncludedIn(m("3000.00")))).compareTo(m("3000.00")) == 0);
        sold = league.sellTickets("F01", "SP1", TicketCategory.GENERAL, 1, m("5000.00"));
        check("overpayment accepted (change due)", sold.size() == 1);
        expect("negative payment", InvalidDataException.class, () -> league.sellTickets("F01", "SP1", TicketCategory.GENERAL, 1, m("-1")));
        expect("zero quantity", InvalidDataException.class, () -> league.sellTickets("F01", "SP1", TicketCategory.GENERAL, 0, m("1000")));
        expect("negative quantity", InvalidDataException.class, () -> league.sellTickets("F01", "SP1", TicketCategory.GENERAL, -2, m("1000")));
        expect("null payment", InvalidDataException.class, () -> league.sellTickets("F01", "SP1", TicketCategory.GENERAL, 1, null));
        expect("unknown fixture", NotFoundException.class, () -> league.sellTickets("NOPE", "SP1", TicketCategory.GENERAL, 1, m("1000")));
        expect("unknown spectator", NotFoundException.class, () -> league.sellTickets("F01", "NOPE", TicketCategory.GENERAL, 1, m("1000")));
        // capacity boundary with payment: S02 has 7000 seats, 3 sold
        expect("one over capacity", StadiumCapacityExceededException.class,
                () -> league.sellTickets("F01", "SP1", TicketCategory.GENERAL, 6998, m("99999999")));
        league.sellTickets("F01", "SP1", TicketCategory.GENERAL, 6997, m("99999999"));
        check("sold out exactly at capacity", f.getSeatsRemaining() == 0);
        expect("sale after sell-out", StadiumCapacityExceededException.class,
                () -> league.sellTickets("F01", "SP1", TicketCategory.GENERAL, 1, m("1000")));
        league.recordResult("F01", 1, 0);
        expect("tickets for a completed fixture", FixtureStateException.class,
                () -> league.sellTickets("F01", "SP1", TicketCategory.GENERAL, 1, m("1000")));
    }

    // ---------- Update operations: boundary and invalid values ----------
    private static void updateBoundaries() throws Exception {
        FootballLeague league = SampleData.createLeague();
        FootballTeam team = league.findTeam("T01");
        team.setSquadSize(2);
        check("squad size equal to current players is allowed", team.getSquadSize() == 2);
        expect("squad size below current players", InvalidDataException.class, () -> team.setSquadSize(1));
        expect("squad size 0", InvalidDataException.class, () -> team.setSquadSize(0));
        Player p = team.findPlayer("T01-P1");
        p.setAge(16);
        check("player age 16 accepted", p.getAge() == 16);
        expect("player age 15", UnderageException.class, () -> p.setAge(15));
        check("age unchanged after refusal", p.getAge() == 16);
        Stadium s = league.findStadium("S01");
        s.setSeatingCapacity(1);
        check("capacity 1 accepted", s.getSeatingCapacity() == 1);
        expect("capacity 0", InvalidDataException.class, () -> s.setSeatingCapacity(0));
        s.setTicketPrice(m("0.00"));
        check("ticket price 0 accepted", s.getTicketPrice().signum() == 0);
        expect("negative ticket price", InvalidDataException.class, () -> s.setTicketPrice(m("-0.01")));
        s.setFieldCondition("Poor");
        check("field condition updated", s.getFieldCondition().equals("Poor"));
        expect("blank field condition", InvalidDataException.class, () -> s.setFieldCondition("  "));

        // An unavailable official cannot be assigned (BR3 related), and becomes assignable again.
        league.scheduleFixture("F01", "T01", "T02", "S02", LocalDate.of(2026, 12, 5), LocalTime.of(15, 0));
        MatchOfficial o = league.findOfficial("O01");
        o.setAvailable(false);
        expect("unavailable official", InvalidDataException.class, () -> league.assignOfficial("F01", "O01"));
        o.setAvailable(true);
        league.assignOfficial("F01", "O01");
        check("available official assigned", league.findFixture("F01").getOfficials().size() == 1);
    }

    // ---------- One full match day across every module, including save and reload ----------
    private static void fullLifecycle() throws Exception {
        FootballLeague league = SampleData.createLeague();

        // BR1: pending (T05) and suspended (T06) teams are refused
        expect("pending team in fixture", TeamNotEligibleException.class,
                () -> league.scheduleFixture("F90", "T05", "T01", "S01", LocalDate.of(2026, 12, 5), LocalTime.of(15, 0)));
        expect("suspended team in fixture", TeamNotEligibleException.class,
                () -> league.scheduleFixture("F90", "T01", "T06", "S01", LocalDate.of(2026, 12, 5), LocalTime.of(15, 0)));
        league.getCommissioner().approveTeam(league.findTeam("T05"));
        league.scheduleFixture("F01", "T05", "T01", "S01", LocalDate.of(2026, 12, 5), LocalTime.of(15, 0));
        check("approved team can be scheduled", league.findFixture("F01") != null);

        // BR2: same team same date and time
        expect("team double-booked", SchedulingConflictException.class,
                () -> league.scheduleFixture("F02", "T01", "T02", "S02", LocalDate.of(2026, 12, 5), LocalTime.of(15, 0)));
        // same team, same day, different time is allowed by the group's reading of the rule
        league.scheduleFixture("F02", "T01", "T02", "S02", LocalDate.of(2026, 12, 5), LocalTime.of(18, 0));
        check("same day different time accepted", league.findFixture("F02") != null);

        // BR3: official in two fixtures at the same date and time
        league.scheduleFixture("F03", "T03", "T04", "S02", LocalDate.of(2026, 12, 5), LocalTime.of(15, 0));
        league.assignOfficial("F01", "O01");
        expect("official double-booked", SchedulingConflictException.class, () -> league.assignOfficial("F03", "O01"));
        league.assignOfficial("F03", "O02");

        // BR8 + BR5: results
        expect("negative home goals", InvalidDataException.class, () -> league.recordResult("F01", -1, 0));
        expect("negative away goals", InvalidDataException.class, () -> league.recordResult("F01", 0, -1));
        league.recordResult("F01", 2, 2);        // draw
        league.recordResult("F03", 3, 0);        // win
        expect("second result for same fixture", FixtureStateException.class, () -> league.recordResult("F01", 1, 0));
        FootballTeam t03 = league.findTeam("T03");
        FootballTeam t05 = league.findTeam("T05");
        check("win gives 3 points", t03.getPoints() == 3);
        check("draw gives 1 point", t05.getPoints() == 1);
        check("loss gives 0 points", league.findTeam("T04").getPoints() == 0);

        // Tickets and shop
        Spectator ann = new Spectator("SP1", "Ann Lee", 30, "Female");
        league.addSpectator(ann);
        league.sellTickets("F02", "SP1", TicketCategory.VIP, 2, m("5000.00"));   // 2 x 2500 = 5000 at S02? price 1000 x 2.5
        sell(league, ann, m("2000.00"), "M02", 1, "F04", 2);                      // 1200 + 500 = 1700
        expect("shop payment short", InsufficientPaymentException.class, () -> sell(league, ann, m("1.00"), "M03", 1));
        expect("shop over stock", InsufficientStockException.class, () -> sell(league, ann, m("999999.00"), "M02", 99));
        check("failed sales recorded nothing", league.getShop().getSales().size() == 1);

        // Save, reload, and compare everything the reports use
        Path dir = tempFolder();
        LeagueFileStorage storage = new LeagueFileStorage(dir);
        storage.save(league);
        FootballLeague back = storage.load();
        ReportService before = new ReportService(league);
        ReportService after = new ReportService(back);
        check("standings report identical after reload", before.generateLeagueStandingsReport().equals(after.generateLeagueStandingsReport()));
        check("fixtures/attendance report identical", before.generateFixtureAttendanceReport().equals(after.generateFixtureAttendanceReport()));
        check("shop report identical after reload", before.generateShopReport().equals(after.generateShopReport()));
        check("stadium report identical", before.generateStadiumReport().equals(after.generateStadiumReport()));
        check("team directory identical", before.generateTeamDirectoryReport().equals(after.generateTeamDirectoryReport()));
        check("rules still enforced after reload (BR2)", rejects(() ->
                back.scheduleFixture("F04", "T01", "T03", "S01", LocalDate.of(2026, 12, 5), LocalTime.of(18, 0)),
                SchedulingConflictException.class));
        check("rules still enforced after reload (BR8)", rejects(() -> back.recordResult("F03", 1, 1), FixtureStateException.class));
        check("rules still enforced after reload (BR4)", rejects(() ->
                back.sellTickets("F02", "SP1", TicketCategory.GENERAL, 7000, m("99999999")), StadiumCapacityExceededException.class));
    }

    private static boolean rejects(Action action, Class<? extends Exception> type) {
        try {
            action.run();
            return false;
        } catch (Exception e) {
            return type.isInstance(e);
        }
    }
}
