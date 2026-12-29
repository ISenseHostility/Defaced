package skindeep.test;

import java.util.List;

/** Runs everything marked with {@link Test}, all at once, in a real world. */
public class ServerTests extends Script {
	private static final List<Object> TESTS = List.of(new FaceTests(), new WorkingFaceTests(), new MobFaceTests(), new BlankTests());

	public ServerTests() {
		super("tests");
	}

	@Override
	protected void script() {
		openFlatWorld();
		after(20, () -> onServer(level -> Bench.start(level, TESTS)));
		when("the tests to finish", 6000, Bench::allDone, () -> Bench.results().forEach((name, problem) ->
			check(problem == null, name + (problem == null ? "" : ": " + problem))));
		after(1, this::finish);
	}
}
