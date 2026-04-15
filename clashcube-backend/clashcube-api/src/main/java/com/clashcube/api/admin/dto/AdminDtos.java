package com.clashcube.api.admin.dto;

import java.time.Instant;
import java.util.List;

public class AdminDtos {
  public record ShippingEventDto(
      long id,
      String status,
      String location,
      String message,
      Instant eventTime
  ) {}

  public record AdminOrderRow(
      long id,
      String orderNo,
      Long userId,
      String status,
      String shippingStatus,
      String carrier,
      String trackingNo,
      int amountCents,
      String currency,
      String receiverName,
      String receiverPhone,
      String receiverAddress,
      String adminNote,
      Instant createdAt,
      Instant updatedAt,
      Instant shippedAt,
      Instant deliveredAt
  ) {}

  public record AdminOrderDetail(
      AdminOrderRow order,
      List<com.clashcube.api.dto.OrderItemDto> items,
      List<ShippingEventDto> shippingEvents
  ) {}

  public record PagedResponse<T>(
      List<T> items,
      long total,
      int page,
      int size
  ) {}

  public record UpdateNoteRequest(String note) {}

  public record ShipRequest(String carrier, String trackingNo) {}

  public record AddShippingEventRequest(String status, String location, String message, Instant eventTime) {}
}

