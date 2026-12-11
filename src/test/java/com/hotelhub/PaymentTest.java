package com.hotelhub;

import com.hotelhub.exception.PaymentException;
import com.hotelhub.model.Money;
import com.hotelhub.payment.*;
import com.thirdparty.GlobalPayGateway;
import com.thirdparty.PayFastClient;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PaymentTest {
    private Money money(String amount) {
        return new Money(new BigDecimal(amount));
    }

    @Test
    void realAdaptersRespectBothTransactionLimits() {
        var payFast = new PayFastAdapter(new PayFastClient(), "demo", "USD");
        var globalPay = new GlobalPayAdapter(new GlobalPayGateway(), "demo", "USD");
        assertDoesNotThrow(() -> payFast.pay("B1", money("5000.00")));
        assertThrows(PaymentException.class, () -> payFast.pay("B2", money("5000.01")));
        assertTrue(globalPay.pay("B3", money("3000.00")).providerTransactionId().isPresent());
        assertThrows(PaymentException.class, () -> globalPay.pay("B4", money("3000.01")));
    }

    @Test
    void switchingProvidersKeepsTheOriginalRefundGatewayAndTransactionId() {
        class RecordingGlobalPay extends GlobalPayGateway {
            String refundedId;
            @Override
            public void refund(String apiToken, String transactionId, BigDecimal amount) throws GlobalPayException {
                super.refund(apiToken, transactionId, amount);
                refundedId = transactionId;
            }
        }
        var original = new RecordingGlobalPay();
        var payments = new PaymentService(Map.of(
                GlobalPayAdapter.ID, new GlobalPayAdapter(original, "demo", "USD"),
                PayFastAdapter.ID, new PayFastAdapter(new PayFastClient(), "demo", "USD")), GlobalPayAdapter.ID);
        PaymentReceipt receipt = payments.pay("B1", money("150.00"));
        payments.selectProvider(PayFastAdapter.ID);
        payments.refund(receipt, money("75.00"));
        assertEquals(receipt.providerTransactionId().orElseThrow(), original.refundedId);
    }
}
