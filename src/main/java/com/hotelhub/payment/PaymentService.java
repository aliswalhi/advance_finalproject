package com.hotelhub.payment;

import com.hotelhub.exception.PaymentException;
import com.hotelhub.model.Money;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class PaymentService {
    private final Map<String, PaymentGateway> gateways;
    private String activeProvider;

    public PaymentService(Map<String, PaymentGateway> gateways, String initialProvider) {
        this.gateways = Map.copyOf(gateways);
        selectProvider(initialProvider);
    }

    public void selectProvider(String providerId) {
        String selected = providerId.strip().toUpperCase(Locale.ROOT);
        gateway(selected);
        activeProvider = selected;
    }

    public List<String> providers() {
        return gateways.keySet().stream().sorted().toList();
    }

    public PaymentReceipt pay(String bookingId, Money amount) {
        return gateway(activeProvider).pay(bookingId, amount);
    }

    public void refund(PaymentReceipt receipt, Money amount) {
        if (amount.isPositive()) {
            gateway(receipt.providerId()).refund(receipt, amount);
        }
    }

    private PaymentGateway gateway(String providerId) {
        PaymentGateway selected = gateways.get(providerId);
        if (selected == null) {
            throw new PaymentException("Unknown payment provider: " + providerId + ".");
        }
        return selected;
    }
}
