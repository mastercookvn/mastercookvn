package mastercookvn.mastercookvn;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Profiles;

@SpringBootApplication
public class MastercookvnApplication {

	public static void main(String[] args) {
		var seedCommand = new AtomicBoolean(Arrays
				.stream(System.getProperty("spring.profiles.active",
						System.getenv().getOrDefault("SPRING_PROFILES_ACTIVE", "")).split(","))
				.map(String::strip).anyMatch("seed-catalog"::equals));
		if (seedCommand.get() && args.length != 0) {
			throw new IllegalStateException("seed-catalog không chấp nhận tham số dòng lệnh.");
		}
		var application = new SpringApplication(MastercookvnApplication.class);
		application.addListeners((ApplicationListener<ApplicationEnvironmentPreparedEvent>) event -> seedCommand
				.set(event.getEnvironment().acceptsProfiles(Profiles.of("seed-catalog"))));
		try {
			var context = application.run(args);
			if (context.getEnvironment().acceptsProfiles(Profiles.of("bootstrap-admin", "seed-catalog"))) {
				context.close();
			}
		} catch (RuntimeException exception) {
			if (seedCommand.get()) {
				throw new IllegalStateException("Lệnh seed-catalog thất bại; chưa xác nhận áp dụng dữ liệu.");
			}
			throw exception;
		}
	}

}
