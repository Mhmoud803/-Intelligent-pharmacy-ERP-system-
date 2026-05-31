package com.erp.inventory.service;

import com.erp.inventory.config.StockRequestStateInterceptor;
import com.erp.inventory.entity.StockRequest;
import com.erp.inventory.enums.RequestEvent;
import com.erp.inventory.enums.RequestState;
import com.erp.inventory.repository.StockRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.statemachine.StateMachine;
import org.springframework.statemachine.config.StateMachineFactory;
import org.springframework.statemachine.support.DefaultStateMachineContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StockRequestService {

    private final StockRequestRepository stockRequestRepository;
    private final StateMachineFactory<RequestState, RequestEvent> stateMachineFactory;
    private final StockRequestStateInterceptor stateInterceptor;

    @Transactional
    public void sendEvent(UUID stockRequestId, RequestEvent event) {
        StockRequest stockRequest = stockRequestRepository.findById(stockRequestId)
                .orElseThrow(() -> new IllegalArgumentException("Stock Request not found"));

        StateMachine<RequestState, RequestEvent> sm = build(stockRequest);

        Message<RequestEvent> msg = MessageBuilder.withPayload(event)
                .setHeader(StockRequestStateInterceptor.STOCK_REQUEST_ID_HEADER, stockRequestId)
                .build();

        sm.sendEvent(msg);
    }

    private StateMachine<RequestState, RequestEvent> build(StockRequest stockRequest) {
        StateMachine<RequestState, RequestEvent> sm = stateMachineFactory.getStateMachine(stockRequest.getId().toString());

        sm.stop();

        sm.getStateMachineAccessor()
                .doWithAllRegions(sma -> {
                    sma.addStateMachineInterceptor(stateInterceptor);
                    sma.resetStateMachine(new DefaultStateMachineContext<>(stockRequest.getCurrentState(), null, null, null));
                });

        sm.start();

        return sm;
    }
}
