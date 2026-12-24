package com.peerlearn.profile.messaging;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Topologie RabbitMQ de MS2 : exchange topic peerlearn.events + 2 queues dediees. */
@Configuration
@ConditionalOnProperty(name = "profile.messaging.enabled", havingValue = "true")
public class RabbitConfig {

    public static final String EXCHANGE_NAME = "peerlearn.events";

    public static final String QUEUE_ACCOUNT_REGISTERED = "profile.account-registered";
    public static final String QUEUE_SESSION_RATED = "profile.session-rated";

    public static final String RK_ACCOUNT_REGISTERED = "AccountRegistered";
    public static final String RK_SESSION_RATED = "SessionRated";

    @Bean
    public TopicExchange peerlearnEventsExchange() {
        return ExchangeBuilder.topicExchange(EXCHANGE_NAME).durable(true).build();
    }

    @Bean
    public Queue accountRegisteredQueue() {
        return QueueBuilder.durable(QUEUE_ACCOUNT_REGISTERED).build();
    }

    @Bean
    public Queue sessionRatedQueue() {
        return QueueBuilder.durable(QUEUE_SESSION_RATED).build();
    }

    @Bean
    public Binding accountRegisteredBinding(Queue accountRegisteredQueue, TopicExchange peerlearnEventsExchange) {
        return BindingBuilder.bind(accountRegisteredQueue).to(peerlearnEventsExchange).with(RK_ACCOUNT_REGISTERED);
    }

    @Bean
    public Binding sessionRatedBinding(Queue sessionRatedQueue, TopicExchange peerlearnEventsExchange) {
        return BindingBuilder.bind(sessionRatedQueue).to(peerlearnEventsExchange).with(RK_SESSION_RATED);
    }

    /**
     * Convertisseur JSON. Le type cible est deduit du parametre de la methode @RabbitListener
     * (et non de l'en-tete __TypeId__) : les services de packages differents communiquent donc sans souci.
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        DefaultJackson2JavaTypeMapper mapper = new DefaultJackson2JavaTypeMapper();
        mapper.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        mapper.setTrustedPackages("*");
        converter.setJavaTypeMapper(mapper);
        return converter;
    }
}
