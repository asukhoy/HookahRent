package ru.dobryaki.dymsher.partner;


import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Code presented by the client. Pickup point comes from the demo partner identity.")
public record IssueRequest(@Schema(requiredMode = Schema.RequiredMode.REQUIRED, pattern = "[0-9]{6}", example = "123456") String bookingCode) {
}
