package mastercookvn.mastercookvn.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import jakarta.servlet.http.HttpServletRequest;
import org.springdoc.core.properties.SwaggerUiConfigProperties;
import org.springdoc.core.properties.SwaggerUiOAuthProperties;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springdoc.webmvc.ui.SwaggerIndexPageTransformer;
import org.springdoc.webmvc.ui.SwaggerWelcomeCommon;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.resource.ResourceTransformerChain;
import org.springframework.web.servlet.resource.TransformedResource;

@Component
@Profile("api")
public class DemoSwaggerIndexTransformer extends SwaggerIndexPageTransformer {
	public DemoSwaggerIndexTransformer(SwaggerUiConfigProperties config, SwaggerUiOAuthProperties oauth,
			SwaggerWelcomeCommon welcome, ObjectMapperProvider mapper) {
		super(config, oauth, welcome, mapper);
	}


	@Override
	public Resource transform(HttpServletRequest request, Resource resource, ResourceTransformerChain chain)
			throws IOException {
		Resource transformed = super.transform(request, resource, chain);
		if (!"index.html".equals(resource.getFilename())) {
			return transformed;
		}
		String html;
		try (var input = transformed.getInputStream()) {
			html = new String(input.readAllBytes(), StandardCharsets.UTF_8);
		}
		html = html.replace("</head>", "<link rel=\"stylesheet\" href=\"../swagger-demo.css\">\n</head>")
				.replace("</body>", "<script defer src=\"../swagger-demo.js\"></script>\n</body>");
		return new TransformedResource(transformed, html.getBytes(StandardCharsets.UTF_8));
	}
}
