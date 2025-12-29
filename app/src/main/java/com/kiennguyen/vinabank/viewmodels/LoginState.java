package com.kiennguyen.vinabank.viewmodels;

public abstract class LoginState {
    public static final LoginState IDLE = new Idle();
    public static final LoginState LOADING = new Loading();
    public static final LoginState SUCCESS = new Success();
    public static final LoginState RESET_EMAIL_SENT = new ResetEmailSent();

    public static LoginState error(String message) {
        return new Error(message);
    }

    public static class Idle extends LoginState {}
    public static class Loading extends LoginState {}
    public static class Success extends LoginState {}
    public static class ResetEmailSent extends LoginState {}
    public static class Error extends LoginState {
        private String message;

        public Error(String message) {
            this.message = message;
        }

        public String getMessage() {
            return message;
        }
    }
}