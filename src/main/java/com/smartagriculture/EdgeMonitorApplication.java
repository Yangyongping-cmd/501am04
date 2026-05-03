package com.smartagriculture;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class EdgeMonitorApplication {

    public static void main(String[] args) {
        SpringApplication.run(EdgeMonitorApplication.class, args);
        System.out.println("========================================");
        System.out.println("  基于边缘计算的智慧农业病虫害监测系统");
        System.out.println("  Edge Computing Pest Monitor System");
        System.out.println("========================================");
        System.out.println("  系统已成功启动!");
        System.out.println("  访问地址: http://localhost:8080");
        System.out.println("  H2控制台: http://localhost:8080/h2-console");
        System.out.println("========================================");
    }
}
