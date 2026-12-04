package com.yusuf.jwt_demo.highway;

// Veritabanında yazı olarak tutulur ('CLOSED'). V5'teki CHECK kuralıyla AYNI değerler olmalı.
public enum TollType {
    CLOSED,       // kapalı sistem: ücret giriş ve çıkış gişesine göre hesaplanır
    FIXED_POINT   // sabit nokta: köprü gibi tek noktada tek ücret
}