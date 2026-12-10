package com.finova.exception;

import java.util.Map;

public record ApiError(String timestamp, int status, String error, String message, Map<String, String> details, String path) {
}
