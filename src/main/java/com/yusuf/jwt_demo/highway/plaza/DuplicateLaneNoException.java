package com.yusuf.jwt_demo.highway.plaza;

// Aynı gişede aynı numarayla ikinci şerit istenince fırlatılır. ApiExceptionHandler 409'a çevirecek.
public class DuplicateLaneNoException extends RuntimeException {

    public DuplicateLaneNoException() {
        super("Bu numara bu gişede başka bir şeritte kullanılıyor");
    }
}