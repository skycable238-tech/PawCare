package com.pawcare.security;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

final class JsonErrors {

    private JsonErrors() { }

    /** Only pass fixed text: the message is not escaped. */
    static void write(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"message\":\"" + message + "\",\"fieldErrors\":{}}");
    }
}
