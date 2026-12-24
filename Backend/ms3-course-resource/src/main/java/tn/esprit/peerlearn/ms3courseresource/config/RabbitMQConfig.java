package tn.esprit.peerlearn.ms3courseresource.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@Configuration
@ConditionalOnProperty(
        name = "peerlearn.rabbitmq.enabled",
        havingValue = "true"
)
public class RabbitMQConfig {

    public static final String EXCHANGE = "peerlearn.events";

    public static final String ROUTING_KEY = "CourseCreated";

    @Bean
    public TopicExchange peerlearnExchange() {

        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {

        return new JacksonJsonMessageConverter();
    }
}
