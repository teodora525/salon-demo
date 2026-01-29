export interface DailyRevenueDto {
  date: string;   // ISO: YYYY-MM-DD
  total: number;
}

export interface EmployeeReservationCountDto {
  employeeId: number;
  employeeName: string;
  count: number;
}

export interface ServiceRevenueDto {
  serviceId: number;
  serviceName: string;
  totalRevenue: number;
}

export interface EmployeePerformanceDto {
  employeeId: number;
  employeeName: string;
  serviceCount: number;
  revenue: number;
}

export interface MonthlyRevenueDto {
  year: number;
  month: number;   // 1-12
  total: number;
}



export interface PaymentMethodStatsDto {
  method: string; // CASH / CARD (ili kako ti već vraća backend)
  count: number;
  total: number;
}

export interface KpiDto {
  totalRevenue: number;
  invoiceCount: number;
  avgInvoice: number;

  topServiceName: string;
  topServiceRevenue: number;

  topEmployeeName: string;
  topEmployeeRevenue: number;

  cashCount: number;
  cashRevenue: number;
  cardCount: number;
  cardRevenue: number;
}

