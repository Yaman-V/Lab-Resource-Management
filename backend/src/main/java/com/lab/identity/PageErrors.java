package com.lab.identity;

import static java.util.stream.Collectors.joining;

import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;

/** Turns failed validation into the text a page shows, one problem per line. */
public final class PageErrors {
    private PageErrors() {}

    public static String text(Errors errors) {
        return errors.getAllErrors().stream().map(PageErrors::line).collect(joining("\n"));
    }

    private static String line(ObjectError error) {
        if (error instanceof FieldError field) {
            return field.getField() + ": " + (field.isBindingFailure() ? "invalid value" : field.getDefaultMessage());
        }
        return error.getDefaultMessage();
    }
}
