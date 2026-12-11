package com.hotelhub.payment;

import com.hotelhub.exception.PaymentException;
import com.hotelhub.model.Money;
import com.thirdparty.GlobalPayGateway;
import com.thirdparty.GlobalPayGateway.GlobalPayException;
import java.util.Optional;

public final class GlobalPayAdapter implements PaymentGateway {
    public static final String ID = "GLOBALPAY";
    private final GlobalPayGateway gateway;
    private final String apiToken;
    private final String currency;

    public GlobalPayAdapter(GlobalPayGateway gateway, String apiToken, String currency) {
        this.gateway = gateway;
        this.apiToken = apiToken;
        this.currency = currency;
    }

    @Override
    public PaymentReceipt pay(String bookingId, Money amount) {
        try {
            String reference = gateway.charge(apiToken, amount.amount(), currency, bookingId);
            return new PaymentReceipt(ID, bookingId, Optional.of(reference), amount);
        } catch (GlobalPayException e) {
            String reason = amount.isPositive() ? "it exceeds 3000.00." : "the amount must be positive.";
            throw new PaymentException("GlobalPay declined the payment because " + reason);
        }
    }

    @Override
    public void refund(PaymentReceipt receipt, Money amount) {
        String reference = receipt.providerTransactionId()
                .orElseThrow(() -> new PaymentException("The original GlobalPay transaction ID is missing."));
        try {
            gateway.refund(apiToken, reference, amount.amount());
        } catch (GlobalPayException e) {
            throw new PaymentException("GlobalPay declined the refund amount.");
        }
    }
}
