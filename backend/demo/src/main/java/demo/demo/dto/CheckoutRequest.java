package demo.demo.dto;

import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter
@Setter
public class
CheckoutRequest {
    private Long reservationId;
    private String paymentMethod; // CASH / CARD
    private List<ProductLine> products;

    @Getter @Setter
    public static class ProductLine {
        private Long productId;
        private Integer qty;
    }
}
