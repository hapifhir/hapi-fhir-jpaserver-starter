package ca.uhn.fhir.jpa.starter.validation;

import ca.uhn.fhir.jpa.api.dao.DaoRegistry;
import ca.uhn.fhir.jpa.starter.Application;
import ca.uhn.fhir.jpa.starter.common.validation.IRepositoryValidationInterceptorFactory;
import ca.uhn.fhir.rest.api.server.SystemRequestDetails;
import com.google.common.collect.Multimap;
import org.hl7.fhir.r4.model.StructureDefinition;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(
		webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		classes = Application.class,
		properties = {
			"spring.datasource.url=jdbc:h2:mem:dbr4-validation-page-size",
			"spring.ai.mcp.server.enabled=false",
			"management.health.elasticsearch.enabled=false",
			"hapi.fhir.fhir_version=r4",
			"hapi.fhir.enable_repository_validating_interceptor=true",
			"hapi.fhir.default_page_size=2",
			"hapi.fhir.max_page_size=2"
		})
class RepositoryValidationMaxPageSizeIT {

	@Autowired
	private DaoRegistry myDaoRegistry;

	@Autowired
	private IRepositoryValidationInterceptorFactory myFactory;

	@Test
	void coversAllStoredStructureDefinitionsBeyondMaxPageSize() {
		List<String> types = List.of("Patient", "Observation", "Condition", "Encounter", "Procedure");
		for (String type : types) {
			StructureDefinition sd = new StructureDefinition();
			sd.setUrl("http://example.org/StructureDefinition/" + type);
			sd.setKind(StructureDefinition.StructureDefinitionKind.RESOURCE);
			sd.setType(type);
			myDaoRegistry.getResourceDao(StructureDefinition.class).create(sd, new SystemRequestDetails());
		}

		Object interceptor = myFactory.buildUsingStoredStructureDefinitions();

		Multimap<?, ?> rules = (Multimap<?, ?>) ReflectionTestUtils.getField(interceptor, "myRules");
		assertEquals(Set.copyOf(types), rules.keySet());
	}
}
