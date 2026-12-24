package tn.esprit.peerlearn.ms3courseresource;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableFeignClients
@EnableDiscoveryClient
public class Ms3CourseResourceApplication {

    public static void main(String[] args) {

        SpringApplication.run(
                Ms3CourseResourceApplication.class, args
        );
    }
}
