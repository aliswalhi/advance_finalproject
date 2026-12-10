package com.hotelhub.ui;

import com.hotelhub.acceptance.AcceptanceRunner;
import java.io.PrintStream;

public final class ConsoleMenu {
    private final ConsoleInput input;
    private final PrintStream out;
    private final ReceptionistMenu receptionist;
    private final HousekeepingMenu housekeeping;
    private final ManagerMenu manager;
    private final AcceptanceRunner acceptance;

    public ConsoleMenu(ConsoleInput input, PrintStream out, ReceptionistMenu receptionist,
                       HousekeepingMenu housekeeping, ManagerMenu manager, AcceptanceRunner acceptance) {
        this.input = input;
        this.out = out;
        this.receptionist = receptionist;
        this.housekeeping = housekeeping;
        this.manager = manager;
        this.acceptance = acceptance;
    }

    public void run() {
        try {
            while (true) {
                out.println("""

                        HotelHub
                        1. Receptionist
                        2. Housekeeping
                        3. Manager
                        4. Run acceptance scenarios
                        0. Exit""");
                switch (input.read("Choose: ")) {
                    case "1" -> receptionist.run();
                    case "2" -> housekeeping.run();
                    case "3" -> manager.run();
                    case "4" -> acceptance.runAll();
                    case "0" -> {
                        return;
                    }
                    default -> out.println("Choose one of the listed options.");
                }
            }
        } catch (ConsoleInput.EndOfInput e) {
            out.println("Input closed. Exiting HotelHub.");
        }
    }
}
