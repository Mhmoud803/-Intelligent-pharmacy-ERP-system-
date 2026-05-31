package com.erp.inventory.config;

import com.erp.inventory.entity.StockRequest;
import com.erp.inventory.enums.RequestEvent;
import com.erp.inventory.enums.RequestState;
import com.erp.inventory.repository.StockRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.statemachine.StateMachine;
import org.springframework.statemachine.state.State;
import org.springframework.statemachine.support.StateMachineInterceptorAdapter;
import org.springframework.statemachine.transition.Transition;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class StockRequestStateInterceptor extends StateMachineInterceptorAdapter<RequestState, RequestEvent> {

    public static final String STOCK_REQUEST_ID_HEADER = "stock_request_id";
    
    private final StockRequestRepository stockRequestRepository;

    @Override
    public void preStateChange(State<RequestState, RequestEvent> state, 
                               Message<RequestEvent> message, 
                               Transition<RequestState, RequestEvent> transition, 
                               StateMachine<RequestState, RequestEvent> stateMachine, 
                               StateMachine<RequestState, RequestEvent> rootStateMachine) {

        Optional.ofNullable(message)
                .map(msg -> msg.getHeaders().getOrDefault(STOCK_REQUEST_ID_HEADER, ""))
                .map(Object::toString)
                .filter(id -> !id.isEmpty())
                .map(UUID::fromString)
                .flatMap(stockRequestRepository::findById)
                .ifPresent(stockRequest -> {
                    stockRequest.setCurrentState(state.getId());
                    stockRequestRepository.save(stockRequest);
                });
    }
}
