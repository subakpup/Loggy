package com.c208.loggy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.profiles.active=test",
		"spring.profiles.include=",
		"JWT_SECRET=Y2xvdWRuYXRpdmVzcHJpbmdzZWN1cml0eWp3dHNlY3JldGtleWZvcmxvZ2d5YXBwbGljYXRpb24yMDI1",
		"jwt.secret=Y2xvdWRuYXRpdmVzcHJpbmdzZWN1cml0eWp3dHNlY3JldGtleWZvcmxvZ2d5YXBwbGljYXRpb24yMDI1",
		"jwt.access-token-expiration=1800000",
		"jwt.refresh-token-expiration=604800000",
		"spring.datasource.url=jdbc:h2:mem:testdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
		"spring.datasource.driverClassName=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
		"spring.jpa.hibernate.ddl-auto=none"
})
class LoggyApplicationTests {

	@Test
	void contextLoads() {
	}

}
