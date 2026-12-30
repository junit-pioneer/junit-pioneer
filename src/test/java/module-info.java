/**
 * JUnit Pioneer provides extensions for <a href="https://github.com/junit-team/junit5/">JUnit 5</a>
 * and its Jupiter API.
 *
 * <p>Pioneer does not limit itself to proven ideas with wide application but is purposely open to
 * experiments. It aims to spin off successful and cohesive portions into sibling projects or back
 * into the JUnit 5 code base.
 *
 * <p>The dependencies on Jupiter modules could be marked as <code>transitive</code> but that would
 * allow users who depend on this module to not `require` org.junit.*, which would be backwards.
 */
module org.junitpioneer {
	// see Javadoc for why these aren't transitive
	requires org.junit.jupiter.api;
	requires org.junit.jupiter.params;
	requires org.junit.platform.launcher;

	requires static tools.jackson.core;
	requires static tools.jackson.databind;

	exports org.junitpioneer.vintage;
	exports org.junitpioneer.jupiter;
	exports org.junitpioneer.jupiter.cartesian;
	exports org.junitpioneer.jupiter.params;
	exports org.junitpioneer.jupiter.json;
	exports org.junitpioneer.jupiter.converter;
	exports org.junitpioneer.jupiter.displaynamegenerator;
	exports org.junitpioneer.jupiter.random;

	opens org.junitpioneer.vintage to org.junit.platform.commons;
	opens org.junitpioneer.jupiter to org.junit.platform.commons, nl.jqno.equalsverifier;
	opens org.junitpioneer.jupiter.cartesian to org.junit.platform.commons;
	opens org.junitpioneer.jupiter.issue to org.junit.platform.commons;
	opens org.junitpioneer.jupiter.params to org.junit.platform.commons;
	opens org.junitpioneer.jupiter.resource to org.junit.platform.commons;
	opens org.junitpioneer.jupiter.json to org.junit.platform.commons, tools.jackson.databind;
	opens org.junitpioneer.jupiter.converter to org.junit.platform.commons;
	opens org.junitpioneer.jupiter.displaynamegenerator to org.junit.platform.commons;
	opens org.junitpioneer.jupiter.random to org.junit.platform.commons;

	provides org.junit.platform.launcher.TestExecutionListener
			with org.junitpioneer.jupiter.issue.IssueExtensionExecutionListener;
	provides org.junitpioneer.jupiter.IssueProcessor
			with org.junitpioneer.jupiter.issue.StoringIssueProcessor;
	uses org.junitpioneer.jupiter.IssueProcessor;

	provides org.junitpioneer.jupiter.json.ObjectMapperProvider
			with org.junitpioneer.jupiter.json.DefaultObjectMapperProvider,
					org.junitpioneer.jupiter.json.ObjectMapperProviderTests.DummyObjectMapperProvider,
					org.junitpioneer.jupiter.json.ObjectMapperProviderTests.ThrowingObjectMapperProvider;
	uses org.junitpioneer.jupiter.json.ObjectMapperProvider;

	requires org.junit.platform.testkit;
	requires org.mockito;
	requires org.assertj.core;
	requires nl.jqno.equalsverifier;
	requires com.google.common.jimfs;

	// via org.assertj.core
	requires java.instrument;
	requires jdk.unsupported;
	// via org.mockito
	requires jdk.attach;
	// via nl.jqno.equalsverifier
	requires java.sql;
	requires java.net.http;

	opens org.junitpioneer.internal to org.junit.platform.commons;
	opens org.junitpioneer.testkit to org.junit.platform.commons;
	opens org.junitpioneer.testkit.assertion to org.junit.platform.commons;

	requires jakarta.validation;

	uses org.junitpioneer.jupiter.random.RandomParameterProvider;
	provides org.junitpioneer.jupiter.random.RandomParameterProvider
		with org.junitpioneer.jupiter.random.RandomIntegerParameterProvider,
			org.junitpioneer.jupiter.random.RandomBooleanParameterProvider,
			org.junitpioneer.jupiter.random.RandomDoubleParameterProvider,
			org.junitpioneer.jupiter.random.RandomLongParameterProvider,
			org.junitpioneer.jupiter.random.RandomCharacterParameterProvider,
			org.junitpioneer.jupiter.random.RandomByteParameterProvider,
			org.junitpioneer.jupiter.random.RandomShortParameterProvider,
			org.junitpioneer.jupiter.random.RandomStringParameterProvider,
			org.junitpioneer.jupiter.random.RandomBigDecimalParameterProvider,
			org.junitpioneer.jupiter.random.RandomBigIntegerParameterProvider,
			org.junitpioneer.jupiter.random.RandomFloatParameterProvider,
			org.junitpioneer.jupiter.random.RandomEnumParameterProvider;

}
