package com.hotelhub.refund;

import com.hotelhub.model.Booking;
import com.hotelhub.model.Membership;
import com.hotelhub.model.Money;
import com.hotelhub.payment.PaymentReceipt;
import com.hotelhub.payment.PaymentService;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

public final class RefundService {
    private final PaymentService payments;
    private final Map<Membership, RefundPolicy> policies;

    public RefundService(PaymentService payments, Map<Membership, RefundPolicy> policies) {
        this.payments = payments;
        this.policies = Map.copyOf(policies);
    }

    public Optional<RefundReceipt> process(Booking booking, PaymentReceipt payment, LocalDate today) {
        Money amount = policies.get(booking.guest().membership()).amount(booking, today);
        if (!amount.isPositive()) {
            return Optional.empty();
        }
        payments.refund(payment, amount);
        return Optional.of(new RefundReceipt(amount, today));
    }
}
