package com.hotelhub.pricing;

public abstract class ExtraDecorator implements PriceCalculator {
    protected final PriceCalculator wrapped;

    protected ExtraDecorator(PriceCalculator wrapped) {
        this.wrapped = wrapped;
    }
}
