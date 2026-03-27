package demo.demo.dto;

import demo.demo.domain.enums.LineItemType;
import demo.demo.domain.enums.PaymentMethod;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
public class CheckoutResponse {
    //
    //
    private UUID invoiceId;
    private String invoiceNumber;
    private UUID appointmentId;
    private LocalDateTime invoiceDate;
    private BigDecimal totalAmount;
    private PaymentMethod paymentMethod;
    private List<LineItemResponse> lineItems;

    @Getter
    @Setter
    public static class LineItemResponse {
        private LineItemType itemType;
        private String itemName;
        private int quantity;
        private BigDecimal unitPrice;
        private BigDecimal subtotal;
    }
}
