package hr.fer.helpster.models;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class AuthUser {
        private Long id;
        private String keycloakId;
        private String name;
}


