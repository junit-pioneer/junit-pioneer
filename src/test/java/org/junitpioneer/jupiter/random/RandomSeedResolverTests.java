/*
 * Copyright 2026 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * http://www.eclipse.org/legal/epl-v20.html
 */

package org.junitpioneer.jupiter.random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junitpioneer.jupiter.random.Random.SEED_CONFIGURATION_PARAMETER;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.reporting.ReportEntry;
import org.junitpioneer.testkit.ExecutionResults;
import org.junitpioneer.testkit.PioneerTestKit;
import org.junitpioneer.testkit.assertion.PioneerAssert;

@DisplayName("The seed of random parameters")
class RandomSeedResolverTests {

	private static final String VALUE = "value";

	@Nested
	@DisplayName("when it is not set")
	class GeneratedSeedTests {

		@Test
		@DisplayName("should be different in each test run")
		void differsBetweenRuns() {
			assertThat(values(run(Unseeded.class))).isNotEqualTo(values(run(Unseeded.class)));
		}

		@Test
		@DisplayName("should be reported once per test and reproduce the values")
		void isReportedAndReproducesValues() {
			ExecutionResults results = run(Unseeded.class);

			List<String> seeds = entries(results, SEED_CONFIGURATION_PARAMETER);
			assertThat(seeds).hasSize(1);
			assertThat(values(run(Unseeded.class, seeds.get(0)))).isEqualTo(values(results));
		}

		@Test
		@DisplayName("should be added to the original exception if the test fails")
		void isAddedToException() {
			ExecutionResults results = run(Failing.class);

			String seed = entries(results, SEED_CONFIGURATION_PARAMETER).get(0);
			Throwable failure = singleThrowable(results, TestExecutionResult.Status.FAILED);
			assertThat(failure).isInstanceOf(IllegalStateException.class).hasMessage("original");
			assertThat(failure.getSuppressed()).hasSize(1);
			assertThat(failure.getSuppressed()[0])
					.hasMessageContaining("@Random.Seed(" + seed + "L)")
					.hasMessageContaining(SEED_CONFIGURATION_PARAMETER + "=" + seed);
		}

		@Test
		@DisplayName("should be added to the exception if a lifecycle method fails")
		void isAddedToLifecycleException() {
			Throwable failure = singleThrowable(run(FailingBeforeEach.class), TestExecutionResult.Status.FAILED);

			assertThat(failure.getSuppressed()).hasSize(1);
		}

		@Test
		@DisplayName("should be added to the exception if only the constructor has a random parameter")
		void isAddedForConstructorParameter() {
			ExecutionResults results = run(FailingWithConstructorParameter.class);

			assertThat(entries(results, SEED_CONFIGURATION_PARAMETER)).hasSize(1);
			assertThat(singleThrowable(results, TestExecutionResult.Status.FAILED).getSuppressed()).hasSize(1);
		}

		@Test
		@DisplayName("should be added to the exception if the constructor fails")
		void isAddedToConstructorException() {
			ExecutionResults results = run(FailingConstructor.class);

			assertThat(entries(results, SEED_CONFIGURATION_PARAMETER)).hasSize(1);
			Throwable failure = singleThrowable(results, TestExecutionResult.Status.FAILED);
			assertThat(failure).isInstanceOf(IllegalStateException.class).hasMessage("original");
			assertThat(failure.getSuppressed()).hasSize(1);
		}

		@Test
		@DisplayName("should not be added to the exception if the test is aborted")
		void isNotAddedToAbortedTest() {
			Throwable abortion = singleThrowable(run(Aborted.class), TestExecutionResult.Status.ABORTED);

			assertThat(abortion.getSuppressed()).isEmpty();
		}

	}

	@Nested
	@DisplayName("when it is set")
	class ConfiguredSeedTests {

		@Test
		@DisplayName("with the configuration parameter, should determine the values")
		void configurationParameter() {
			List<String> values = values(run(Unseeded.class, "42"));

			assertThat(values).isEqualTo(values(run(Unseeded.class, "42")));
			assertThat(values).isNotEqualTo(values(run(Unseeded.class, "43")));
		}

		@Test
		@DisplayName("with an invalid configuration parameter, should fail")
		void invalidConfigurationParameter() {
			PioneerAssert
					.assertThat(run(Unseeded.class, "not a number"))
					.hasSingleFailedTest()
					.withExceptionInstanceOf(ParameterResolutionException.class)
					.hasMessageContainingAll(SEED_CONFIGURATION_PARAMETER, "must be a whole number", "not a number");
		}

		@Test
		@DisplayName("on the class, should take precedence over the configuration parameter")
		void onClass() {
			assertThat(values(run(SeededClass.class, "42"))).isEqualTo(values(run(SeededClass.class, "43")));
		}

		@Test
		@DisplayName("on an enclosing class, should apply to nested classes")
		void onEnclosingClass() {
			assertThat(values(run(SeededEnclosingClass.class))).isEqualTo(values(run(SeededEnclosingClass.class)));
		}

		@Test
		@DisplayName("on the method, should take precedence over the class")
		void onMethod() {
			assertThat(values(run(SeededClassAndMethod.class))).containsExactly("42");
		}

		@Test
		@DisplayName("on the method, should not apply to constructor parameters")
		void onMethodWithConstructorParameter() {
			assertThat(values(run(SeededMethodWithConstructorParameter.class, "42")))
					.isNotEqualTo(values(run(SeededMethodWithConstructorParameter.class, "43")));
		}

		@Test
		@DisplayName("on the parameter, should take precedence and be used as is")
		void onParameter() {
			List<String> values = values(run(SeededParameters.class));

			assertThat(values).hasSize(2);
			assertThat(values.get(0)).isEqualTo(values.get(1));
			assertThat(values).isEqualTo(values(run(SeededParameters.class, "42")));
		}

		@Test
		@DisplayName("should not be reported")
		void isNotReported() {
			assertThat(entries(run(Unseeded.class, "42"), SEED_CONFIGURATION_PARAMETER)).isEmpty();
			assertThat(entries(run(SeededClass.class), SEED_CONFIGURATION_PARAMETER)).isEmpty();
			assertThat(entries(run(SeededParameters.class), SEED_CONFIGURATION_PARAMETER)).isEmpty();
			assertThat(singleThrowable(run(Failing.class, "42"), TestExecutionResult.Status.FAILED).getSuppressed())
					.isEmpty();
		}

	}

	@Nested
	@DisplayName("when it is derived from the base seed")
	class DerivedSeedTests {

		@Test
		@DisplayName("should differ for parameters of the same type")
		void differsForParameters() {
			assertThat(values(run(Unseeded.class, "42"))).hasSize(2).doesNotHaveDuplicates();
		}

		@Test
		@DisplayName("should differ for repetitions")
		void differsForRepetitions() {
			assertThat(values(run(Repeated.class, "42"))).hasSize(3).doesNotHaveDuplicates();
		}

		@Test
		@DisplayName("should differ for lifecycle and test methods")
		void differsForLifecycleMethods() {
			assertThat(values(run(WithBeforeEach.class, "42"))).hasSize(2).doesNotHaveDuplicates();
		}

		@Test
		@DisplayName("should not depend on which other tests are executed")
		void doesNotDependOnOtherTests() {
			ExecutionResults single = PioneerTestKit
					.executeTestMethodWithParameterTypesAndConfigurationParameters(
						Map.of(SEED_CONFIGURATION_PARAMETER, "42"), FirstAndSecond.class, "second", int.class,
						TestReporter.class);

			assertThat(values(single)).hasSize(1);
			assertThat(values(run(FirstAndSecond.class, "42")))
					.hasSize(2)
					.doesNotHaveDuplicates()
					.containsAll(values(single));
		}

	}

	private static ExecutionResults run(Class<?> testClass) {
		return PioneerTestKit.executeTestClass(testClass);
	}

	private static ExecutionResults run(Class<?> testClass, String seed) {
		return PioneerTestKit
				.executeTestClassWithConfigurationParameters(Map.of(SEED_CONFIGURATION_PARAMETER, seed), testClass);
	}

	private static List<String> values(ExecutionResults results) {
		// without values, comparing two test runs would always succeed
		assertThat(results.testEvents().failed().count()).isZero();
		List<String> values = entries(results, VALUE);
		assertThat(values).isNotEmpty();
		return values;
	}

	private static List<String> entries(ExecutionResults results, String key) {
		return results
				.allEvents()
				.reportingEntryPublished()
				.stream()
				.map(event -> event.getRequiredPayload(ReportEntry.class).getKeyValuePairs())
				.filter(entries -> entries.containsKey(key))
				.map(entries -> entries.get(key))
				.toList();
	}

	private static Throwable singleThrowable(ExecutionResults results, TestExecutionResult.Status status) {
		List<Throwable> throwables = results
				.testEvents()
				.finished()
				.stream()
				.map(event -> event.getRequiredPayload(TestExecutionResult.class))
				.filter(result -> result.getStatus() == status)
				.map(result -> result.getThrowable().orElseThrow())
				.toList();
		assertThat(throwables).hasSize(1);
		return throwables.get(0);
	}

	static class Unseeded {

		@Test
		void test(@Random int first, @Random int second, TestReporter reporter) {
			reporter.publishEntry(VALUE, "" + first);
			reporter.publishEntry(VALUE, "" + second);
		}

	}

	static class Failing {

		@Test
		void test(@Random int number) {
			throw new IllegalStateException("original");
		}

	}

	static class FailingBeforeEach {

		@BeforeEach
		void setUp(@Random int number) {
			throw new IllegalStateException("original");
		}

		@Test
		void test() {
		}

	}

	static class FailingWithConstructorParameter {

		FailingWithConstructorParameter(@Random int number) {
		}

		@Test
		void test() {
			throw new IllegalStateException("original");
		}

	}

	static class FailingConstructor {

		FailingConstructor(@Random int number) {
			throw new IllegalStateException("original");
		}

		@Test
		void test() {
		}

	}

	static class Aborted {

		@Test
		void test(@Random int number) {
			PioneerTestKit.abort();
		}

	}

	@Random.Seed(1)
	static class SeededClass {

		@Test
		void test(@Random int number, TestReporter reporter) {
			reporter.publishEntry(VALUE, "" + number);
		}

	}

	@Random.Seed(1)
	static class SeededEnclosingClass {

		@Nested
		class Inner {

			@Test
			void test(@Random int number, TestReporter reporter) {
				reporter.publishEntry(VALUE, "" + number);
			}

		}

	}

	@Random.Seed(1)
	static class SeededClassAndMethod {

		@Test
		@Random.Seed(42)
		@ExtendWith(BaseSeedReporter.class)
		void test() {
		}

	}

	static class SeededMethodWithConstructorParameter {

		private final int number;

		SeededMethodWithConstructorParameter(@Random int number) {
			this.number = number;
		}

		@Test
		@Random.Seed(1)
		void test(TestReporter reporter) {
			reporter.publishEntry(VALUE, "" + number);
		}

	}

	static class BaseSeedReporter implements BeforeEachCallback {

		@Override
		public void beforeEach(ExtensionContext context) {
			context.publishReportEntry(VALUE, "" + RandomSeedResolver.resolveBaseSeed(context));
		}

	}

	static class SeededParameters {

		@Test
		void test(@Random(seed = 11) int first, @Random(seed = 11) int second, TestReporter reporter) {
			reporter.publishEntry(VALUE, "" + first);
			reporter.publishEntry(VALUE, "" + second);
		}

	}

	static class Repeated {

		@RepeatedTest(3)
		void test(@Random int number, TestReporter reporter) {
			reporter.publishEntry(VALUE, "" + number);
		}

	}

	static class WithBeforeEach {

		@BeforeEach
		void setUp(@Random int number, TestReporter reporter) {
			reporter.publishEntry(VALUE, "" + number);
		}

		@Test
		void test(@Random int number, TestReporter reporter) {
			reporter.publishEntry(VALUE, "" + number);
		}

	}

	static class FirstAndSecond {

		@Test
		void first(@Random int number, TestReporter reporter) {
			reporter.publishEntry(VALUE, "" + number);
		}

		@Test
		void second(@Random int number, TestReporter reporter) {
			reporter.publishEntry(VALUE, "" + number);
		}

	}

}
