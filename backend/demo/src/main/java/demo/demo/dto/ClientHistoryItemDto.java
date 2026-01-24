package demo.demo.dto;

import java.time.LocalDateTime;

public record ClientHistoryItemDto(
        String type,              // SERVICE | PRODUCT
        Long reservationId,
        Long invoiceId,
        Long refId,

        String name,              // naziv usluge ili proizvoda
        Integer quantity,         // 1 za uslugu, >1 za proizvod
        Double unitPrice,
        Double lineTotal,

        LocalDateTime date,       // start_time ili created_at
        String status,            // SCHEDULED, COMPLETED, ...
        String employeeName,
        String employeeLastName,

        Boolean paid,
        String paymentMethod      // samo za PRODUCT (može null)
) {}
