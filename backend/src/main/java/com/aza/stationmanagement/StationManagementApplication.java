package com.aza.stationmanagement;

import com.aza.stationmanagement.config.CloudinaryProperties;
import com.aza.stationmanagement.config.RsaKeysConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.config.annotation.authentication.configuration.EnableGlobalAuthentication;

@org.springframework.scheduling.annotation.EnableScheduling
@SpringBootApplication
@EnableConfigurationProperties({
        RsaKeysConfig.class,
        CloudinaryProperties.class
})
public class StationManagementApplication {

	public static void main(String[] args) {
		SpringApplication.run(StationManagementApplication.class, args);
	}

}
