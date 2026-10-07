package ru.dobryaki.dymsher.partner;


import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kit may originate anywhere in the network. Return point comes from the partner identity.")
public record ReturnRequest(@Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "KIT-1181") String kitCode) {
}
