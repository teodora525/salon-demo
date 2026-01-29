package demo.demo.dto;

public class EmployeeReservationCountDto {

    private Long employeeId;
    private String employeeName;
    private Long count;

    public EmployeeReservationCountDto(Long employeeId, String employeeName, Long count) {
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.count = count;
    }

    public Long getEmployeeId() { return employeeId; }
    public String getEmployeeName() { return employeeName; }
    public Long getCount() { return count; }
}
