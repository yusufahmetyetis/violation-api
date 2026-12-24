package com.yusuf.jwt_demo.highway.plaza;

// Aynı otoyolda aynı kodla ikinci gişe istenince fırlatılır. 4. adımda 409'a çevrilecek.
public class DuplicatePlazaCodeException extends RuntimeException {

    public DuplicatePlazaCodeException() {
        super("Bu kod bu otoyolda başka bir gişede kullanılıyor");
    }
}