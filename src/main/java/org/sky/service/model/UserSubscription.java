package org.sky.service.model;

import lombok.Builder;
import lombok.ToString;

/** Ски-пасс физического лица. */
@ToString(callSuper = true)
public class UserSubscription extends Subscription {

    /** @Builder на конструкторе: билдер проходит через валидацию родителя. */
    @Builder
    public UserSubscription(String ownerName, double basePrice, String tariff, double balance) {
        super(ownerName, basePrice, tariff, balance);
    }

    @Override
    public double calculateBillingPrice() {
        return applyDiscount(getBasePrice() * getTariffCoefficient() + calculateOptionsTotal());
    }
}
