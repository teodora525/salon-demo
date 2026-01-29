package demo.demo.controller;

import demo.demo.dto.*;
import demo.demo.service.ReportsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
@CrossOrigin
public class ReportsController {

    private final ReportsService reportsService;

    public ReportsController(ReportsService reportsService) {
        this.reportsService = reportsService;
    }

    // ================== PROMET PO DANU ==================
    @GetMapping("/revenue/daily")
    public List<DailyRevenueDto> dailyRevenue(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return reportsService.dailyRevenue(from, to);
    }

    // ================== REZERVACIJE PO ZAPOSLENOM ==================
    @GetMapping("/reservations/by-employee")
    public List<EmployeeReservationCountDto> reservationsByEmployee(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return reportsService.reservationsByEmployee(from, to);
    }

    // ================== PRIHOD PO USLUZI ==================
    @GetMapping("/revenue/by-service")
    public List<ServiceRevenueDto> revenueByService(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return reportsService.revenueByService(from, to);
    }

    // ================== MESEČNI PROMET SALONA ==================
    @GetMapping("/revenue/monthly")
    public List<MonthlyRevenueDto> monthlyRevenue(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return reportsService.monthlyRevenue(from, to);
    }

    // ================== UČINAK ZAPOSLENIH (BROJ + PRIHOD) ==================
    @GetMapping("/employees/performance")
    public List<EmployeePerformanceDto> employeePerformance(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return reportsService.employeePerformance(from, to);
    }

    // ================== KEŠ vs KARTICA ==================
    @GetMapping("/payments/methods")
    public List<PaymentMethodStatsDto> paymentMethodStats(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return reportsService.paymentMethodStats(from, to);
    }


    @GetMapping("/kpi")
    public KpiDto kpi(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return reportsService.kpi(from, to);
    }

}
