package com.nadirhadd.payment_gateway_cip;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class PaymentGatewayCipApplicationTests {

	@Test
	void contextLoads() {
	}

}
