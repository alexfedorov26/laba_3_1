package org.sky.service.model;

import lombok.Getter;
import lombok.ToString;
import org.sky.service.exception.InvalidInstructorException;

import java.time.LocalDate;
import java.util.regex.Pattern;

/** Дополнительная услуга (опция): инструктор с почасовой ставкой и сроком договора. */
@Getter
@ToString
public class Instructor {
    private static final double MAX_HOURLY_RATE = 10_000.0;
    // Буквы (любого алфавита) и дефис, слова разделены одним пробелом
    private static final Pattern NAME_PATTERN = Pattern.compile("^[\\p{L}-]+( [\\p{L}-]+)*$");

    private final String name;
    private final double hourlyRate;
    private final LocalDate contractEnd;

    // Конструктор оставлен вручную, т.к. содержит валидацию входных данных
    public Instructor(String name, double hourlyRate, LocalDate contractEnd) {
        if (name == null || !NAME_PATTERN.matcher(name.trim()).matches()) {
            throw new InvalidInstructorException("Некорректное имя инструктора: \"" + name
                    + "\" (допустимы только буквы, дефис и одиночные пробелы)");
        }
        if (hourlyRate <= 0 || hourlyRate > MAX_HOURLY_RATE) {
            throw new InvalidInstructorException("Ставка должна быть больше 0 и не больше "
                    + MAX_HOURLY_RATE + ": " + hourlyRate);
        }
        if (contractEnd == null) {
            throw new InvalidInstructorException("Дата окончания договора не указана");
        }
        this.name = name.trim();
        this.hourlyRate = hourlyRate;
        this.contractEnd = contractEnd;
    }

    public boolean isContractExpired() {
        return contractEnd.isBefore(LocalDate.now());
    }
}
