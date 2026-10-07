package ru.dobryaki.dymsher.booking;


import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Only the pickup point is supplied; client, kit, tariff and times are selected by the stub.")
public record CreateBookingRequest(@Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "PT-0001") String pointCode) {
}
