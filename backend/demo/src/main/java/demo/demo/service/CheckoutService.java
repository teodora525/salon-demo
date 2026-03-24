package demo.demo.service;

import demo.demo.domain.Appointment;
import demo.demo.domain.Invoice;
import demo.demo.domain.InvoiceLineItem;
import demo.demo.domain.Product;
import demo.demo.domain.enums.AppointmentStatus;
import demo.demo.domain.enums.LineItemType;
import demo.demo.dto.CheckoutRequest;
import demo.demo.dto.CheckoutResponse;
import demo.demo.dto.ProductLineRequest;
import demo.demo.exception.BusinessRuleException;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.AppointmentRepository;
import demo.demo.repository.InvoiceRepository;
import demo.demo.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;

@Service
@RequiredArgsConstructor
public class CheckoutService {

    private final AppointmentRepository appointmentRepository;
    private final ProductRepository productRepository;
    private final InvoiceRepository invoiceRepository;

    private static final DateTimeFormatter INV_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private final AtomicLong invoiceSequence = new AtomicLong(System.currentTimeMillis() % 100000);

    /**
     * Finalizes the checkout for an appointment.
     *
     * Flow:
     * 1. Appointment must be in PENDING_PAYMENT status.
     * 2. Creates an Invoice with:
     *    - One SERVICE line item (the service that was performed, at the price locked at booking time).
     *    - Zero or more PRODUCT line items (retail products sold during checkout).
     * 3. Deducts product stock only at this point (not earlier).
     * 4. Transitions the appointment to COMPLETED.
     */
    @Transactional
    public CheckoutResponse checkout(CheckoutRequest request) {
        Appointment appointment = appointmentRepository.findById(request.getAppointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", request.getAppointmentId()));

        if (appointment.getStatus() != AppointmentStatus.PENDING_PAYMENT) {
            throw new BusinessRuleException(
                    "Checkout is only allowed for appointments in PENDING_PAYMENT status. Current: "
                            + appointment.getStatus());
        }

        // Prevent double checkout
        if (invoiceRepository.findByAppointmentId(appointment.getId()).isPresent()) {
            throw new BusinessRuleException("Invoice already exists for this appointment");
        }

        // Build the invoice
        Invoice invoice = new Invoice();
        invoice.setAppointment(appointment);
        invoice.setInvoiceNumber(generateInvoiceNumber());
        invoice.setPaymentMethod(request.getPaymentMethod());
        invoice.setNotes(request.getNotes());

        // Line item for the service
        InvoiceLineItem serviceLine = new InvoiceLineItem();
        serviceLine.setItemType(LineItemType.SERVICE);
        serviceLine.setItemName(appointment.getService().getName());
        serviceLine.setReferenceId(appointment.getService().getId());
        serviceLine.setQuantity(1);
        serviceLine.setUnitPriceAtSale(appointment.getServicePriceAtBooking());
        serviceLine.calculateSubtotal();
        invoice.addLineItem(serviceLine);

        // Line items for retail products — deduct stock here
        for (ProductLineRequest productLine : request.getProducts()) {
            Product product = productRepository.findById(productLine.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", productLine.getProductId()));

            if (!product.isActive()) {
                throw new BusinessRuleException("Product is not active: " + product.getName());
            }

            if (product.getStockQuantity() < productLine.getQuantity()) {
                throw new BusinessRuleException(
                        "Insufficient stock for product " + product.getName()
                        + ": available=" + product.getStockQuantity()
                        + ", requested=" + productLine.getQuantity());
            }

            product.decreaseStock(productLine.getQuantity());
            productRepository.save(product);

            InvoiceLineItem productItem = new InvoiceLineItem();
            productItem.setItemType(LineItemType.PRODUCT);
            productItem.setItemName(product.getName());
            productItem.setReferenceId(product.getId());
            productItem.setQuantity(productLine.getQuantity());
            productItem.setUnitPriceAtSale(product.getPrice());
            productItem.calculateSubtotal();
            invoice.addLineItem(productItem);
        }

        // Recalculate total and save
        invoice.recalculateTotal();
        Invoice saved = invoiceRepository.save(invoice);

        // Transition appointment to COMPLETED
        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointmentRepository.save(appointment);

        return toResponse(saved);
    }

    private String generateInvoiceNumber() {
        String dateSegment = LocalDateTime.now().format(INV_DATE_FMT);
        long seq = invoiceSequence.incrementAndGet();
        return "INV-" + dateSegment + "-" + String.format("%05d", seq % 100000);
    }

    private CheckoutResponse toResponse(Invoice invoice) {
        CheckoutResponse response = new CheckoutResponse();
        response.setInvoiceId(invoice.getId());
        response.setInvoiceNumber(invoice.getInvoiceNumber());
        response.setAppointmentId(invoice.getAppointment().getId());
        response.setInvoiceDate(invoice.getInvoiceDate());
        response.setTotalAmount(invoice.getTotalAmount());
        response.setPaymentMethod(invoice.getPaymentMethod());

        response.setLineItems(invoice.getLineItems().stream().map(item -> {
            CheckoutResponse.LineItemResponse lr = new CheckoutResponse.LineItemResponse();
            lr.setItemType(item.getItemType());
            lr.setItemName(item.getItemName());
            lr.setQuantity(item.getQuantity());
            lr.setUnitPrice(item.getUnitPriceAtSale());
            lr.setSubtotal(item.getSubtotal());
            return lr;
        }).toList());

        return response;
    }
}
