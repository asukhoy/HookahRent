package ru.dobryaki.dymsher.shared.api;

/** Shared Swagger examples for segment 2. */
public final class RentalExamples {
    public static final String CREATE_REQUEST = """
            {"pointCode":"PT-0001"}
            """;
    public static final String ISSUE_REQUEST = """
            {"bookingCode":"123456"}
            """;
    public static final String RETURN_REQUEST = """
            {"kitCode":"KIT-1181"}
            """;
    public static final String SANITATION_REQUEST = """
            {"result":"CLEANED","comment":"Обработка выполнена, комплектность проверена."}
            """;
    public static final String DAMAGED_REQUEST = """
            {"result":"DAMAGED","comment":"Трещина на колбе."}
            """;
    public static final String BOOKED = """
            {"id":1001,"status":"BOOKED","bookingCode":"123456","kitCode":"KIT-1181","issuePointCode":"PT-0001","returnPointCode":null,"tariffCode":"TF-DEMO","bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":null,"endedAt":null,"cost":null,"penalty":null,"currency":"RUB"}
            """;
    public static final String CANCELLED = """
            {"id":1001,"status":"CANCELLED","bookingCode":"123456","kitCode":"KIT-1181","issuePointCode":"PT-0001","returnPointCode":null,"tariffCode":"TF-DEMO","bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":null,"endedAt":null,"cost":null,"penalty":null,"currency":"RUB"}
            """;
    public static final String ACTIVE = """
            {"id":1001,"status":"ACTIVE","bookingCode":"123456","kitCode":"KIT-1181","issuePointCode":"PT-0001","returnPointCode":null,"tariffCode":"TF-DEMO","bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":"2026-01-15T10:05:00Z","endedAt":null,"cost":null,"penalty":null,"currency":"RUB"}
            """;
    public static final String COMPLETED = """
            {"id":1001,"status":"COMPLETED","bookingCode":"123456","kitCode":"KIT-1181","issuePointCode":"PT-0001","returnPointCode":"PT-0002","tariffCode":"TF-DEMO","bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":"2026-01-15T10:05:00Z","endedAt":"2026-01-15T12:05:00Z","cost":300.0,"penalty":0.0,"currency":"RUB"}
            """;
    public static final String RENTAL_LIST = """
            [{"id":1001,"status":"BOOKED","bookingCode":"123456","kitCode":"KIT-1181","issuePointCode":"PT-0001","returnPointCode":null,"tariffCode":"TF-DEMO","bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":null,"endedAt":null,"cost":null,"penalty":null,"currency":"RUB"},{"id":1101,"status":"BOOKED","bookingCode":"654321","kitCode":"KIT-2181","issuePointCode":"PT-0002","returnPointCode":null,"tariffCode":"TF-DEMO","bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":null,"endedAt":null,"cost":null,"penalty":null,"currency":"RUB"},{"id":1002,"status":"ACTIVE","bookingCode":"234567","kitCode":"KIT-2182","issuePointCode":"PT-0002","returnPointCode":null,"tariffCode":"TF-DEMO","bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":"2026-01-15T10:05:00Z","endedAt":null,"cost":null,"penalty":null,"currency":"RUB"},{"id":1003,"status":"COMPLETED","bookingCode":"345678","kitCode":"KIT-1191","issuePointCode":"PT-0001","returnPointCode":"PT-0001","tariffCode":"TF-DEMO","bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":"2026-01-15T10:05:00Z","endedAt":"2026-01-15T12:05:00Z","cost":300.0,"penalty":0.0,"currency":"RUB"},{"id":1004,"status":"OVERDUE","bookingCode":"456789","kitCode":"KIT-2192","issuePointCode":"PT-0002","returnPointCode":null,"tariffCode":"TF-DEMO","bookedAt":"2026-01-14T08:55:00Z","bookingExpiresAt":"2026-01-14T09:10:00Z","startedAt":"2026-01-14T09:00:00Z","endedAt":null,"cost":null,"penalty":10000.0,"currency":"RUB"},{"id":1005,"status":"CANCELLED","bookingCode":"567890","kitCode":"KIT-1184","issuePointCode":"PT-0001","returnPointCode":null,"tariffCode":"TF-DEMO","bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":null,"endedAt":null,"cost":null,"penalty":null,"currency":"RUB"}]
            """;
    public static final String PARTNER_BOOKINGS = """
            [{"id":1001,"status":"BOOKED","kitCode":"KIT-1181","issuePointCode":"PT-0001","returnPointCode":null,"bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":null,"endedAt":null}]
            """;
    public static final String KITS = """
            [{"code":"KIT-1181","pointCode":"PT-0001","status":"RESERVED"},{"code":"KIT-1182","pointCode":"PT-0001","status":"READY"},{"code":"KIT-1183","pointCode":"PT-0001","status":"READY"},{"code":"KIT-1191","pointCode":"PT-0001","status":"NEEDS_SANITATION"},{"code":"KIT-1192","pointCode":"PT-0001","status":"REPAIR"}]
            """;
    public static final String ISSUED = """
            {"rental":{"id":1001,"status":"ACTIVE","kitCode":"KIT-1181","issuePointCode":"PT-0001","returnPointCode":null,"bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":"2026-01-15T10:05:00Z","endedAt":null},"kit":{"code":"KIT-1181","pointCode":null,"status":"IN_RENT"}}
            """;
    public static final String RETURNED = """
            {"rental":{"id":1001,"status":"COMPLETED","kitCode":"KIT-1181","issuePointCode":"PT-0001","returnPointCode":"PT-0002","bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":"2026-01-15T10:05:00Z","endedAt":"2026-01-15T12:05:00Z"},"kit":{"code":"KIT-1181","pointCode":"PT-0002","status":"NEEDS_SANITATION"}}
            """;
    public static final String CLEANED = """
            {"id":5001,"kit":{"code":"KIT-1181","pointCode":"PT-0002","status":"READY"},"result":"CLEANED","performedAt":"2026-01-15T12:30:00Z","comment":"Обработка выполнена, комплектность проверена."}
            """;
    public static final String DAMAGED = """
            {"id":5001,"kit":{"code":"KIT-1181","pointCode":"PT-0002","status":"REPAIR"},"result":"DAMAGED","performedAt":"2026-01-15T12:30:00Z","comment":"Трещина на колбе."}
            """;
    public static final String INVALID_REQUEST = """
            {"code":"INVALID_REQUEST","message":"The request body must match the documented fields."}
            """;
    public static final String NOT_FOUND = """
            {"code":"RESOURCE_NOT_FOUND","message":"The requested resource is unavailable."}
            """;
    public static final String UNAUTHORIZED = """
            {"code":"AUTHENTICATION_REQUIRED","message":"An example Bearer token is required."}
            """;
    public static final String FORBIDDEN = """
            {"code":"ACCESS_DENIED","message":"This operation is unavailable to this demo role."}
            """;
    public static final String CONFLICT = """
            {"code":"INVALID_RENTAL_STATE","message":"Only a BOOKED fixture can be cancelled."}
            """;
    public static final String KIT_CONFLICT = """
            {"code":"INVALID_KIT_STATE","message":"Only a NEEDS_SANITATION fixture can be processed."}
            """;
    private RentalExamples() { }
}
