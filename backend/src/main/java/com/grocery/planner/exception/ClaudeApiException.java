package com.grocery.planner.exception;

public class ClaudeApiException extends GroceryAppException {
    public ClaudeApiException(String message) { super(message); }
    public ClaudeApiException(String message, Throwable cause) { super(message, cause); }
}
