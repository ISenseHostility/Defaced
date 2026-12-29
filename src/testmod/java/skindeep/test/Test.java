package skindeep.test;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/** A test for {@link Bench} to run. */
@Retention(RetentionPolicy.RUNTIME)
public @interface Test {
	/** How long it may take before it counts as failed. */
	int ticks() default 100;
}
