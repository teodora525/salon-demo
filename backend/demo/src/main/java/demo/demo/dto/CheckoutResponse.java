package demo.demo.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CheckoutResponse {
    private Long invoiceId;
    private double total;
}
