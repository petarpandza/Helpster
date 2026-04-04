package hr.fer.helpstermail.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MailDTO {
    String senderAddress;
    List<String> receiverAddresses;
    List<String> ccAddresses;
    List<String> bccAddresses;
    String subject;
    String body;
}
