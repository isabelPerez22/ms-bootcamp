package com.onclass.bootcamp.infrastructure.adapters.persistence.adapter;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.TechnicalException;
import com.onclass.bootcamp.domain.spi.TransaccionPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransaccionAdapter implements TransaccionPort {

    private final TransactionalOperator transactionalOperator;

    @Override
    public <T> Mono<T> ejecutar(Mono<T> operacion) {
        return transactionalOperator.transactional(operacion)
                .onErrorMap(TransactionException.class, TransaccionAdapter::aErrorInterno);
    }

    private static TechnicalException aErrorInterno(TransactionException error) {
        log.error("Falló la transacción", error);
        return new TechnicalException(TechnicalMessage.INTERNAL_ERROR);
    }
}
