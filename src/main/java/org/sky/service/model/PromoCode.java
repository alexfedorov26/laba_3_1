package org.sky.service.model;

import lombok.Getter;
import lombok.ToString;
import org.sky.service.exception.InvalidPromoCodeException;

import java.time.LocalDate;
import java.util.regex.Pattern;

/** Промокод: процент скидки на итоговую стоимость ски-пасса и срок действия. */
@Getter
@ToString
public class PromoCode {
    // Латинские буквы в верхнем регистре и цифры, от 3 до 20 символов
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9]{3,20}$");

    private final String code;
    private final double discountPercent;
    private final LocalDate validUntil;

    public PromoCode(String code, double discountPercent, LocalDate validUntil) {
        if (code == null || !CODE_PATTERN.matcher(code).matches()) {
            throw new InvalidPromoCodeException("Некорректный промокод: \"" + code
                    + "\" (допустимы A-Z и 0-9, от 3 до 20 символов)");
        }
        if (discountPercent <= 0 || discountPercent > 90) {
            throw new InvalidPromoCodeException("Скидка должна быть больше 0% и не больше 90%: " + discountPercent);
        }
        if (validUntil == null) {
            throw new InvalidPromoCodeException("Дата окончания действия промокода не указана");
        }
        this.code = code;
        this.discountPercent = discountPercent;
        this.validUntil = validUntil;
    }

    public boolean isExpired() {
        return validUntil.isBefore(LocalDate.now());
    }

    /** Применяет скидку к сумме. */
    public double apply(double amount) {
        return amount * (1 - discountPercent / 100.0);
    }
}
