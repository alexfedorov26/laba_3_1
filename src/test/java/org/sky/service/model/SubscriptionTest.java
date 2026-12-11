package org.sky.service.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sky.service.exception.InvalidSubscriptionException;
import org.sky.service.exception.PromoCodeExpiredException;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class SubscriptionTest {

    @Test
    @DisplayName("Цена = тариф + несколько опций - скидка промокода")
    void priceWithTariffOptionsAndPromo() throws Exception {
        // Arrange
        Subscription sub = UserSubscription.builder().ownerName("Алексей Козлов").basePrice(2000.0)
                .tariff(Subscription.TARIFF_THREE_DAYS).balance(20_000.0).build();
        sub.addInstructor(new Instructor("Иван Петров", 800.0, LocalDate.now().plusYears(1)), 2);   // 1600
        sub.addInstructor(new Instructor("Анна Смирнова", 1000.0, LocalDate.now().plusYears(1)), 1); // 1000
        sub.applyPromoCode(new PromoCode("SKI10", 10, LocalDate.now().plusMonths(1)));

        // Act
        double price = sub.calculateBillingPrice();

        // Assert: (2000 * 2.4 + 1600 + 1000) * 0.9 = 7400 * 0.9 = 6660
        assertEquals(6660.0, price, 0.001);
    }

    @Test
    @DisplayName("Отрицательная цена -> InvalidSubscriptionException")
    void negativePriceThrows() {
        // Arrange
        double negativePrice = -500.0;

        // Act + Assert
        InvalidSubscriptionException ex = assertThrows(InvalidSubscriptionException.class,
                () -> new UserSubscription("Тест Тестов", negativePrice, Subscription.TARIFF_ONE_DAY, 1000.0));
        assertTrue(ex.getMessage().contains("Базовая стоимость"));
    }

    @Test
    @DisplayName("Просроченный промокод -> PromoCodeExpiredException, скидка не применяется")
    void expiredPromoIsRejected() {
        // Arrange
        Subscription sub = UserSubscription.builder().ownerName("Мария").basePrice(1000.0)
                .tariff(Subscription.TARIFF_MORNING).balance(5000.0).build();
        PromoCode expired = new PromoCode("OLD2020", 50, LocalDate.of(2020, 12, 31));

        // Act + Assert
        assertThrows(PromoCodeExpiredException.class, () -> sub.applyPromoCode(expired));
        assertNull(sub.getAppliedPromo());
        assertEquals(800.0, sub.calculateBillingPrice(), 0.001); // 1000 * 0.8, без скидки
    }

    @Test
    @DisplayName("Корпоративная подписка учитывает количество мест")
    void corporatePriceDependsOnLicenses() {
        // Arrange
        Subscription corp = CorporateSubscription.builder().ownerName("ООО Сноуборд").basePrice(1800.0)
                .tariff(Subscription.TARIFF_ONE_DAY).balance(50_000.0).activeLicensesCount(5).build();

        // Act
        double price = corp.calculateBillingPrice();

        // Assert: 1800 * 1.0 * 5
        assertEquals(9000.0, price, 0.001);
    }
}
