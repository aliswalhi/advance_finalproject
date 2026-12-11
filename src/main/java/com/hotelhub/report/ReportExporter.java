package com.hotelhub.report;

import com.hotelhub.exception.HotelException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public final class ReportExporter {
    public String occupancyText(MonthlyReport report) {
        return "Occupancy for " + report.month() + ": " + report.occupancyPercent().toPlainString() + "% ("
                + report.bookedNights() + " of " + report.capacity() + " room-nights)";
    }

    public String revenueText(MonthlyReport report) {
        return "Revenue for " + report.month() + ": " + report.revenue()
                + " USD (bookings " + report.grossRevenue() + ", refunds " + report.refunds() + ")";
    }

    public void export(MonthlyReport report, Path path) {
        try {
            Files.writeString(path, occupancyText(report) + System.lineSeparator() + revenueText(report)
                    + System.lineSeparator(), StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new HotelException("Could not export the report to " + path + ": " + e.getMessage(), e);
        }
    }
}
