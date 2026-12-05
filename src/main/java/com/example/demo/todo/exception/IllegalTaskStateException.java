package com.example.demo.todo.exception;

public class IllegalTaskStateException extends RuntimeException {

    public IllegalTaskStateException(String message) {
        super(message);
    }
}
