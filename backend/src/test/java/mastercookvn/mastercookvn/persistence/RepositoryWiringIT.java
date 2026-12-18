package mastercookvn.mastercookvn.persistence;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.Customer;
import mastercookvn.mastercookvn.accounts.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("integration-test")
@Transactional
class RepositoryWiringIT {
	@Autowired
	private ApplicationContext context;

	@Autowired
	private CustomerRepository customers;

	@Autowired
	private EntityManager entityManager;

	@Test
	void allEntryPointRepositoriesAreBackedByJpa() {
		var repositories = context.getBeansOfType(EntityRepository.class);
		assertThat(repositories).hasSize(35).containsKeys("mealDishRepository", "mealServiceRepository",
				"mealPriceRepository");
		UUID missingId = UUID.randomUUID();
		for (EntityRepository<?> repository : repositories.values()) {
			assertThat(repository.findById(missingId)).isEmpty();
		}
	}


	@Test
	void repositorySavesAndReloadsThroughTheExistingMapping() {
		Customer customer = new Customer();
		customer.setName("Khách hàng kiểm thử");
		customer.setPhone("09%08d".formatted(ThreadLocalRandom.current().nextInt(100_000_000)));
		customer = customers.save(customer);
		entityManager.flush();
		entityManager.clear();
		Customer loaded = customers.findById(customer.getId()).orElseThrow();
		assertThat(loaded.getName()).isEqualTo("Khách hàng kiểm thử");
		assertThat(loaded.getPhone()).isEqualTo(customer.getPhone());
	}
}
