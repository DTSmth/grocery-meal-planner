package com.grocery.planner.exception;

public class RecipeParseException extends GroceryAppException {
    public RecipeParseException(String message) { super(message); }
    public RecipeParseException(String message, Throwable cause) { super(message, cause); }
}
