package com.pragma.person.domain.exceptions;

import com.pragma.person.domain.enums.TechnicalMessage;

public class TechnicalException extends ProcessorException {
    public TechnicalException(Throwable cause, TechnicalMessage technicalMessage) {
        super(cause, technicalMessage);
    }
}
