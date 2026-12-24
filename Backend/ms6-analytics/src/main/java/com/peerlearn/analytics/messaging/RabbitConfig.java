package com.peerlearn.analytics.messaging;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "analytics.messaging.enabled", havingValue = "true")
public class RabbitConfig {

    public static final String EXCHANGE_NAME = "peerlearn.events";
    public static final String QUEUE_SESSION_EVENTS = "analytics.session-events";
    public static final String QUEUE_QUIZ_SUBMITTED = "analytics.quiz-submitted";
    public static final String QUEUE_POST_CREATED = "analytics.post-created";

    public static final String RK_SESSION_COMPLETED = "SessionCompleted";
    public static final String RK_SESSION_RATED = "SessionRated";
    public static final String RK_QUIZ_SUBMITTED = "QuizSubmitted";
    public static final String RK_POST_CREATED = "PostCreated";

    @Bean
    public TopicExchange peerlearnEventsExchange() {
        return ExchangeBuilder.topicExchange(EXCHANGE_NAME).durable(true).build();
    }

    @Bean
    public Queue sessionEventsQueue() {
        return QueueBuilder.durable(QUEUE_SESSION_EVENTS).build();
    }

    @Bean
    public Queue quizSubmittedQueue() {
        return QueueBuilder.durable(QUEUE_QUIZ_SUBMITTED).build();
    }

    @Bean
    public Queue postCreatedQueue() {
        return QueueBuilder.durable(QUEUE_POST_CREATED).build();
    }

    @Bean
    public Binding bindSessionCompleted(Queue sessionEventsQueue, TopicExchange peerlearnEventsExchange) {
        return BindingBuilder.bind(sessionEventsQueue).to(peerlearnEventsExchange).with(RK_SESSION_COMPLETED);
    }

    @Bean
    public Binding bindSessionRated(Queue sessionEventsQueue, TopicExchange peerlearnEventsExchange) {
        return BindingBuilder.bind(sessionEventsQueue).to(peerlearnEventsExchange).with(RK_SESSION_RATED);
    }

    @Bean
    public Binding bindQuizSubmitted(Queue quizSubmittedQueue, TopicExchange peerlearnEventsExchange) {
        return BindingBuilder.bind(quizSubmittedQueue).to(peerlearnEventsExchange).with(RK_QUIZ_SUBMITTED);
    }

    @Bean
    public Binding bindPostCreated(Queue postCreatedQueue, TopicExchange peerlearnEventsExchange) {
        return BindingBuilder.bind(postCreatedQueue).to(peerlearnEventsExchange).with(RK_POST_CREATED);
    }

    @Bean
    public MessageConverter jackson2JsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
