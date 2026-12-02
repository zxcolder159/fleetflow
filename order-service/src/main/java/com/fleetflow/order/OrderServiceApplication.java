package com.fleetflow.order;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Точка входа сервиса управления заказами. */
@SpringBootApplication
public class OrderServiceApplication {

    /**
     * Запускает приложение и загружает конфигурацию Spring Boot.
     *
     * @param args аргументы командной строки приложения
     */
    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }
}
