package org.sky.service.service;

import lombok.extern.slf4j.Slf4j;
import net.datafaker.Faker;
import org.sky.service.billing.Billing;
import org.sky.service.exception.DuplicateSubscriptionException;
import org.sky.service.exception.InstructorExpiredException;
import org.sky.service.exception.InvalidEmailException;
import org.sky.service.exception.PromoCodeExpiredException;
import org.sky.service.model.CorporateSubscription;
import org.sky.service.model.Instructor;
import org.sky.service.model.PromoCode;
import org.sky.service.model.Subscription;
import org.sky.service.model.UserSubscription;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/** Генератор тестовых данных на основе Datafaker. */
@Slf4j
public class DataGenerator {
    private static final String[] TARIFFS = {
            Subscription.TARIFF_ONE_DAY, Subscription.TARIFF_THREE_DAYS, Subscription.TARIFF_MORNING
    };

    private final Faker ruFaker = new Faker(Locale.forLanguageTag("ru")); // имена, компании
    private final Faker enFaker = new Faker(Locale.ENGLISH);              // email-адреса

    private final List<Instructor> instructors = List.of(
            new Instructor("Иван Петров", 800.0, LocalDate.now().plusYears(1)),
            new Instructor("Анна Смирнова", 1000.0, LocalDate.now().plusYears(1)),
            new Instructor("Олег Сидоров", 600.0, LocalDate.now().plusMonths(6)),
            new Instructor("Мария Лыжникова", 1200.0, LocalDate.now().plusMonths(3))
    );

    private final List<PromoCode> promoCodes = List.of(
            new PromoCode("SKI10", 10, LocalDate.now().plusMonths(1)),
            new PromoCode("WINTER25", 25, LocalDate.now().plusMonths(2)),
            new PromoCode("SNOW5", 5, LocalDate.now().plusYears(1))
    );

    /**
     * Генерирует count уникальных подписок и регистрирует их в billing.
     * Дубликаты email и невалидные адреса пропускаются — цикл крутится, пока не наберётся count.
     */
    public void fillDatabase(Billing billing, int count) {
        int created = 0;
        while (created < count) {
            String email = enFaker.internet().emailAddress();
            try {
                billing.registerSubscription(email, randomSubscription());
                created++;
            } catch (DuplicateSubscriptionException | InvalidEmailException e) {
                log.debug("Пропуск записи: {}", e.getMessage());
            }
        }
        log.info("Datafaker: сгенерировано {} пользователей", created);
    }

    /** Одна случайная подписка: 80% — физлица, 20% — компании. */
    public Subscription randomSubscription() {
        String tariff = ruFaker.options().option(TARIFFS);
        double basePrice = ruFaker.number().numberBetween(10, 41) * 100.0;   // 1000..4000
        double balance = ruFaker.number().numberBetween(5, 301) * 100.0;     // 500..30000

        Subscription sub = ruFaker.number().numberBetween(0, 10) < 8
                ? UserSubscription.builder()
                    .ownerName(ruFaker.name().firstName() + " " + ruFaker.name().lastName())
                    .basePrice(basePrice)
                    .tariff(tariff)
                    .balance(balance)
                    .build()
                : CorporateSubscription.builder()
                    .ownerName(ruFaker.company().name())
                    .basePrice(basePrice)
                    .tariff(tariff)
                    .balance(balance * 5)
                    .activeLicensesCount(ruFaker.number().numberBetween(2, 11))
                    .build();

        addRandomOptions(sub);
        addRandomPromo(sub);
        return sub;
    }

    /** Случайный набор опций: от 0 до 3 инструкторов на 1..4 часа. */
    private void addRandomOptions(Subscription sub) {
        IntStream.range(0, ruFaker.number().numberBetween(0, 4)).forEach(i -> {
            Instructor instructor = instructors.get(ruFaker.number().numberBetween(0, instructors.size()));
            try {
                sub.addInstructor(instructor, ruFaker.number().numberBetween(1, 5));
            } catch (InstructorExpiredException e) {
                log.warn(e.getMessage());
            }
        });
    }

    /** Примерно каждой третьей подписке достаётся промокод. */
    private void addRandomPromo(Subscription sub) {
        if (ruFaker.number().numberBetween(0, 3) == 0) {
            try {
                sub.applyPromoCode(promoCodes.get(ruFaker.number().numberBetween(0, promoCodes.size())));
            } catch (PromoCodeExpiredException e) {
                log.warn(e.getMessage());
            }
        }
    }
}
