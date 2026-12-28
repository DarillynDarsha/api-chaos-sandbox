package com.chaossandbox.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Map;

public class ProxyRequest {

    @NotNull(message = "HTTP method is required")
    @Pattern(
            regexp = "GET|POST|PUT|PATCH|DELETE",
            flags = Pattern.Flag.CASE_INSENSITIVE,
            message = "Unsupported HTTP method"
    )
    private String method;

    @NotBlank(message = "Request path is required")
    @Size(max = 2048, message = "Request path is too long")
    private String path;

    private Map<String, String> headers;

    @Size(max = 100000, message = "Request body is too large")
    private String body;

    public ProxyRequest() {
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public void setHeaders(Map<String, String> headers) {
        this.headers = headers;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }
}
