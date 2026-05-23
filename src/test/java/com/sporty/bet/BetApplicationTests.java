package com.sporty.bet;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
class BetApplicationTests {

	@Test
	void contextLoads() {
	}

}
