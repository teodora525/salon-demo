package demo.demo.domain;

import demo.demo.domain.enums.LineItemType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "invoice_line_items")
public class InvoiceLineItem extends TenantScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LineItemType itemType;

    @Column(nullable = false, length = 100)
    private String itemName;

    private UUID referenceId;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPriceAtSale;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    public void calculateSubtotal() {
        this.subtotal = unitPriceAtSale.multiply(BigDecimal.valueOf(quantity));
    }
}
