package com.fintech.onboarding;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/** Las pruebas no llaman a Gestopago: se desactiva la sincronización del catálogo al iniciar. */
@SpringBootTest(properties = {
		"gestopago.catalogo.sincronizar-al-iniciar=false",
		"gestopago.cache-dir=./target/gestopago-cache-test"
})
class OnboardingApplicationTests {

	@Test
	void contextLoads() {
	}

}
