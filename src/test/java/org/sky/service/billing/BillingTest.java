package org.sky.service.billing;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sky.service.exception.DuplicateSubscriptionException;
import org.sky.service.exception.InsufficientFundsException;
import org.sky.service.exception.SubscriptionNotFoundException;
import org.sky.service.model.CorporateSubscription;
import org.sky.service.model.Subscription;
import org.sky.service.model.UserSubscription;
import org.sky.service.service.DataGenerator;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BillingTest {
    private Billing billing;

    // Цены: 1000 (OneDay), 2400 (ThreeDays 1000*2.4), 15000 (OneDay 1500*1.0*10 мест)
    private Subscription cheap;
    private Subscription medium;
    private Subscription corporate;

    @BeforeEach
    void setUp() throws DuplicateSubscriptionException {
        billing = new Billing((message, recipient) -> { }); // уведомления в тестах не нужны

        cheap = UserSubscription.builder().ownerName("Дешёвый").basePrice(1000.0)
                .tariff(Subscription.TARIFF_ONE_DAY).balance(5000.0).build();
        medium = UserSubscription.builder().ownerName("Средний").basePrice(1000.0)
                .tariff(Subscription.TARIFF_THREE_DAYS).balance(100.0).build();
        corporate = CorporateSubscription.builder().ownerName("ООО Вершина").basePrice(1500.0)
                .tariff(Subscription.TARIFF_ONE_DAY).balance(100_000.0).activeLicensesCount(10).build();

        billing.registerSubscription("cheap@mail.com", cheap);
        billing.registerSubscription("medium@mail.com", medium);
        billing.registerSubscription("boss@vershina.ru", corporate);
    }

    @Test
    @DisplayName("Оплата несуществующего email -> SubscriptionNotFoundException")
    void paymentForUnknownEmailThrows() {
        // Arrange
        String unknownEmail = "nobody@mail.com";

        // Act + Assert
        assertThrows(SubscriptionNotFoundException.class,
                () -> billing.processPaymentByEmail(unknownEmail));
    }

    @Test
    @DisplayName("findVipClients возвращает только подписки дороже порога")
    void findVipClientsReturnsOnlyExpensive() {
        // Arrange
        double threshold = 2000.0;

        // Act
        List<Subscription> vip = billing.findVipClients(threshold);

        // Assert
        assertEquals(2, vip.size());
        assertTrue(vip.stream().allMatch(s -> s.calculateBillingPrice() > threshold));
        assertFalse(vip.contains(cheap));
        assertEquals(corporate, vip.get(0)); // отсортировано по убыванию цены
    }

    @Test
    @DisplayName("calculateTotalRevenue суммирует цены всех подписок")
    void calculateTotalRevenueSumsAllPrices() {
        // Arrange
        double expected = 1000.0 + 2400.0 + 15000.0;

        // Act
        double actual = billing.calculateTotalRevenue();

        // Assert
        assertEquals(expected, actual, 0.001);
    }

    @Test
    @DisplayName("countByTariff и groupByTariff считают подписки по тарифам")
    void countAndGroupByTariff() {
        // Arrange — данные подготовлены в setUp()

        // Act
        long oneDayCount = billing.countByTariff(Subscription.TARIFF_ONE_DAY);
        Map<String, Long> groups = billing.groupByTariff();

        // Assert
        assertEquals(2, oneDayCount);
        assertEquals(Map.of(Subscription.TARIFF_ONE_DAY, 2L, Subscription.TARIFF_THREE_DAYS, 1L), groups);
    }

    @Test
    @DisplayName("Повторная регистрация email -> DuplicateSubscriptionException")
    void duplicateEmailThrows() {
        // Arrange
        Subscription twin = UserSubscription.builder().ownerName("Двойник").basePrice(500.0)
                .tariff(Subscription.TARIFF_MORNING).balance(1000.0).build();

        // Act + Assert
        assertThrows(DuplicateSubscriptionException.class,
                () -> billing.registerSubscription("cheap@mail.com", twin));
    }

    @Test
    @DisplayName("Нехватка средств: исключение, баланс и статистика не меняются")
    void insufficientFundsDoesNotChangeBalance() {
        // Arrange
        double balanceBefore = medium.getBalance(); // 100 руб. при цене 2400

        // Act + Assert
        assertThrows(InsufficientFundsException.class,
                () -> billing.processPaymentByEmail("medium@mail.com"));
        assertEquals(balanceBefore, medium.getBalance());
        assertEquals(0, billing.getPaidOrdersCount());
    }

    @Test
    @DisplayName("Успешная оплата списывает деньги и увеличивает выручку")
    void successfulPaymentUpdatesBalanceAndRevenue() throws Exception {
        // Arrange — cheap: баланс 5000, цена 1000

        // Act
        billing.processPaymentByEmail("cheap@mail.com");

        // Assert
        assertEquals(4000.0, cheap.getBalance(), 0.001);
        assertEquals(1, billing.getPaidOrdersCount());
        assertEquals(1000.0, billing.getPaidRevenue(), 0.001);
    }

    @Test
    @DisplayName("Datafaker наполняет базу 50 уникальными записями")
    void dataGeneratorCreates50Users() {
        // Arrange
        Billing emptyBilling = new Billing((message, recipient) -> { });

        // Act
        new DataGenerator().fillDatabase(emptyBilling, 50);

        // Assert
        assertEquals(50, emptyBilling.size());
        assertEquals(50, emptyBilling.getAllEmails().stream().distinct().count());
    }
}
