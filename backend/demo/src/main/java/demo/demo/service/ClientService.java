package demo.demo.service;

import demo.demo.domain.Appointment;
import demo.demo.domain.Client;
import demo.demo.domain.InvoiceLineItem;
import demo.demo.domain.enums.LineItemType;
import demo.demo.dto.ClientHistoryItemDto;
import demo.demo.dto.ClientRequest;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.AppointmentRepository;
import demo.demo.repository.ClientRepository;
import demo.demo.repository.InvoiceLineItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ClientService {

    private final ClientRepository clientRepository;
    private final AppointmentRepository appointmentRepository;
    private final InvoiceLineItemRepository invoiceLineItemRepository;

    private String capitalize(String name) {
        if (name == null || name.isBlank()) return name;
        String trimmed = name.trim();
        return trimmed.substring(0, 1).toUpperCase() + trimmed.substring(1).toLowerCase();
    }

    @Transactional(readOnly = true)
    public List<Client> getAllActive() {
        return clientRepository.findByActiveTrue();
    }

    @Transactional(readOnly = true)
    public Client getById(UUID id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Client", id));
    }

    @Transactional(readOnly = true)
    public List<Client> search(String query) {
        return clientRepository
                .findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrPhoneNumberContaining(
                        query, query, query);
    }

    @Transactional
    public Client create(ClientRequest request) {
        Client client = new Client();
        client.setFirstName(capitalize(request.getFirstName()));
        client.setLastName(capitalize(request.getLastName()));
        client.setPhoneNumber(request.getPhoneNumber());
        client.setEmail(request.getEmail());
        client.setGender(request.getGender());
        client.setDateOfBirth(request.getDateOfBirth());
        client.setHairdresserNotes(request.getHairdresserNotes());
        return clientRepository.save(client);
    }

    @Transactional
    public Client update(UUID id, ClientRequest request) {
        Client client = getById(id);
        client.setFirstName(capitalize(request.getFirstName()));
        client.setLastName(capitalize(request.getLastName()));
        client.setPhoneNumber(request.getPhoneNumber());
        client.setEmail(request.getEmail());
        client.setGender(request.getGender());
        client.setDateOfBirth(request.getDateOfBirth());
        client.setHairdresserNotes(request.getHairdresserNotes());
        return clientRepository.save(client);
    }

    @Transactional
    public void deactivate(UUID id) {
        Client client = getById(id);
        client.setActive(false);
        clientRepository.save(client);
    }

    @Transactional(readOnly = true)
    public List<ClientHistoryItemDto> getHistory(UUID clientId, String type) {
        getById(clientId); // ensure client exists

        String normalized = (type == null || type.isBlank()) ? "ALL" : type.trim().toUpperCase();
        List<ClientHistoryItemDto> items = new ArrayList<>();

        if ("ALL".equals(normalized) || "SERVICE".equals(normalized)) {
            List<Appointment> appointments = appointmentRepository.findByClientIdOrderByStartTimeDescEager(clientId);
            for (Appointment appt : appointments) {
                items.add(new ClientHistoryItemDto(
                        appt.getId(),
                        "SERVICE",
                        appt.getStartTime(),
                        appt.getService().getName(),
                        1,
                        appt.getServicePriceAtBooking(),
                        appt.getServicePriceAtBooking(),
                        appt.getEmployee().getFullName(),
                        appt.getStatus().name(),
                        appt.getNote()
                ));
            }
        }

        if ("ALL".equals(normalized) || "PRODUCT".equals(normalized)) {
            List<InvoiceLineItem> products = invoiceLineItemRepository
                    .findByClientIdAndItemType(clientId, LineItemType.PRODUCT);
            for (InvoiceLineItem li : products) {
                items.add(new ClientHistoryItemDto(
                        li.getId(),
                        "PRODUCT",
                        li.getInvoice().getInvoiceDate(),
                        li.getItemName(),
                        li.getQuantity(),
                        li.getUnitPriceAtSale(),
                        li.getSubtotal(),
                        li.getInvoice().getAppointment().getEmployee().getFullName(),
                        "COMPLETED",
                        li.getInvoice().getNotes()
                ));
            }
        }

        items.sort(Comparator.comparing(ClientHistoryItemDto::getDate, Comparator.nullsLast(Comparator.reverseOrder())));
        return items;
    }
}
