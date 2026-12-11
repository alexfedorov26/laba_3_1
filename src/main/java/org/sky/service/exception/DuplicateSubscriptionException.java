package org.sky.service.exception;

import lombok.experimental.StandardException;

/** Проверяемое: пользователь с таким email уже зарегистрирован. */
@StandardException
public class DuplicateSubscriptionException extends Exception {
}
