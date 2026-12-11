package org.sky.service.exception;

import lombok.experimental.StandardException;

/** Проверяемое: на балансе не хватает средств для списания. */
@StandardException
public class InsufficientFundsException extends Exception {
}
