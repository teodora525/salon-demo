package demo.demo.dto;

public class EmployeeReservationCountDto {

    private String employeeId;
    private String employeeName;
    private Long count;

    public EmployeeReservationCountDto(Object employeeId, String employeeName, Long count) {
        this.employeeId = employeeId == null ? null : employeeId.toString();
        this.employeeName = employeeName;
        this.count = count;
    }

    public String getEmployeeId() { return employeeId; }
    public String getEmployeeName() { return employeeName; }
    public Long getCount() { return count; }
}
