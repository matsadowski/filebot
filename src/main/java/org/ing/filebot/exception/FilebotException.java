package org.ing.filebot.exception;

public class FilebotException extends RuntimeException {

    public FilebotException(String message) {
        super(message);
    }

    public FilebotException(String message, Throwable cause) {
        super(message, cause);
    }
}
