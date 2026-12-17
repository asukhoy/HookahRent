package ru.dobryaki.dymsher.shared.api;
public record ApiError(String code, String message, String requestId){
    public ApiError(String code,String message){this(code,message,org.slf4j.MDC.get("requestId"));}
}
