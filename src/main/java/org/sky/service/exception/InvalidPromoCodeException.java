package org.sky.service.exception;

import lombok.experimental.StandardException;

/** Непроверяемое: некорректные данные промокода. */
@StandardException
public class InvalidPromoCodeException extends RuntimeException {
}
