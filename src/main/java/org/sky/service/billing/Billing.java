package org.sky.service.billing;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sky.service.exception.DuplicateSubscriptionException;
import org.sky.service.exception.InsufficientFundsException;
import org.sky.service.exception.InvalidEmailException;
import org.sky.service.exception.SubscriptionNotFoundException;
import org.sky.service.model.Subscription;
import org.sky.service.service.NotificationService;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Сервисный слой: реестр подписок (HashMap), оплаты и аналитика на Stream API. */
@RequiredArgsConstructor
public class Billing {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[\\w.+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");

    // Ключ: email пользователя, значение: его подписка
    private final Map<String, Subscription> database = new HashMap<>();
    private final NotificationService notificationService;

    @Getter
    private int paidOrdersCount = 0;
    @Getter
    private double paidRevenue = 0.0;

    public void registerSubscription(String email, Subscription sub) throws DuplicateSubscriptionException {
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new InvalidEmailException("Некорректный email: \"" + email + "\"");
        }
        if (sub == null) {
            throw new IllegalArgumentException("Подписка не может быть null");
        }
        if (database.containsKey(email)) {
            throw new DuplicateSubscriptionException("Пользователь с email " + email + " уже зарегистрирован!");
        }
        database.put(email, sub);
    }

    public void processPaymentByEmail(String email)
            throws SubscriptionNotFoundException, InsufficientFundsException {
        Subscription sub = database.get(email);
        if (sub == null) {
            throw new SubscriptionNotFoundException(
                    "Пользователь с email " + email + " не зарегистрирован в SkyService!");
        }

        double price = sub.calculateBillingPrice();
        sub.withdraw(price); // может выбросить InsufficientFundsException

        paidOrdersCount++;
        paidRevenue += price;

        String receipt = String.format(
                "Оплата ски-пасса \"%s\" (тариф %s) на сумму %.2f руб. принята. Остаток: %.2f руб.",
                sub.getOwnerName(), sub.getTariff(), price, sub.getBalance());
        notificationService.sendNotification(receipt, email);
    }

    public int size() {
        return database.size();
    }

    public List<String> getAllEmails() {
        return database.keySet().stream().sorted().toList();
    }

    // ===================== Аналитика: только Stream API =====================

    /** 1. Фильтрация: VIP-клиенты, чья итоговая подписка дороже minPrice (по убыванию цены). */
    public List<Subscription> findVipClients(double minPrice) {
        return database.values().stream()
                .filter(sub -> sub.calculateBillingPrice() > minPrice)
                .sorted(Comparator.comparingDouble(Subscription::calculateBillingPrice).reversed())
                .toList();
    }

    /** 2. Агрегация: потенциальная выручка по всей базе. */
    public double calculateTotalRevenue() {
        return database.values().stream()
                .mapToDouble(Subscription::calculateBillingPrice)
                .sum();
    }

    /** 3а. Количество подписок заданного тарифа. */
    public long countByTariff(String tariff) {
        return database.values().stream()
                .filter(sub -> sub.getTariff().equals(tariff))
                .count();
    }

    /** 3б. Группировка: тариф -> количество подписок. */
    public Map<String, Long> groupByTariff() {
        return database.values().stream()
                .collect(Collectors.groupingBy(Subscription::getTariff, TreeMap::new, Collectors.counting()));
    }

    /** Доп.: средняя стоимость подписки (0, если база пуста). */
    public double calculateAveragePrice() {
        return database.values().stream()
                .mapToDouble(Subscription::calculateBillingPrice)
                .average()
                .orElse(0.0);
    }

    /** Доп.: сколько подписок оформлено с промокодом. */
    public long countWithPromo() {
        return database.values().stream()
                .filter(sub -> sub.getAppliedPromo() != null)
                .count();
    }

    /** Доп.: самая дорогая подписка. */
    public Subscription findMostExpensive() throws SubscriptionNotFoundException {
        return database.values().stream()
                .max(Comparator.comparingDouble(Subscription::calculateBillingPrice))
                .orElseThrow(() -> new SubscriptionNotFoundException("База подписок пуста"));
    }

    /** Вывод реестра через forEach + лямбду. */
    public void printRegistry() {
        System.out.println("Реестр подписок (" + database.size() + " шт.):");
        database.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> System.out.printf("  %-35s -> %-30s %-9s услуг: %d, промо: %-8s цена: %10.2f руб.%n",
                        e.getKey(), e.getValue().getOwnerName(), e.getValue().getTariff(),
                        e.getValue().getBookings().size(),
                        e.getValue().getAppliedPromo() == null ? "-" : e.getValue().getAppliedPromo().getCode(),
                        e.getValue().calculateBillingPrice()));
    }

    public void printStats() {
        System.out.println("=================================");
        System.out.println("      ИТОГОВАЯ СТАТИСТИКА");
        System.out.println("=================================");
        System.out.printf("Всего оплаченных заказов: %d%n", paidOrdersCount);
        System.out.printf("Фактическая выручка:      %.2f руб.%n", paidRevenue);
        System.out.println("=================================");
    }
}
