package com.nadirhadd.payment_gateway_cip;

import org.springframework.boot.SpringApplication;

public class TestPaymentGatewayCipApplication {

	public static void main(String[] args) {
		SpringApplication.from(PaymentGatewayCipApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
