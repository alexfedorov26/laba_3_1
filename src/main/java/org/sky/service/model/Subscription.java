package org.sky.service.model;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.ToString;
import org.sky.service.exception.InstructorExpiredException;
import org.sky.service.exception.InsufficientFundsException;
import org.sky.service.exception.InvalidSubscriptionException;
import org.sky.service.exception.PromoCodeExpiredException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Абстрактный ски-пасс. Хранит список нанятых инструкторов и применённый промокод. */
@Getter
@ToString
public abstract class Subscription {
    public static final String TARIFF_ONE_DAY = "OneDay";       // 1 день
    public static final String TARIFF_THREE_DAYS = "ThreeDays"; // 3 дня
    public static final String TARIFF_MORNING = "Morning";      // утренний

    private static final int MAX_HOURS = 8;

    private final String ownerName;
    private final double basePrice;
    private final String tariff;
    private double balance;
    private PromoCode appliedPromo;

    @Getter(AccessLevel.NONE) // свой геттер ниже — отдаёт неизменяемую копию
    private final List<InstructorBooking> bookings = new ArrayList<>();

    // Конструктор оставлен вручную, т.к. содержит валидацию входных данных
    protected Subscription(String ownerName, double basePrice, String tariff, double balance) {
        if (ownerName == null || ownerName.isBlank()) {
            throw new InvalidSubscriptionException("Имя владельца не может быть пустым");
        }
        if (basePrice <= 0) {
            throw new InvalidSubscriptionException("Базовая стоимость должна быть больше 0: " + basePrice);
        }
        if (!isKnownTariff(tariff)) {
            throw new InvalidSubscriptionException("Неизвестный тариф: " + tariff);
        }
        if (balance < 0) {
            throw new InvalidSubscriptionException("Баланс не может быть отрицательным: " + balance);
        }
        this.ownerName = ownerName.trim();
        this.basePrice = basePrice;
        this.tariff = tariff;
        this.balance = balance;
    }

    private static boolean isKnownTariff(String tariff) {
        return TARIFF_ONE_DAY.equals(tariff)
                || TARIFF_THREE_DAYS.equals(tariff)
                || TARIFF_MORNING.equals(tariff);
    }

    /** Коэффициент тарифа: 1 день 0%, 3 дня +140%, утренний -20%. */
    protected double getTariffCoefficient() {
        return switch (tariff) {
            case TARIFF_ONE_DAY -> 1.0;
            case TARIFF_THREE_DAYS -> 2.4;
            case TARIFF_MORNING -> 0.8;
            default -> throw new InvalidSubscriptionException("Неизвестный тариф: " + tariff);
        };
    }

    /** У каждого типа подписки своя формула. */
    public abstract double calculateBillingPrice();

    /** Суммирует стоимость всех услуг через Stream API. */
    protected double calculateOptionsTotal() {
        return bookings.stream()
                .mapToDouble(InstructorBooking::getCost)
                .sum();
    }

    /** Применяет скидку промокода (если он есть) и округляет до копеек. */
    protected double applyDiscount(double amount) {
        double result = appliedPromo == null ? amount : appliedPromo.apply(amount);
        return round(result);
    }

    public void addInstructor(Instructor instructor, int hours) throws InstructorExpiredException {
        if (instructor == null) {
            throw new IllegalArgumentException("Инструктор не может быть null");
        }
        if (hours < 1 || hours > MAX_HOURS) {
            throw new IllegalArgumentException("Количество часов должно быть от 1 до " + MAX_HOURS + ": " + hours);
        }
        if (instructor.isContractExpired()) {
            throw new InstructorExpiredException("Договор инструктора " + instructor.getName()
                    + " истёк " + instructor.getContractEnd());
        }
        bookings.add(new InstructorBooking(instructor, hours));
    }

    public void applyPromoCode(PromoCode promo) throws PromoCodeExpiredException {
        if (promo == null) {
            throw new IllegalArgumentException("Промокод не может быть null");
        }
        if (promo.isExpired()) {
            throw new PromoCodeExpiredException("Срок действия промокода " + promo.getCode()
                    + " истёк " + promo.getValidUntil());
        }
        this.appliedPromo = promo;
    }

    /** Списывает сумму с баланса. */
    public void withdraw(double amount) throws InsufficientFundsException {
        if (amount > balance) {
            throw new InsufficientFundsException(String.format(
                    "Недостаточно средств у %s: нужно %.2f руб., на балансе %.2f руб.", ownerName, amount, balance));
        }
        balance -= amount;
    }

    protected static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public List<InstructorBooking> getBookings() {
        return Collections.unmodifiableList(bookings);
    }
}
