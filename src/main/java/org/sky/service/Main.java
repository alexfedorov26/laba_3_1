package org.sky.service;

import org.sky.service.billing.Billing;
import org.sky.service.exception.DuplicateSubscriptionException;
import org.sky.service.exception.InstructorExpiredException;
import org.sky.service.exception.InsufficientFundsException;
import org.sky.service.exception.InvalidEmailException;
import org.sky.service.exception.InvalidInstructorException;
import org.sky.service.exception.InvalidPromoCodeException;
import org.sky.service.exception.InvalidSubscriptionException;
import org.sky.service.exception.PromoCodeExpiredException;
import org.sky.service.exception.SubscriptionNotFoundException;
import org.sky.service.model.Instructor;
import org.sky.service.model.PromoCode;
import org.sky.service.model.Subscription;
import org.sky.service.model.UserSubscription;
import org.sky.service.service.DataGenerator;
import org.sky.service.service.impl.EmailNotification;

import java.time.LocalDate;
import java.util.List;

public class Main {
    private static final int USERS_COUNT = 50;
    private static final double VIP_THRESHOLD = 10_000.0;

    public static void main(String[] args) {
        Billing billing = new Billing(new EmailNotification());

        // ---------- Этап 3: генерация 50 пользователей (Datafaker) ----------
        new DataGenerator().fillDatabase(billing, USERS_COUNT);
        billing.printRegistry();

        // ---------- Этап 4: аналитика (Stream API) ----------
        System.out.println("\n========== АНАЛИТИКА (Stream API) ==========");
        System.out.printf("Подписок в базе:               %d%n", billing.size());
        System.out.printf("Потенциальная выручка по базе: %.2f руб.%n", billing.calculateTotalRevenue());
        System.out.printf("Средняя стоимость подписки:    %.2f руб.%n", billing.calculateAveragePrice());
        System.out.printf("Подписок с промокодом:         %d%n", billing.countWithPromo());
        System.out.printf("Тариф ThreeDays (count):       %d%n", billing.countByTariff(Subscription.TARIFF_THREE_DAYS));
        System.out.println("Группировка по тарифам:        " + billing.groupByTariff());

        List<Subscription> vip = billing.findVipClients(VIP_THRESHOLD);
        System.out.printf("%nVIP-клиенты (дороже %.0f руб.): %d шт.%n", VIP_THRESHOLD, vip.size());
        vip.forEach(s -> System.out.printf("  %-30s %-9s %10.2f руб.%n",
                s.getOwnerName(), s.getTariff(), s.calculateBillingPrice()));

        try {
            Subscription top = billing.findMostExpensive();
            System.out.printf("%nСамая дорогая подписка: %s — %.2f руб.%n",
                    top.getOwnerName(), top.calculateBillingPrice());
        } catch (SubscriptionNotFoundException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }

        // ---------- Оплата всех подписок ----------
        System.out.println("\n--- Оплата всех подписок ---");
        billing.getAllEmails().forEach(email -> {
            try {
                billing.processPaymentByEmail(email);
            } catch (SubscriptionNotFoundException | InsufficientFundsException e) {
                System.out.println("Отказ: " + e.getMessage());
            }
        });

        // ---------- Демонстрация исключений ----------
        System.out.println("\n--- Демонстрация исключений ---");
        try {
            billing.processPaymentByEmail("fake@mail.com");
        } catch (SubscriptionNotFoundException | InsufficientFundsException e) {
            System.out.println("Не найдено: " + e.getMessage());
        } finally {
            System.out.println("Блок finally: попытка оплаты завершена, программа продолжает работу.");
        }

        try {
            UserSubscription.builder().ownerName("Тест Тестов").basePrice(-500.0)
                    .tariff(Subscription.TARIFF_ONE_DAY).balance(1000.0).build();
        } catch (InvalidSubscriptionException e) {
            System.out.println("Подписка: " + e.getMessage());
        }

        try {
            billing.registerSubscription("bad-email", UserSubscription.builder()
                    .ownerName("Без почты").basePrice(1000.0)
                    .tariff(Subscription.TARIFF_ONE_DAY).balance(500.0).build());
        } catch (InvalidEmailException | DuplicateSubscriptionException e) {
            System.out.println("Email: " + e.getMessage());
        }

        try {
            new Instructor("Bad Name 123", 700.0, LocalDate.now().plusYears(1));
        } catch (InvalidInstructorException e) {
            System.out.println("Инструктор: " + e.getMessage());
        }

        try {
            Instructor expired = new Instructor("Пётр Старый", 500.0, LocalDate.of(2020, 1, 1));
            UserSubscription.builder().ownerName("Новичок").basePrice(1000.0)
                    .tariff(Subscription.TARIFF_ONE_DAY).balance(5000.0).build()
                    .addInstructor(expired, 1);
        } catch (InstructorExpiredException e) {
            System.out.println("Договор: " + e.getMessage());
        }

        try {
            new PromoCode("bad code!", 10, LocalDate.now().plusDays(1));
        } catch (InvalidPromoCodeException e) {
            System.out.println("Промокод: " + e.getMessage());
        }

        try {
            UserSubscription.builder().ownerName("Опоздавший").basePrice(1000.0)
                    .tariff(Subscription.TARIFF_ONE_DAY).balance(5000.0).build()
                    .applyPromoCode(new PromoCode("OLD2020", 50, LocalDate.of(2020, 12, 31)));
        } catch (PromoCodeExpiredException e) {
            System.out.println("Промокод: " + e.getMessage());
        }

        System.out.println();
        billing.printStats();
    }
}
