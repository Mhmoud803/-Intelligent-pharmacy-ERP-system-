package com.erp.inventory.config;

import com.erp.inventory.enums.RequestEvent;
import com.erp.inventory.enums.RequestState;
import org.springframework.context.annotation.Configuration;
import org.springframework.statemachine.config.EnableStateMachineFactory;
import org.springframework.statemachine.config.EnumStateMachineConfigurerAdapter;
import org.springframework.statemachine.config.builders.StateMachineStateConfigurer;
import org.springframework.statemachine.config.builders.StateMachineTransitionConfigurer;

import java.util.EnumSet;

@Configuration
@EnableStateMachineFactory
public class StateMachineConfig extends EnumStateMachineConfigurerAdapter<RequestState, RequestEvent> {

    @Override
    public void configure(StateMachineStateConfigurer<RequestState, RequestEvent> states) throws Exception {
        states.withStates()
                .initial(RequestState.PENDING)
                .states(EnumSet.allOf(RequestState.class));
    }

    @Override
    public void configure(StateMachineTransitionConfigurer<RequestState, RequestEvent> transitions) throws Exception {
        transitions
                .withExternal()
                .source(RequestState.PENDING).target(RequestState.APPROVED).event(RequestEvent.APPROVE)
                .and()
                .withExternal()
                .source(RequestState.PENDING).target(RequestState.ESCALATED).event(RequestEvent.ESCALATE)
                .and()
                .withExternal()
                .source(RequestState.PENDING).target(RequestState.REJECTED).event(RequestEvent.REJECT)
                .and()
                .withExternal()
                .source(RequestState.APPROVED).target(RequestState.SHIPPED).event(RequestEvent.SHIP)
                .and()
                .withExternal()
                .source(RequestState.NEEDS_PURCHASE).target(RequestState.ORDERED).event(RequestEvent.ORDER)
                .and()
                .withExternal()
                .source(RequestState.ORDERED).target(RequestState.SHIPPED).event(RequestEvent.SHIP)
                .and()
                .withExternal()
                .source(RequestState.SHIPPED).target(RequestState.COMPLETED).event(RequestEvent.RECEIVE)
                .and()
                .withExternal()
                .source(RequestState.SHIPPED).target(RequestState.REJECTED).event(RequestEvent.REJECT)
                .and()
                .withExternal()
                .source(RequestState.ESCALATED).target(RequestState.NEEDS_PURCHASE).event(RequestEvent.MARK_PURCHASE);
    }
}
