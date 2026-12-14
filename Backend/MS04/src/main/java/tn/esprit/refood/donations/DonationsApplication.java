package tn.esprit.refood.donations;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class DonationsApplication {

    public static void main(String[] args) {
        SpringApplication.run(DonationsApplication.class, args);
    }

}
