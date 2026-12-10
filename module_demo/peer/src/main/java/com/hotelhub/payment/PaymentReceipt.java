package com.hotelhub.payment;

import com.hotelhub.model.Money;
import java.util.Optional;

public record PaymentReceipt(String providerId, String applicationReference,
                             Optional<String> providerTransactionId, Money amount) {
}
