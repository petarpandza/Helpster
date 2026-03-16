package hr.fer.helpster.service;

public class UserAlreadyExistsException extends RuntimeException {
    private final boolean emailTaken;
    private final boolean usernameTaken;

    public UserAlreadyExistsException(boolean emailTaken, boolean usernameTaken) {
        super("User already exists");
        this.emailTaken = emailTaken;
        this.usernameTaken = usernameTaken;
    }

    public boolean isEmailTaken() {
        return emailTaken;
    }

    public boolean isUsernameTaken() {
        return usernameTaken;
    }
}
