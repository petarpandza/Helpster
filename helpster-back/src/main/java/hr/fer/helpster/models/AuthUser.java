package hr.fer.helpster.models;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
public class AuthUser {
        private String id;
        private String name;
        private List<String> roles;
}


