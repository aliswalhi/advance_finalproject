package com.hotelhub.ui;

import com.hotelhub.exception.HotelException;
import com.hotelhub.payment.PaymentService;
import com.hotelhub.pricing.PricingPolicy;
import com.hotelhub.pricing.PricingService;
import com.hotelhub.report.MonthlyReport;
import com.hotelhub.report.ReportExporter;
import com.hotelhub.report.ReportService;
import java.io.PrintStream;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

public final class ManagerMenu {
    private final ConsoleInput input;
    private final PrintStream out;
    private final PricingService pricing;
    private final Map<String, PricingPolicy> policies;
    private final PaymentService payments;
    private final ReportService reports;
    private final ReportExporter exporter;

    public ManagerMenu(ConsoleInput input, PrintStream out, PricingService pricing, Map<String, PricingPolicy> policies,
                       PaymentService payments, ReportService reports, ReportExporter exporter) {
        this.input = input;
        this.out = out;
        this.pricing = pricing;
        this.policies = Map.copyOf(policies);
        this.payments = payments;
        this.reports = reports;
        this.exporter = exporter;
    }

    public void run() {
        while (true) {
            out.println("""

                    Manager
                    1. Change pricing policy
                    2. Change payment provider
                    3. View monthly occupancy
                    4. View monthly revenue
                    5. Export monthly reports
                    0. Return to main menu""");
            try {
                switch (input.read("Choose: ")) {
                    case "1" -> changePricing();
                    case "2" -> {
                        payments.selectProvider(input.required("Provider " + payments.providers() + ": "));
                        out.println("Payment provider updated.");
                    }
                    case "3" -> out.println(exporter.occupancyText(reports.monthly(input.month())));
                    case "4" -> out.println(exporter.revenueText(reports.monthly(input.month())));
                    case "5" -> exportReports();
                    case "0" -> {
                        return;
                    }
                    default -> out.println("Choose one of the listed options.");
                }
            } catch (HotelException | InvalidPathException e) {
                out.println("Error: " + e.getMessage());
            }
        }
    }

    private void changePricing() {
        String name = input.required("Pricing policy (STANDARD/RAMADAN): ").toUpperCase(Locale.ROOT);
        PricingPolicy policy = policies.get(name);
        if (policy == null) {
            throw new HotelException("Choose STANDARD or RAMADAN.");
        }
        pricing.setPolicy(policy);
        out.println("Pricing policy updated.");
    }

    private void exportReports() {
        MonthlyReport report = reports.monthly(input.month());
        Path destination = Path.of(input.required("New report file: "));
        exporter.export(report, destination);
        out.println("Report saved to " + destination.toAbsolutePath());
    }
}
