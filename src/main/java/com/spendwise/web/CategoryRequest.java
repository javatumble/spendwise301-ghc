package com.spendwise.web;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Enter a category name.")
        @Size(min = 2, max = 40, message = "Category name must be 2 to 40 characters.")
        String name,

        @NotBlank(message = "Choose a category kind.")
        @Pattern(regexp = "EXPENSE|INCOME", message = "Choose Expense or Income.")
        String kind,

        @Size(max = 7, message = "Color must be a six-digit hex value.")
        @Pattern(regexp = "^$|^#[0-9A-Fa-f]{6}$", message = "Color must use the format #RRGGBB.")
        String color) {
}