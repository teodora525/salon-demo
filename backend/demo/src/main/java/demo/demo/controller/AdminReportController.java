package demo.demo.controller;

import demo.demo.domain.Invoice;
import demo.demo.domain.enums.PaymentMethod;
import demo.demo.dto.*;
import demo.demo.repository.InvoiceRepository;
import demo.demo.repository.ProductRepository;
import demo.demo.security.TenantContext;
import demo.demo.service.AppointmentService;
import demo.demo.service.ReportsService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Admin-only reporting and analytics endpoints.
 * Protected by JWT authentication with SALON_OWNER / MANAGER / SUPER_ADMIN roles.
 */
@RestController
@RequestMapping("/api/admin/reports")
@RequiredArgsConstructor
public class AdminReportController {

    private final InvoiceRepository invoiceRepository;
    private final ProductRepository productRepository;
    private final AppointmentService appointmentService;
    private final ReportsService reportsService;

    /**
     * Financial summary for a date range — revenue split by CASH vs CREDIT CARD.
     * GET /api/admin/reports/financials?from=YYYY-MM-DD&to=YYYY-MM-DD
     */
    @GetMapping("/financials")
    public Map<String, Object> financials(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        UUID salonId = TenantContext.requireCurrentSalonId();
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.plusDays(1).atStartOfDay();

        List<Invoice> invoices = invoiceRepository.findBySalonIdAndInvoiceDateBetween(salonId, start, end);

        BigDecimal totalRevenue = invoices.stream()
                .map(Invoice::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long cashCount = invoices.stream()
                .filter(i -> i.getPaymentMethod() == PaymentMethod.CASH).count();
        BigDecimal cashTotal = invoices.stream()
                .filter(i -> i.getPaymentMethod() == PaymentMethod.CASH)
                .map(Invoice::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long cardCount = invoices.stream()
                .filter(i -> i.getPaymentMethod() == PaymentMethod.CREDIT_CARD).count();
        BigDecimal cardTotal = invoices.stream()
                .filter(i -> i.getPaymentMethod() == PaymentMethod.CREDIT_CARD)
                .map(Invoice::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("periodFrom", from);
        result.put("periodTo", to);
        result.put("totalRevenue", totalRevenue);
        result.put("invoiceCount", invoices.size());

        Map<String, Object> cash = new LinkedHashMap<>();
        cash.put("count", cashCount);
        cash.put("total", cashTotal);

        Map<String, Object> card = new LinkedHashMap<>();
        card.put("count", cardCount);
        card.put("total", cardTotal);

        Map<String, Object> byMethod = new LinkedHashMap<>();
        byMethod.put("CASH", cash);
        byMethod.put("CREDIT_CARD", card);
        result.put("byPaymentMethod", byMethod);

        return result;
    }

    /**
     * Revenue grouped by employee over a date range.
     * GET /api/admin/reports/employee-revenue?from=YYYY-MM-DD&to=YYYY-MM-DD
     */
    @GetMapping("/employee-revenue")
    public List<Map<String, Object>> employeeRevenue(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        UUID salonId = TenantContext.requireCurrentSalonId();
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.plusDays(1).atStartOfDay();

        return invoiceRepository.findRevenueByEmployee(salonId, start, end).stream()
                .map(row -> {
                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("employeeId", row[0]);
                    entry.put("firstName", row[1]);
                    entry.put("lastName", row[2]);
                    entry.put("totalRevenue", row[3]);
                    entry.put("invoiceCount", row[4]);
                    return entry;
                })
                .toList();
    }

    /**
     * Service popularity and revenue grouped by service code.
     * GET /api/admin/reports/services?from=YYYY-MM-DD&to=YYYY-MM-DD
     */
    @GetMapping("/services")
    public List<Map<String, Object>> serviceStats(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        UUID salonId = TenantContext.requireCurrentSalonId();
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.plusDays(1).atStartOfDay();

        return invoiceRepository.findRevenueByService(salonId, start, end).stream()
                .map(row -> {
                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("serviceCode", row[0]);
                    entry.put("serviceName", row[1]);
                    entry.put("appointmentCount", row[2]);
                    entry.put("totalRevenue", row[3]);
                    return entry;
                })
                .toList();
    }

    /**
     * Inventory alert — products with stock at or below the given threshold.
     * GET /api/admin/reports/inventory-alerts?threshold=5
     */
    @GetMapping("/inventory-alerts")
    public List<Map<String, Object>> inventoryAlerts(
            @RequestParam(defaultValue = "5") int threshold) {

        UUID salonId = TenantContext.requireCurrentSalonId();
        return productRepository.findBySalonIdAndActiveTrueAndStockQuantityLessThanEqual(salonId, threshold).stream()
                .map(p -> {
                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("productId", p.getId());
                    entry.put("code", p.getCode());
                    entry.put("name", p.getName());
                    entry.put("currentStock", p.getStockQuantity());
                    entry.put("price", p.getPrice());
                    return entry;
                })
                .toList();
    }

    /**
     * Appointments for a specific employee on a given date.
     */
    @GetMapping("/employee/{employeeId}/appointments")
    public List<AppointmentResponse> employeeAppointments(
            @PathVariable UUID employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return appointmentService.getAppointmentsByEmployeeAndDate(employeeId, date);
    }

    // ================== REPORT ENDPOINTS (matching frontend) ==================

    @GetMapping("/revenue/daily")
    public List<DailyRevenueDto> dailyRevenue(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportsService.dailyRevenue(from, to);
    }

    @GetMapping("/reservations/by-employee")
    public List<EmployeeReservationCountDto> reservationsByEmployee(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportsService.reservationsByEmployee(from, to);
    }

    @GetMapping("/revenue/by-service")
    public List<ServiceRevenueDto> revenueByService(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportsService.revenueByService(from, to);
    }

    @GetMapping("/revenue/monthly")
    public List<MonthlyRevenueDto> monthlyRevenue(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportsService.monthlyRevenue(from, to);
    }

    @GetMapping("/employees/performance")
    public List<EmployeePerformanceDto> employeePerformance(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportsService.employeePerformance(from, to);
    }

    @GetMapping("/payments/methods")
    public List<PaymentMethodStatsDto> paymentMethodStats(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportsService.paymentMethodStats(from, to);
    }

    @GetMapping("/kpi")
    public KpiDto kpi(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportsService.kpi(from, to);
    }
}
