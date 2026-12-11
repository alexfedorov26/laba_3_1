package org.sky.service.exception;

import lombok.experimental.StandardException;

/** Проверяемое: у инструктора истёк срок договора. */
@StandardException
public class InstructorExpiredException extends Exception {
}
