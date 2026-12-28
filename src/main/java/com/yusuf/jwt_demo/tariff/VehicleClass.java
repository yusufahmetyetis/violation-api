package com.yusuf.jwt_demo.tariff;

// KGM araç sınıfları. DB'de yazı olarak tutulur ('CLASS_1'). V9'daki CHECK kuralıyla aynı değerler olmalı.
public enum VehicleClass {
    CLASS_1,   // 2 akslı, aks arası 3,20 m'den kısa (otomobil)
    CLASS_2,   // 2 akslı, aks arası 3,20 m ve üstü
    CLASS_3,   // 3 akslı
    CLASS_4,   // 4 ve 5 akslı
    CLASS_5,   // 6 ve daha fazla akslı
    CLASS_6    // motosiklet
}
