package com.spendwise.web;

import javax.validation.constraints.Digits;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

public record AccountRequest(
        @NotBlank(message = "Enter an account name.")
        @Size(min = 2, max = 50, message = "Account name must be 2 to 50 characters.")
        String name,

        @NotBlank(message = "Choose an account type.")
        @Pattern(regexp = "CASH|BANK|CREDIT_CARD", message = "Choose a valid account type.")
        String accountType,

        @NotNull(message = "Enter an opening balance.")
        @Digits(integer = 10, fraction = 2, message = "Opening balance may have at most two decimal places.")
        BigDecimal openingBalance,

        @NotNull(message = "Choose whether the account is active.")
        Boolean active) {
}