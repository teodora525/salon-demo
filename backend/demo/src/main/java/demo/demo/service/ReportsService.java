package demo.demo.service;

import demo.demo.dto.*;
import demo.demo.repository.AppointmentRepository;
import demo.demo.repository.InvoiceRepository;
import demo.demo.security.TenantContext;
import org.springframework.stereotype.Service;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ReportsService {

    private final AppointmentRepository appointmentRepository;
    private final InvoiceRepository invoiceRepository;

    public ReportsService(AppointmentRepository appointmentRepository, InvoiceRepository invoiceRepository) {
        this.appointmentRepository = appointmentRepository;
        this.invoiceRepository = invoiceRepository;
    }

    private LocalDateTime fromDT(LocalDate from) { return from.atStartOfDay(); }
    private LocalDateTime toExclusive(LocalDate to) { return to.plusDays(1).atStartOfDay(); }

    private void validateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new IllegalArgumentException("from/to su obavezni");
        if (to.isBefore(from)) throw new IllegalArgumentException("to ne sme biti pre from");
    }

    public List<DailyRevenueDto> dailyRevenue(LocalDate from, LocalDate to) {
        validateRange(from, to);
        UUID salonId = TenantContext.requireCurrentSalonId();
        List<Object[]> rows = invoiceRepository.dailyRevenueNative(salonId, fromDT(from), toExclusive(to));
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

    public List<EmployeeReservationCountDto> reservationsByEmployee(LocalDate from, LocalDate to) {
        validateRange(from, to);
        UUID salonId = TenantContext.requireCurrentSalonId();
        List<Object[]> rows = appointmentRepository.reservationCountByEmployee(salonId, fromDT(from), toExclusive(to));
        List<EmployeeReservationCountDto> out = new ArrayList<>();
        for (Object[] r : rows) {
            out.add(new EmployeeReservationCountDto(
                    r[0],
                    (String) r[1],
                    ((Number) r[2]).longValue()
            ));
        }
        return out;
    }

    public List<ServiceRevenueDto> revenueByService(LocalDate from, LocalDate to) {
        validateRange(from, to);
        UUID salonId = TenantContext.requireCurrentSalonId();
        List<Object[]> rows = appointmentRepository.revenueByService(salonId, fromDT(from), toExclusive(to));
        List<ServiceRevenueDto> out = new ArrayList<>();
        for (Object[] r : rows) {
            out.add(new ServiceRevenueDto(
                    r[0],
                    (String) r[1],
                    ((Number) r[2]).doubleValue()
            ));
        }
        return out;
    }

    public List<MonthlyRevenueDto> monthlyRevenue(LocalDate from, LocalDate to) {
        validateRange(from, to);
        UUID salonId = TenantContext.requireCurrentSalonId();
        List<Object[]> rows = invoiceRepository.monthlyRevenueNative(salonId, fromDT(from), toExclusive(to));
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

    public List<EmployeePerformanceDto> employeePerformance(LocalDate from, LocalDate to) {
        validateRange(from, to);
        UUID salonId = TenantContext.requireCurrentSalonId();
        List<Object[]> rows = invoiceRepository.employeePerformanceNative(salonId, fromDT(from), toExclusive(to));
        List<EmployeePerformanceDto> out = new ArrayList<>();
        for (Object[] r : rows) {
            out.add(new EmployeePerformanceDto(
                    r[0],
                    (String) r[1],
                    ((Number) r[2]).longValue(),
                    ((Number) r[3]).doubleValue()
            ));
        }
        return out;
    }

    public List<PaymentMethodStatsDto> paymentMethodStats(LocalDate from, LocalDate to) {
        validateRange(from, to);
        UUID salonId = TenantContext.requireCurrentSalonId();
        List<Object[]> rows = invoiceRepository.paymentMethodStatsNative(salonId, fromDT(from), toExclusive(to));
        List<PaymentMethodStatsDto> out = new ArrayList<>();
        for (Object[] r : rows) {
            String method = (String) r[0];
            if ("CREDIT_CARD".equalsIgnoreCase(method)) method = "CARD";
            out.add(new PaymentMethodStatsDto(
                    method,
                    ((Number) r[1]).longValue(),
                    ((Number) r[2]).doubleValue()
            ));
        }
        return out;
    }

    public KpiDto kpi(LocalDate from, LocalDate to) {
        validateRange(from, to);
        UUID salonId = TenantContext.requireCurrentSalonId();
        LocalDateTime f = fromDT(from);
        LocalDateTime t = toExclusive(to);

        List<Object[]> totalsRows = invoiceRepository.kpiTotals(salonId, f, t);
        Object[] totals = totalsRows.isEmpty() ? new Object[]{0.0, 0L, 0.0} : totalsRows.get(0);

        double totalRevenue = totals[0] == null ? 0.0 : ((Number) totals[0]).doubleValue();
        long invoiceCount   = totals[1] == null ? 0L : ((Number) totals[1]).longValue();
        double avgInvoice   = totals[2] == null ? 0.0 : ((Number) totals[2]).doubleValue();

        List<Object[]> tsRows = invoiceRepository.topService(salonId, f, t);
        String topServiceName = tsRows.isEmpty() ? "-" : (String) tsRows.get(0)[0];
        double topServiceRevenue = tsRows.isEmpty() ? 0.0 : ((Number) tsRows.get(0)[1]).doubleValue();

        List<Object[]> teRows = invoiceRepository.topEmployee(salonId, f, t);
        String topEmployeeName = teRows.isEmpty() ? "-" : (String) teRows.get(0)[0];
        double topEmployeeRevenue = teRows.isEmpty() ? 0.0 : ((Number) teRows.get(0)[1]).doubleValue();

        long cashCount = 0, cardCount = 0;
        double cashRevenue = 0.0, cardRevenue = 0.0;

        for (Object[] r : invoiceRepository.paymentBreakdown(salonId, f, t)) {
            String m = (String) r[0];
            long cnt = ((Number) r[1]).longValue();
            double tot = ((Number) r[2]).doubleValue();

            if ("CASH".equalsIgnoreCase(m)) { cashCount = cnt; cashRevenue = tot; }
            if ("CREDIT_CARD".equalsIgnoreCase(m)) { cardCount = cnt; cardRevenue = tot; }
        }

        return new KpiDto(
                totalRevenue, invoiceCount, avgInvoice,
                topServiceName, topServiceRevenue,
                topEmployeeName, topEmployeeRevenue,
                cashCount, cashRevenue, cardCount, cardRevenue
        );
    }
}
