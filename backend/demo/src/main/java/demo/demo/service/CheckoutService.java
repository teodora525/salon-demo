package demo.demo.service;

import demo.demo.domain.Appointment;
import demo.demo.domain.Invoice;
import demo.demo.domain.InvoiceLineItem;
import demo.demo.domain.Product;
import demo.demo.domain.Salon;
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
import demo.demo.repository.SalonRepository;
import demo.demo.security.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CheckoutService {

    private final AppointmentRepository appointmentRepository;
    private final ProductRepository productRepository;
    private final InvoiceRepository invoiceRepository;
    private final SalonRepository salonRepository;

    private static final DateTimeFormatter INV_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Transactional
    public CheckoutResponse checkout(CheckoutRequest request) {
        UUID salonId = TenantContext.requireCurrentSalonId();

        Appointment appointment = appointmentRepository.findByIdAndSalonId(request.getAppointmentId(), salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", request.getAppointmentId()));

        if (appointment.getStatus() != AppointmentStatus.PENDING_PAYMENT) {
            throw new BusinessRuleException(
                    "Checkout is only allowed for appointments in PENDING_PAYMENT status. Current: "
                            + appointment.getStatus());
        }

        if (invoiceRepository.findBySalonIdAndAppointmentId(salonId, appointment.getId()).isPresent()) {
            throw new BusinessRuleException("Invoice already exists for this appointment");
        }

        Invoice invoice = new Invoice();
        invoice.setSalonId(salonId);
        invoice.setAppointment(appointment);
        invoice.setInvoiceNumber(generateInvoiceNumber(salonId));
        invoice.setPaymentMethod(request.getPaymentMethod());
        invoice.setNotes(request.getNotes());

        InvoiceLineItem serviceLine = new InvoiceLineItem();
        serviceLine.setSalonId(salonId);
        serviceLine.setItemType(LineItemType.SERVICE);
        serviceLine.setItemName(appointment.getService().getName());
        serviceLine.setReferenceId(appointment.getService().getId());
        serviceLine.setQuantity(1);
        serviceLine.setUnitPriceAtSale(appointment.getServicePriceAtBooking());
        serviceLine.calculateSubtotal();
        invoice.addLineItem(serviceLine);

        for (ProductLineRequest productLine : request.getProducts()) {
            Product product = productRepository.findByIdAndSalonId(productLine.getProductId(), salonId)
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
            productItem.setSalonId(salonId);
            productItem.setItemType(LineItemType.PRODUCT);
            productItem.setItemName(product.getName());
            productItem.setReferenceId(product.getId());
            productItem.setQuantity(productLine.getQuantity());
            productItem.setUnitPriceAtSale(product.getPrice());
            productItem.calculateSubtotal();
            invoice.addLineItem(productItem);
        }

        invoice.recalculateTotal();
        Invoice saved = invoiceRepository.save(invoice);

        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointmentRepository.save(appointment);

        return toResponse(saved);
    }

    private String generateInvoiceNumber(UUID salonId) {
        Salon salon = salonRepository.findByIdForUpdate(salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Salon", salonId));
        long nextSeq = (salon.getInvoiceSequence() == null ? 0L : salon.getInvoiceSequence()) + 1L;
        salon.setInvoiceSequence(nextSeq);
        salonRepository.save(salon);

        String dateSegment = LocalDateTime.now().format(INV_DATE_FMT);
        return "INV-" + dateSegment + "-" + String.format("%05d", nextSeq);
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
