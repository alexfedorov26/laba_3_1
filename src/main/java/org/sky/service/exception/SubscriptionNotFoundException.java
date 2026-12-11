package org.sky.service.exception;

import lombok.experimental.StandardException;

/** Проверяемое: подписка не найдена в базе. */
@StandardException
public class SubscriptionNotFoundException extends Exception {
}
