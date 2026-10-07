package ru.dobryaki.dymsher.partner;


import io.swagger.v3.oas.annotations.media.Schema;
import ru.dobryaki.dymsher.kit.KitView;

@Schema(description = "Connected canned rental and kit snapshots after issue or return.")
public record PartnerOperationView(PartnerRentalView rental, KitView kit) {
}
