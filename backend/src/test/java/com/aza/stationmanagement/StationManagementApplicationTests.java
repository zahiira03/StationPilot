package com.aza.stationmanagement;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@Disabled("Requires an isolated integration database; must not validate against the developer database")
class StationManagementApplicationTests {

	@Test
	void contextLoads() {
	}

}
