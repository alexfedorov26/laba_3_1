package org.sky.service.exception;

import lombok.experimental.StandardException;

/** Непроверяемое: некорректные данные подписки (цена, имя, тариф, баланс, лицензии). */
@StandardException
public class InvalidSubscriptionException extends RuntimeException {
}
