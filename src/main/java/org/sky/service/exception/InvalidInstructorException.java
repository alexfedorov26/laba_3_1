package org.sky.service.exception;

import lombok.experimental.StandardException;

/** Непроверяемое: некорректные данные инструктора. */
@StandardException
public class InvalidInstructorException extends RuntimeException {
}
