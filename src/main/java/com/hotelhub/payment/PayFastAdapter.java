package com.hotelhub.payment;

import com.hotelhub.exception.PaymentException;
import com.hotelhub.model.Money;
import com.thirdparty.PayFastClient;
import java.util.Optional;

public final class PayFastAdapter implements PaymentGateway {
    public static final String ID = "PAYFAST";
    private final PayFastClient client;
    private final String merchantKey;
    private final String currency;

    public PayFastAdapter(PayFastClient client, String merchantKey, String currency) {
        this.client = client;
        this.merchantKey = merchantKey;
        this.currency = currency;
    }

    @Override
    public PaymentReceipt pay(String bookingId, Money amount) {
        int code = client.makeTxn(merchantKey, cents(amount), currency);
        if (code == 451) {
            throw new PaymentException("PayFast declined the payment because it exceeds 5000.00.");
        }
        if (code != 0) {
            throw new PaymentException("PayFast declined the payment amount.");
        }
        return new PaymentReceipt(ID, bookingId, Optional.empty(), amount);
    }

    @Override
    public void refund(PaymentReceipt receipt, Money amount) {
        if (client.reverseTxn(merchantKey, cents(amount)) != 0) {
            throw new PaymentException("PayFast declined the refund amount.");
        }
    }

    private long cents(Money amount) {
        try {
            return amount.amount().movePointRight(2).longValueExact();
        } catch (ArithmeticException e) {
            throw new PaymentException("The amount is too large for PayFast.");
        }
    }
}
