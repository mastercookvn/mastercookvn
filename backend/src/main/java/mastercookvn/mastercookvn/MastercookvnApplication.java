package mastercookvn.mastercookvn;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MastercookvnApplication {

	public static void main(String[] args) {
		var context = SpringApplication.run(MastercookvnApplication.class, args);
		if (context.getEnvironment().acceptsProfiles(org.springframework.core.env.Profiles.of("bootstrap-admin"))) {
			context.close();
		}
	}

}
