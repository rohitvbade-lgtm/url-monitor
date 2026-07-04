package com.mts.urlmonitor.exception;

public class DuplicateActiveUrlException extends RuntimeException {

    public DuplicateActiveUrlException(String url) {
        super("URL is already being monitored: " + url);
    }
}
