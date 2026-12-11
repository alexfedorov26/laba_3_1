package org.sky.service.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;

/** Запись в списке услуг подписки: какой инструктор и на сколько часов нанят. */
@Getter
@ToString
@RequiredArgsConstructor
public class InstructorBooking {
    private final Instructor instructor;
    private final int hours;

    public double getCost() {
        return instructor.getHourlyRate() * hours;
    }
}
