package demo.demo.service;

import demo.demo.domain.*;
import demo.demo.dto.CheckoutRequest;
import demo.demo.dto.CheckoutResponse;
import demo.demo.enums.ReservationStatus;
import demo.demo.repository.InvoiceRepository;
import demo.demo.repository.ProductRepository;
import demo.demo.repository.ReservationRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class CheckoutService {

    private final ReservationRepository reservationRepo;
    private final ProductRepository productRepo;
    private final InvoiceRepository invoiceRepo;

    public CheckoutService(ReservationRepository reservationRepo,
                           ProductRepository productRepo,
                           InvoiceRepository invoiceRepo) {
        this.reservationRepo = reservationRepo;
        this.productRepo = productRepo;
        this.invoiceRepo = invoiceRepo;
    }

    @Transactional
    public CheckoutResponse checkout(CheckoutRequest req) {
        if (req.getReservationId() == null) throw new RuntimeException("reservationId is required");
        if (req.getPaymentMethod() == null || req.getPaymentMethod().isBlank())
            throw new RuntimeException("paymentMethod is required");

        Reservation r = reservationRepo.findById(req.getReservationId())
                .orElseThrow(() -> new RuntimeException("Reservation not found"));

        if (r.getStatus() == ReservationStatus.CANCELED) {
            throw new RuntimeException("Termin je otkazan, ne može naplata.");
        }

        if (r.getStatus() != ReservationStatus.COMPLETED) {
            throw new RuntimeException("Termin mora biti završen pre naplate.");
        }

        if (r.isPaid()) {
            throw new RuntimeException("Termin je već naplaćen.");
        }


        Invoice inv = new Invoice();
        inv.setReservation(r);
        inv.setPaymentMethod(req.getPaymentMethod());

        double total = 0;

        // 1) Stavka usluge
        InvoiceItem serviceItem = new InvoiceItem();
        serviceItem.setInvoice(inv);
        serviceItem.setType("SERVICE");
        serviceItem.setRefId(r.getService().getId());
        serviceItem.setName(r.getService().getName());
        serviceItem.setQuantity(1);
        serviceItem.setUnitPrice(r.getService().getPrice());
        serviceItem.setLineTotal(r.getService().getPrice());
        inv.getItems().add(serviceItem);
        total += serviceItem.getLineTotal();

        // 2) Proizvodi (ako postoje)
        if (req.getProducts() != null) {
            for (CheckoutRequest.ProductLine pl : req.getProducts()) {
                if (pl.getProductId() == null) continue;
                int qty = (pl.getQty() == null) ? 0 : pl.getQty();
                if (qty <= 0) continue;

                Product p = productRepo.findById(pl.getProductId())
                        .orElseThrow(() -> new RuntimeException("Product not found: " + pl.getProductId()));

                if (p.getQuantity() < qty) {
                    throw new RuntimeException("Nema dovoljno na stanju za: " + p.getName());
                }

                // SKINI SA STANJA
                p.setQuantity(p.getQuantity() - qty);
                productRepo.save(p);

                InvoiceItem prodItem = new InvoiceItem();
                prodItem.setInvoice(inv);
                prodItem.setType("PRODUCT");
                prodItem.setRefId(p.getId());
                prodItem.setName(p.getName());
                prodItem.setQuantity(qty);
                prodItem.setUnitPrice(p.getPrice());
                prodItem.setLineTotal(qty * p.getPrice());

                inv.getItems().add(prodItem);
                total += prodItem.getLineTotal();
            }
        }

        inv.setTotal(total);

        r.setPaid(true);
        reservationRepo.save(r);
        Invoice saved = invoiceRepo.save(inv);

        CheckoutResponse resp = new CheckoutResponse();
        resp.setInvoiceId(saved.getId());
        resp.setTotal(saved.getTotal());
        return resp;
    }


}
