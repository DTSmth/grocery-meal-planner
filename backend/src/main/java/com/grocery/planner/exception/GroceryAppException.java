package com.grocery.planner.exception;

public class GroceryAppException extends RuntimeException {
    public GroceryAppException(String message) { super(message); }
    public GroceryAppException(String message, Throwable cause) { super(message, cause); }
}
