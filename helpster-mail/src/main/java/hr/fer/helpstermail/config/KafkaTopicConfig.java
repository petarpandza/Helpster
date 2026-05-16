package hr.fer.helpstermail.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic emailsTopic() {
        return TopicBuilder.name("emails").build();
    }

    @Bean
    public NewTopic emailsDltTopic() {
        return TopicBuilder.name("emails.DLT").build();
    }

}
