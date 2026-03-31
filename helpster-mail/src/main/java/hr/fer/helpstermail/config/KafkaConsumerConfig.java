package hr.fer.helpstermail.config;

import hr.fer.helpstermail.model.MailDTO;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.KafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaConsumerConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    public Map<String, Object> consumerConfig() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JacksonJsonDeserializer.class);
        props.put(JacksonJsonDeserializer.TRUSTED_PACKAGES, "hr.fer.helpstermail.model");
        props.put(JacksonJsonDeserializer.VALUE_DEFAULT_TYPE, MailDTO.class);
        props.put(JacksonJsonDeserializer.TYPE_MAPPINGS, "mailDto:hr.fer.helpstermail.model.MailDTO");
        return props;
    }

    @Bean
    public ConsumerFactory<String, MailDTO> consumerFactory() {
        return new DefaultKafkaConsumerFactory<>(consumerConfig());
    }

    @Bean
    public KafkaListenerContainerFactory<ConcurrentMessageListenerContainer<String, MailDTO>> kafkaListenerContainerFactory(ConsumerFactory<String, MailDTO> consumerFactory){
        ConcurrentKafkaListenerContainerFactory<String, MailDTO> emailListenerContainerFactory = new ConcurrentKafkaListenerContainerFactory<>();
        emailListenerContainerFactory.setConsumerFactory(consumerFactory);
        return emailListenerContainerFactory;
    }

}
