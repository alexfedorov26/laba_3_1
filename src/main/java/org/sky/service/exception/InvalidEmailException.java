package org.sky.service.exception;

import lombok.experimental.StandardException;

/** Непроверяемое: email не прошёл валидацию. */
@StandardException
public class InvalidEmailException extends RuntimeException {
}
