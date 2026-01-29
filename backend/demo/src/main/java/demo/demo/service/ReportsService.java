package demo.demo.service;

import demo.demo.dto.*;
import demo.demo.repository.InvoiceRepository;
import demo.demo.repository.ReservationRepository;
import org.springframework.stereotype.Service;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReportsService {

    private final ReservationRepository reservationRepository;
    private final InvoiceRepository invoiceRepository;

    public ReportsService(ReservationRepository reservationRepository, InvoiceRepository invoiceRepository) {
        this.reservationRepository = reservationRepository;
        this.invoiceRepository = invoiceRepository;
    }

    private LocalDateTime fromDT(LocalDate from) { return from.atStartOfDay(); }
    private LocalDateTime toExclusive(LocalDate to) { return to.plusDays(1).atStartOfDay(); }

    // ====== (1) Promet po danu (iz Reservation ili Invoice – ti već imaš iz Reservation) ======
    public List<DailyRevenueDto> dailyRevenue(LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new IllegalArgumentException("from/to su obavezni");
        if (to.isBefore(from)) throw new IllegalArgumentException("to ne sme biti pre from");

        List<Object[]> rows = reservationRepository.dailyRevenueNative(fromDT(from), toExclusive(to), "COMPLETED");

        List<DailyRevenueDto> out = new ArrayList<>();
        for (Object[] row : rows) {
            Object d = row[0];
            LocalDate day;
            if (d instanceof Date sd) day = sd.toLocalDate();
            else if (d instanceof LocalDate ld) day = ld;
            else throw new IllegalStateException("Unexpected date type: " + (d == null ? "null" : d.getClass()));

            Double total = (row[1] == null) ? 0.0 : ((Number) row[1]).doubleValue();
            out.add(new DailyRevenueDto(day, total));
        }
        return out;
    }

    // ====== (2) Rezervacije po zaposlenom ======
    public List<EmployeeReservationCountDto> reservationsByEmployee(LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new IllegalArgumentException("from/to su obavezni");
        if (to.isBefore(from)) throw new IllegalArgumentException("to ne sme biti pre from");

        List<Object[]> rows = reservationRepository.reservationCountByEmployee(fromDT(from), toExclusive(to));

        List<EmployeeReservationCountDto> out = new ArrayList<>();
        for (Object[] r : rows) {
            out.add(new EmployeeReservationCountDto(
                    ((Number) r[0]).longValue(),
                    (String) r[1],
                    ((Number) r[2]).longValue()
            ));
        }
        return out;
    }

    // ====== (3) Prihod po usluzi ======
    public List<ServiceRevenueDto> revenueByService(LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new IllegalArgumentException("from/to su obavezni");
        if (to.isBefore(from)) throw new IllegalArgumentException("to ne sme biti pre from");

        List<Object[]> rows = reservationRepository.revenueByService(fromDT(from), toExclusive(to));

        List<ServiceRevenueDto> out = new ArrayList<>();
        for (Object[] r : rows) {
            out.add(new ServiceRevenueDto(
                    ((Number) r[0]).longValue(),
                    (String) r[1],
                    ((Number) r[2]).doubleValue()
            ));
        }
        return out;
    }

    // ====== (4) Mesečni promet salona (preko Invoice.total) ======
    public List<MonthlyRevenueDto> monthlyRevenue(LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new IllegalArgumentException("from/to su obavezni");
        if (to.isBefore(from)) throw new IllegalArgumentException("to ne sme biti pre from");

        List<Object[]> rows = invoiceRepository.monthlyRevenueNative(fromDT(from), toExclusive(to));

        List<MonthlyRevenueDto> out = new ArrayList<>();
        for (Object[] r : rows) {
            out.add(new MonthlyRevenueDto(
                    ((Number) r[0]).intValue(),
                    ((Number) r[1]).intValue(),
                    ((Number) r[2]).doubleValue()
            ));
        }
        return out;
    }

    // ====== (5) Učinak radnika (broj računa + prihod) preko Invoice ======
    public List<EmployeePerformanceDto> employeePerformance(LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new IllegalArgumentException("from/to su obavezni");
        if (to.isBefore(from)) throw new IllegalArgumentException("to ne sme biti pre from");

        List<Object[]> rows = invoiceRepository.employeePerformanceNative(fromDT(from), toExclusive(to));

        List<EmployeePerformanceDto> out = new ArrayList<>();
        for (Object[] r : rows) {
            out.add(new EmployeePerformanceDto(
                    ((Number) r[0]).longValue(),
                    (String) r[1],
                    ((Number) r[2]).longValue(),
                    ((Number) r[3]).doubleValue()
            ));
        }
        return out;
    }

    // ====== (6) Keš vs kartica ======
    public List<PaymentMethodStatsDto> paymentMethodStats(LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new IllegalArgumentException("from/to su obavezni");
        if (to.isBefore(from)) throw new IllegalArgumentException("to ne sme biti pre from");

        List<Object[]> rows = invoiceRepository.paymentMethodStatsNative(fromDT(from), toExclusive(to));

        List<PaymentMethodStatsDto> out = new ArrayList<>();
        for (Object[] r : rows) {
            out.add(new PaymentMethodStatsDto(
                    (String) r[0],                  // CASH/CARD
                    ((Number) r[1]).longValue(),     // cnt
                    ((Number) r[2]).doubleValue()    // total
            ));
        }
        return out;
    }


    public KpiDto kpi(LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new IllegalArgumentException("from/to su obavezni");
        if (to.isBefore(from)) throw new IllegalArgumentException("to ne sme biti pre from");

        LocalDateTime f = fromDT(from);
        LocalDateTime t = toExclusive(to);

        // totals
        List<Object[]> totalsRows = invoiceRepository.kpiTotals(f, t);
        Object[] totals = totalsRows.isEmpty() ? new Object[]{0.0, 0L, 0.0} : totalsRows.get(0);

        double totalRevenue = ((Number) totals[0]).doubleValue();
        long invoiceCount   = ((Number) totals[1]).longValue();
        double avgInvoice   = ((Number) totals[2]).doubleValue();

        // top service
        List<Object[]> tsRows = invoiceRepository.topService(f, t);
        String topServiceName = tsRows.isEmpty() ? "-" : (String) tsRows.get(0)[0];
        double topServiceRevenue = tsRows.isEmpty() ? 0.0 : ((Number) tsRows.get(0)[1]).doubleValue();

        // top employee
        List<Object[]> teRows = invoiceRepository.topEmployee(f, t);
        String topEmployeeName = teRows.isEmpty() ? "-" : (String) teRows.get(0)[0];
        double topEmployeeRevenue = teRows.isEmpty() ? 0.0 : ((Number) teRows.get(0)[1]).doubleValue();

        // payments
        long cashCount = 0, cardCount = 0;
        double cashRevenue = 0.0, cardRevenue = 0.0;

        for (Object[] r : invoiceRepository.paymentBreakdown(f, t)) {
            String m = (String) r[0];
            long cnt = ((Number) r[1]).longValue();
            double tot = ((Number) r[2]).doubleValue();

            if ("CASH".equalsIgnoreCase(m)) { cashCount = cnt; cashRevenue = tot; }
            if ("CARD".equalsIgnoreCase(m)) { cardCount = cnt; cardRevenue = tot; }
        }

        return new KpiDto(
                totalRevenue, invoiceCount, avgInvoice,
                topServiceName, topServiceRevenue,
                topEmployeeName, topEmployeeRevenue,
                cashCount, cashRevenue, cardCount, cardRevenue
        );
    }



}
