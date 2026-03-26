package demo.demo.dto;

public class KpiDto {

    private double totalRevenue;
    private long invoiceCount;
    private double avgInvoice;

    private String topServiceName;
    private double topServiceRevenue;

    private String topEmployeeName;
    private double topEmployeeRevenue;

    private long cashCount;
    private double cashRevenue;
    private long cardCount;
    private double cardRevenue;

    public KpiDto(double totalRevenue, long invoiceCount, double avgInvoice,
                  String topServiceName, double topServiceRevenue,
                  String topEmployeeName, double topEmployeeRevenue,
                  long cashCount, double cashRevenue,
                  long cardCount, double cardRevenue) {
        this.totalRevenue = totalRevenue;
        this.invoiceCount = invoiceCount;
        this.avgInvoice = avgInvoice;
        this.topServiceName = topServiceName;
        this.topServiceRevenue = topServiceRevenue;
        this.topEmployeeName = topEmployeeName;
        this.topEmployeeRevenue = topEmployeeRevenue;
        this.cashCount = cashCount;
        this.cashRevenue = cashRevenue;
        this.cardCount = cardCount;
        this.cardRevenue = cardRevenue;
    }

    public double getTotalRevenue() { return totalRevenue; }
    public long getInvoiceCount() { return invoiceCount; }
    public double getAvgInvoice() { return avgInvoice; }
    public String getTopServiceName() { return topServiceName; }
    public double getTopServiceRevenue() { return topServiceRevenue; }
    public String getTopEmployeeName() { return topEmployeeName; }
    public double getTopEmployeeRevenue() { return topEmployeeRevenue; }
    public long getCashCount() { return cashCount; }
    public double getCashRevenue() { return cashRevenue; }
    public long getCardCount() { return cardCount; }
    public double getCardRevenue() { return cardRevenue; }
}
