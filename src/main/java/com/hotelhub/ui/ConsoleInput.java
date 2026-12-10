package com.hotelhub.ui;

import com.hotelhub.exception.HotelException;
import java.io.PrintStream;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Scanner;

public final class ConsoleInput {
    private final Scanner scanner;
    private final PrintStream out;

    public ConsoleInput(Scanner scanner, PrintStream out) {
        this.scanner = scanner;
        this.out = out;
    }

    public String read(String prompt) {
        out.print(prompt);
        if (!scanner.hasNextLine()) {
            throw new EndOfInput();
        }
        return scanner.nextLine().strip();
    }

    public String required(String prompt) {
        String value = read(prompt);
        if (value.isBlank()) {
            throw new HotelException("A value is required.");
        }
        return value;
    }

    public LocalDate date(String prompt) {
        try {
            return LocalDate.parse(required(prompt));
        } catch (DateTimeParseException e) {
            throw new HotelException("Enter a valid date as YYYY-MM-DD.");
        }
    }

    public YearMonth month() {
        String value = required("Month (YYYY-MM): ");
        if (!value.matches("[0-9]{4}-[0-9]{2}")) {
            throw new HotelException("Enter a valid month as YYYY-MM.");
        }
        try {
            return YearMonth.parse(value);
        } catch (DateTimeParseException e) {
            throw new HotelException("Enter a valid month as YYYY-MM.");
        }
    }

    public boolean yes(String prompt) {
        String value = read(prompt).toLowerCase(Locale.ROOT);
        return switch (value) {
            case "y", "yes" -> true;
            case "n", "no", "" -> false;
            default -> throw new HotelException("Enter yes or no.");
        };
    }

    static final class EndOfInput extends RuntimeException {
    }
}
