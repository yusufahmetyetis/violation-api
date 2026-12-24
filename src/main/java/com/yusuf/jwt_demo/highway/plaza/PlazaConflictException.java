package com.yusuf.jwt_demo.highway.plaza;

// İstek düzgün ama mevcut durumla çelişiyor (ör. otoyol pasif). 4. adımda 409'a çevrilecek.
public class PlazaConflictException extends RuntimeException {

    public PlazaConflictException(String message) {
        super(message);
    }
}