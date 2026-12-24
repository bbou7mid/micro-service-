package esprit.peerlearn.tutoring_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class TutoringServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(TutoringServiceApplication.class, args);
	}

}
