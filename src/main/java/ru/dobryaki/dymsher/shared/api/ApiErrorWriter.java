package ru.dobryaki.dymsher.shared.api;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/** Keeps errors raised before controllers consistent with the HTTP error contract. */
@Component
public class ApiErrorWriter {
    private final tools.jackson.databind.ObjectWriter writer;

    public ApiErrorWriter(ObjectMapper mapper) {
        this.writer=mapper.writerFor(ApiError.class);
    }

    public void write(HttpServletResponse response, HttpStatus status, String code, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        writer.writeValue(response.getWriter(), new ApiError(code, message));
    }
}
