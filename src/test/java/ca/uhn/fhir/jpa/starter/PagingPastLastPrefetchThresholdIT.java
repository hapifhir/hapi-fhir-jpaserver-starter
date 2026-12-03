package ca.uhn.fhir.jpa.starter;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Patient;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.jpa.searchparam.config.NicknameServiceConfig;

/**
 * Paging into the unbounded ({@code -1}) prefetch pass used to overflow the SQL limit when max_page_size was unset.
 */
@ActiveProfiles("test")
@SpringBootTest(
		webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		classes = {Application.class, NicknameServiceConfig.class},
		properties = {
			"spring.datasource.url=jdbc:h2:mem:paging_prefetch",
			"spring.ai.mcp.server.enabled=false",
			"hapi.fhir.fhir_version=r4",
			"hapi.fhir.search_prefetch_thresholds=3,5,-1"
		})
class PagingPastLastPrefetchThresholdIT {

	@LocalServerPort
	private int port;

	@Test
	void pagesThroughEveryResult() {
		var ctx = FhirContext.forR4Cached();

		var client = ctx.newRestfulGenericClient("http://localhost:" + port + "/fhir/");

		for (int i = 0; i < 10; i++) {
			client.create().resource(new Patient()).execute();
		}

		Bundle page = client.search()
				.forResource(Patient.class)
				.count(2)
				.returnBundle(Bundle.class)
				.execute();

		int found = page.getEntry().size();

		while (page.getLink(Bundle.LINK_NEXT) != null) {
			page = client.loadPage().next(page).execute();

			found += page.getEntry().size();
		}

		assertEquals(10, found);
	}

}