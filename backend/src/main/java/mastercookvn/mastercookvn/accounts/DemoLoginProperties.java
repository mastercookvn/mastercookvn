package mastercookvn.mastercookvn.accounts;

import java.util.Map;
import java.util.UUID;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.demo")
public record DemoLoginProperties(Map<Role, UUID> accounts) {
	public DemoLoginProperties {
		accounts = accounts == null ? Map.of() : Map.copyOf(accounts);
	}
}
