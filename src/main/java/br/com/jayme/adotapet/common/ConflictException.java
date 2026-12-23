package br.com.jayme.adotapet.common;

public abstract class ConflictException extends RuntimeException {
    public ConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
