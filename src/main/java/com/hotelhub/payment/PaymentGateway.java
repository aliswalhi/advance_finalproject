package com.hotelhub.payment;

import com.hotelhub.model.Money;

public interface PaymentGateway {
    PaymentReceipt pay(String bookingId, Money amount);
    void refund(PaymentReceipt receipt, Money amount);
}
