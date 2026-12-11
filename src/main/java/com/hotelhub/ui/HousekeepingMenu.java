package com.hotelhub.ui;

import com.hotelhub.exception.HotelException;
import com.hotelhub.housekeeping.HousekeepingService;
import com.hotelhub.housekeeping.HousekeepingTask;
import java.io.PrintStream;
import java.util.Locale;

public final class HousekeepingMenu {
    private final ConsoleInput input;
    private final PrintStream out;
    private final HousekeepingService housekeeping;

    public HousekeepingMenu(ConsoleInput input, PrintStream out, HousekeepingService housekeeping) {
        this.input = input;
        this.out = out;
        this.housekeeping = housekeeping;
    }

    public void run() {
        while (true) {
            out.println("""

                    Housekeeping
                    1. List cleaning tasks
                    2. Mark room as cleaned
                    0. Return to main menu""");
            try {
                switch (input.read("Choose: ")) {
                    case "1" -> listTasks();
                    case "2" -> {
                        housekeeping.markCleaned(input.required("Task ID: ").toUpperCase(Locale.ROOT));
                        out.println("Cleaning completed. Room is available.");
                    }
                    case "0" -> {
                        return;
                    }
                    default -> out.println("Choose one of the listed options.");
                }
            } catch (HotelException e) {
                out.println("Error: " + e.getMessage());
            }
        }
    }

    private void listTasks() {
        var tasks = housekeeping.listTasks();
        if (tasks.isEmpty()) {
            out.println("No cleaning tasks.");
        }
        for (HousekeepingTask task : tasks) {
            out.println(task.bookingId() + "  Room " + task.room().number()
                    + (task.completed() ? "  COMPLETED" : "  TO CLEAN"));
        }
    }
}
