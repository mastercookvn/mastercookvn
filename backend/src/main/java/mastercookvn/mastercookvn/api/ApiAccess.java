package mastercookvn.mastercookvn.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import mastercookvn.mastercookvn.api.ApiTypes.Role;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ApiAccess {
	Role[] value() default {};


	String rules();


	boolean owner() default false;
}
