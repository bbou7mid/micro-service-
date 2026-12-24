package com.peerlearn.forum.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "app.integration.mode", havingValue = "integrated")
public class RabbitConfig {

    public static final String EXCHANGE = "peerlearn.events";
    public static final String RK_POST_CREATED = "PostCreated";
    public static final String QUEUE_COURSE_CREATED = "forum.course-created";

    @Bean
    public TopicExchange peerlearnExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue courseCreatedQueue() {
        return QueueBuilder.durable(QUEUE_COURSE_CREATED).build();
    }

    /** Declaree aussi ici pour ne perdre aucun evenement si MS6 demarre apres MS7. */
    @Bean
    public Queue postCreatedQueue() {
        return QueueBuilder.durable("analytics.post-created").build();
    }

    @Bean
    public Binding courseCreatedBinding(Queue courseCreatedQueue, TopicExchange peerlearnExchange) {
        return BindingBuilder.bind(courseCreatedQueue).to(peerlearnExchange).with("CourseCreated");
    }

    @Bean
    public Binding postCreatedBinding(Queue postCreatedQueue, TopicExchange peerlearnExchange) {
        return BindingBuilder.bind(postCreatedQueue).to(peerlearnExchange).with(RK_POST_CREATED);
    }

    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        // le type vient du listener, pas de l'en-tete __TypeId__ de MS3
        converter.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        return converter;
    }
}
