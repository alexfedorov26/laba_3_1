package org.sky.service.model;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;
import org.sky.service.exception.InvalidSubscriptionException;

/** Ски-пасс юридического лица. */
@Getter
@ToString(callSuper = true)
public class CorporateSubscription extends Subscription {
    private final int activeLicensesCount; // количество рабочих мест

    @Builder
    public CorporateSubscription(String ownerName, double basePrice, String tariff,
                                 double balance, int activeLicensesCount) {
        super(ownerName, basePrice, tariff, balance);
        if (activeLicensesCount < 1) {
            throw new InvalidSubscriptionException("Количество мест должно быть не меньше 1: " + activeLicensesCount);
        }
        this.activeLicensesCount = activeLicensesCount;
    }

    @Override
    public double calculateBillingPrice() {
        return applyDiscount(getBasePrice() * getTariffCoefficient() * activeLicensesCount + calculateOptionsTotal());
    }
}
